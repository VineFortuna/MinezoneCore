package anthony.bots;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.playerdata.PlayerData;
import anthony.SuperCraftBrawl.ranks.Rank;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import net.minecraft.server.v1_8_R3.EntityPlayer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bots: players that are run by the server, so there is always someone around in the lobby and in the games.
 * They have names, skins and a place in the tab list, walk around the lobby, and join Super Craft Bros games with real
 * players (see {@link BotMatchmaker}). Turned on and off with /bots.
 * <p>
 * A bot is registered like a player who joined, but nothing is loaded for it and nothing it does is saved. All of this
 * runs on the main thread, except {@link #isBot(UUID)}, which any thread may ask.
 */
public final class BotManager {

	private static final long MATCHMAKING_INTERVAL_TICKS = 40;
	private static final long POPULATION_INTERVAL_TICKS = 40;
	/** The chance, each time it is looked at, that a missing bot joins: they trickle in rather than appear together. */
	private static final int JOIN_CHANCE_PERCENT = 50;
	private static final int MAX_FAKE_LEVEL = 40;
	private static final int PING_MIN = 20;
	private static final int PING_SPREAD = 80;
	/** Bit 0 to 6 of the skin parts that are shown: all of them, like a player who has not turned any off. */
	private static final byte ALL_SKIN_PARTS = 0x7F;
	private static final int SKIN_PARTS_DATA_ID = 10;

	/** Every id a bot ever had, since code that runs off the main thread asks whether an id is one. */
	private static final Set<UUID> BOT_IDS = ConcurrentHashMap.newKeySet();

	private final Core main;
	private final BotSkins skins;
	private final BotMatchmaker matchmaker;
	private final Random random = new Random();
	private final Map<UUID, Bot> bots = new HashMap<>();
	/** Names of the bots that are on or about to be, in lower case. */
	private final Set<String> namesInUse = new HashSet<>();
	/** Names of the list that a real player has had: never used. */
	private final Set<String> namesOfRealPlayers = new HashSet<>();

	private BukkitTask task;
	private int pendingJoins;
	private long ticks;

	public BotManager(Core main) {
		this.main = main;
		this.skins = new BotSkins(main);
		this.matchmaker = new BotMatchmaker(main, this);
	}

	// -----------------------------------------------------------------------
	//  On and off
	// -----------------------------------------------------------------------

	public boolean isEnabled() {
		return task != null;
	}

	/** Starts the bots. Returns why not if it can't be done, otherwise null. */
	public String enable() {
		if (isEnabled()) return "The bots are already on.";
		if (!FakePlayers.isSupported()) return "This server's version can't run bots.";

		task = Bukkit.getScheduler().runTaskTimer(main, this::tick, 1L, 1L);
		return null;
	}

	/** Takes all the bots out. */
	public void disable() {
		if (task != null) {
			task.cancel();
			task = null;
		}
		for (Bot bot : new ArrayList<>(bots.values())) remove(bot);
		matchmaker.clear();
	}

	/** Same as {@link #disable()}: for when the plugin stops. */
	public void shutdown() {
		disable();
	}

	public int getBotCount() {
		return bots.size();
	}

	public boolean isBot(Player player) {
		return bots.containsKey(player.getUniqueId());
	}

	/** Whether this id is one a bot has had. Safe to ask from any thread. */
	public static boolean isBot(UUID id) {
		return BOT_IDS.contains(id);
	}

	// -----------------------------------------------------------------------
	//  What the bots ask for
	// -----------------------------------------------------------------------

	/** The main spawn of the lobby. */
	Location getHub() {
		return main.GetHubLoc();
	}

	GameInstance gameOf(Player player) {
		return main.getGameManager().GetInstanceOfPlayer(player);
	}

	boolean hasSpawnProtection(Player player) {
		return main.getGameManager().spawnProt.containsKey(player);
	}

	// -----------------------------------------------------------------------
	//  Every tick
	// -----------------------------------------------------------------------

	private void tick() {
		ticks++;
		long now = System.currentTimeMillis();

		for (Bot bot : new ArrayList<>(bots.values())) {
			try {
				bot.tick();
			} catch (RuntimeException e) {
				main.getLogger().warning("[Bots] " + bot.player().getName() + " was removed after an error: " + e);
				e.printStackTrace();
				remove(bot);
				continue;
			}
			if (bot.isDue(now) && bot.game() == null) remove(bot); // its time is up, and another joins instead
		}

		if (ticks % POPULATION_INTERVAL_TICKS == 0) fillLobby();
		if (ticks % MATCHMAKING_INTERVAL_TICKS == 0) matchmaker.tick(bots.values());
	}

	private void fillLobby() {
		if (bots.size() + pendingJoins >= BotSettings.BOT_COUNT || random.nextInt(100) >= JOIN_CHANCE_PERCENT) return;

		String name = pickName();
		if (name == null) return;

		namesInUse.add(name.toLowerCase(Locale.ROOT));
		pendingJoins++;

		// The database is asked off the main thread whether a real player has this name
		Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
			boolean taken = isNameOfRealPlayer(name);
			Bukkit.getScheduler().runTask(main, () -> {
				if (taken) {
					namesOfRealPlayers.add(name.toLowerCase(Locale.ROOT));
					giveUp(name);
				} else {
					wearSkinAndJoin(name);
				}
			});
		});
	}

	private void wearSkinAndJoin(String name) {
		String donor = BotSettings.SKIN_DONORS.get(random.nextInt(BotSettings.SKIN_DONORS.size()));
		skins.resolve(donor, textures -> {
			if (isEnabled() && Bukkit.getPlayerExact(name) == null) {
				pendingJoins--;
				join(name, textures);
			} else {
				giveUp(name);
			}
		});
	}

	/** A bot that was about to join is not going to. */
	private void giveUp(String name) {
		pendingJoins--;
		namesInUse.remove(name.toLowerCase(Locale.ROOT));
	}

	/** A name nobody is using, and that is not known to belong to a real player. */
	private String pickName() {
		java.util.List<String> candidates = new ArrayList<>(BotSettings.NAMES);
		java.util.Collections.shuffle(candidates, random);
		for (String name : candidates) {
			String key = name.toLowerCase(Locale.ROOT);
			if (namesInUse.contains(key) || namesOfRealPlayers.contains(key) || Bukkit.getPlayerExact(name) != null) continue;
			return name;
		}
		return null;
	}

	/** Whether anyone who ever played here had this name. Runs off the main thread. */
	private boolean isNameOfRealPlayer(String name) {
		boolean[] found = new boolean[1];
		main.getDatabaseManager().executeQueryCommand(
				"SELECT 1 FROM PlayerData WHERE LastPlayerName = '" + name + "' LIMIT 1", result -> found[0] = result.next());
		return found[0];
	}

	// -----------------------------------------------------------------------
	//  Coming and going
	// -----------------------------------------------------------------------

	private void join(String name, Property textures) {
		UUID id = UUID.nameUUIDFromBytes(("MinezoneBot:" + name).getBytes(StandardCharsets.UTF_8));
		GameProfile profile = new GameProfile(id, name);
		if (textures != null) profile.getProperties().put("textures", textures);

		EntityPlayer handle = FakePlayers.create(profile, spawnPoint());
		handle.ping = PING_MIN + random.nextInt(PING_SPREAD);
		handle.getDataWatcher().watch(SKIN_PARTS_DATA_ID, ALL_SKIN_PARTS);

		Player player = FakePlayers.bukkitPlayer(handle);
		// Before it is registered, so the tab list of the games already treats it as the player it is: without that, a
		// bot whose tab entry a viewer's client lost (hidden while in a game) was never sent it again, and was invisible
		if (main.getGameTablistManager() != null) main.getGameTablistManager().register(player);
		FakePlayers.register(handle);

		PlayerData data = new PlayerData(id, name, "bot");
		data.level = 1 + random.nextInt(MAX_FAKE_LEVEL);
		data.memoryOnly = true;
		main.getDataManager().registerMemoryOnly(player, data);
		BOT_IDS.add(id);

		long stay = (BotSettings.MIN_STAY_MINUTES
				+ random.nextInt(BotSettings.MAX_STAY_MINUTES - BotSettings.MIN_STAY_MINUTES + 1)) * 60_000L;
		bots.put(id, new Bot(this, handle, System.currentTimeMillis() + stay, BotSettings.AUTO_DIFFICULTY));

		setUpInLobby(player, data);
		announce(player, "&c jingled into the server!");
	}

	/** Part of what a player gets when they join: how they are listed and what they can do in the lobby. */
	private void setUpInLobby(Player player, PlayerData data) {
		player.setGameMode(main.getLobbyGameMode(player));
		player.setAllowFlight(true);
		player.setLevel(data.level);
		main.getListener().setPlayerOnTablist(player);
		main.sendScoreboardUpdate(player);
	}

	private void remove(Bot bot) {
		Player player = bot.player();
		announce(player, "&c jingled away!");

		// What the server does when a player leaves, so the games and the lobby let go of it
		try {
			main.getListener().OnPlayerQuit(new PlayerQuitEvent(player, ""));
		} catch (RuntimeException e) {
			main.getLogger().warning("[Bots] Could not remove " + player.getName() + " from everything: " + e);
		}
		main.getDataManager().unloadPlayer(player);
		if (main.getGameTablistManager() != null) main.getGameTablistManager().unregister(player); // before it is gone, like a quit
		FakePlayers.unregister(bot.handle());

		bots.remove(player.getUniqueId());
		namesInUse.remove(player.getName().toLowerCase(Locale.ROOT));
	}

	/** Says that the bot joined or left, the same way the server does for everyone. */
	private void announce(Player player, String ending) {
		Rank rank = main.getRankManager().getRank(player);
		Bukkit.broadcastMessage(main.color("" + rank.getArrowColor() + "► " + rank.getTagWithSpace()
				+ main.getColorForNames(player, rank) + ending));
	}

	private Location spawnPoint() {
		Location spawn = getHub().clone();
		spawn.add(random.nextDouble() * 6 - 3, 0, random.nextDouble() * 6 - 3);
		spawn.setYaw(random.nextInt(360) - 180);
		spawn.setPitch(0);
		return spawn;
	}
}
