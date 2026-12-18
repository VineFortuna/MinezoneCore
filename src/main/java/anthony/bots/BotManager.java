package anthony.bots;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.GameState;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.playerdata.PlayerData;
import anthony.SuperCraftBrawl.ranks.Rank;
import anthony.util.HealthBarDisplay;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import net.minecraft.server.v1_8_R3.EntityPlayer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * Bots: players that are run by the server, so there is always someone around in the lobby and in the games.
 * They have names, skins and a place in the tab list, walk around the lobby, and join Super Craft Bros games with real
 * players (see {@link BotMatchmaker}). Turned on and off with /bots, which is only about those: the bots the host of a
 * custom game adds to it (see {@link #addToCustomGame}) don't need it, and stay as long as that game does.
 * <p>
 * A bot is registered like a player who joined, but nothing is loaded for it and nothing it does is saved. All of this
 * runs on the main thread, except {@link #isBot(UUID)}, which any thread may ask.
 */
public final class BotManager {

	/** Needed for /bots and for the Bots item of custom games. */
	public static final String PERMISSION = "scb.bots";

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
	/** A custom game's bot that has been in no game for this long is on its own: its game was closed, so it goes. */
	private static final int ORPHAN_TICKS = 40;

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

	/** Bots that were asked for by a custom game's host and are being given a name and skin, by game. */
	private final Map<GameInstance, Integer> pendingForGame = new HashMap<>();
	/** How long each custom game bot has been without a game. */
	private final Map<UUID, Integer> ticksWithoutGame = new HashMap<>();

	/** Every bot playing a game has its health above its name, like in Flag Wars, for everyone in that game. */
	private final HealthBarDisplay healthBars = new HealthBarDisplay();

	private BukkitTask task;
	/** /bots on: bots join the lobby and the games by themselves. */
	private boolean autoJoin;
	private boolean stopped;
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

	/** Whether the bots join the lobby and the games by themselves (/bots on). */
	public boolean isEnabled() {
		return autoJoin;
	}

	/** Starts the bots joining by themselves. Returns why not if it can't be done, otherwise null. */
	public String enable() {
		if (isEnabled()) return "The bots are already on.";
		if (!FakePlayers.isSupported()) return "This server's version can't run bots.";

		autoJoin = true;
		startTicking();
		return null;
	}

	/** Takes the bots that joined by themselves out. The ones in custom games stay with their games. */
	public void disable() {
		autoJoin = false;
		for (Bot bot : new ArrayList<>(bots.values())) {
			if (!bot.isCustomGameBot()) remove(bot);
		}
		matchmaker.clear();
		stopTickingIfIdle();
	}

	/** Takes every bot out: for when the plugin stops. */
	public void shutdown() {
		stopped = true;
		autoJoin = false;
		if (task != null) {
			task.cancel();
			task = null;
		}
		for (Bot bot : new ArrayList<>(bots.values())) remove(bot);
		healthBars.clear();
		matchmaker.clear();
		pendingForGame.clear();
	}

	/** The bots are driven by one task, which only runs while there is something for it to do. */
	private void startTicking() {
		if (task == null) task = Bukkit.getScheduler().runTaskTimer(main, this::tick, 1L, 1L);
	}

	private void stopTickingIfIdle() {
		if (task != null && !autoJoin && bots.isEmpty() && pendingForGame.isEmpty()) {
			task.cancel();
			task = null;
			healthBars.clear();
		}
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
			if (bot.isCustomGameBot()) {
				if (isOrphan(bot)) remove(bot); // its custom game was closed
			} else if (bot.isDue(now) && bot.game() == null) {
				remove(bot); // its time is up, and another joins instead
			}
		}

		updateHealthBars();

		if (autoJoin && ticks % POPULATION_INTERVAL_TICKS == 0) fillLobby();
		if (ticks % MATCHMAKING_INTERVAL_TICKS == 0) {
			if (autoJoin) matchmaker.tick(bots.values());
			matchmaker.chooseCustomGameClasses(bots.values());
		}
		stopTickingIfIdle();
	}

	/** Shows the health of each bot that is fighting in a game to the players and spectators of that game. */
	private void updateHealthBars() {
		healthBars.beginTick();
		for (Bot bot : bots.values()) {
			Player player = bot.player();
			GameInstance game = bot.game();
			if (game == null || game.state != GameState.STARTED || !isHealthShown(game, player)) continue;

			List<Player> viewers = new ArrayList<>(game.players.size() + game.spectators.size());
			for (Player viewer : game.players) {
				if (!isBot(viewer)) viewers.add(viewer);
			}
			for (Player viewer : game.spectators) {
				if (!isBot(viewer)) viewers.add(viewer);
			}
			healthBars.show(player, viewers);
		}
		healthBars.endTick();
	}

	/** Playing, with lives left, not waiting to come back and not invisible. */
	private static boolean isHealthShown(GameInstance game, Player player) {
		if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR) return false;
		BaseClass playing = game.classes.get(player);
		return playing != null && playing.isPlayerAlive() && !player.hasPotionEffect(PotionEffectType.INVISIBILITY);
	}

	/** A custom game's bot that has been out of every game for a moment: not just between two games of the same custom game. */
	private boolean isOrphan(Bot bot) {
		Player player = bot.player();
		boolean inAGame = bot.game() != null || main.getGameManager().GetInstanceOfSpectator(player) != null;
		if (inAGame) {
			ticksWithoutGame.remove(player.getUniqueId());
			return false;
		}
		return ticksWithoutGame.merge(player.getUniqueId(), 1, Integer::sum) > ORPHAN_TICKS;
	}

	private void fillLobby() {
		if (autoBotCount() + pendingJoins >= BotSettings.BOT_COUNT || random.nextInt(100) >= JOIN_CHANCE_PERCENT) return;

		pendingJoins++;
		prepareBot((name, textures) -> {
			pendingJoins--;
			if (autoJoin) join(name, textures, randomStay(), BotSettings.AUTO_DIFFICULTY, false);
			else forgetName(name);
		}, () -> pendingJoins--);
	}

	/**
	 * Picks a name that nobody has and a skin for a bot that is about to join, then hands them to {@code ready} (on the main
	 * thread, a moment later: the database and Mojang are asked off it). Whoever gets them either makes a bot with them or
	 * gives the name back with {@link #forgetName}. If there is no name or skin to be had, {@code failed} is called.
	 */
	private void prepareBot(BiConsumer<String, Property> ready, Runnable failed) {
		String name = pickName();
		if (name == null) {
			failed.run();
			return;
		}
		namesInUse.add(name.toLowerCase(Locale.ROOT));

		// The database is asked off the main thread whether a real player has this name
		Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
			boolean taken = isNameOfRealPlayer(name);
			Bukkit.getScheduler().runTask(main, () -> {
				if (taken) {
					namesOfRealPlayers.add(name.toLowerCase(Locale.ROOT));
					forgetName(name);
					failed.run();
					return;
				}
				String donor = BotSettings.SKIN_DONORS.get(random.nextInt(BotSettings.SKIN_DONORS.size()));
				skins.resolve(donor, textures -> {
					if (!stopped && Bukkit.getPlayerExact(name) == null) {
						ready.accept(name, textures);
					} else {
						forgetName(name);
						failed.run();
					}
				});
			});
		});
	}

	private void forgetName(String name) {
		namesInUse.remove(name.toLowerCase(Locale.ROOT));
	}

	private long randomStay() {
		return (BotSettings.MIN_STAY_MINUTES
				+ random.nextInt(BotSettings.MAX_STAY_MINUTES - BotSettings.MIN_STAY_MINUTES + 1)) * 60_000L;
	}

	private int autoBotCount() {
		int count = 0;
		for (Bot bot : bots.values()) {
			if (!bot.isCustomGameBot()) count++;
		}
		return count;
	}

	// -----------------------------------------------------------------------
	//  Bots in custom games
	// -----------------------------------------------------------------------

	/**
	 * Adds a bot of that difficulty to a custom game that is waiting for its host to start it. It does not need /bots on.
	 * Returns why it can't be done, or null if the bot is on its way (it takes a moment to get a name and skin).
	 */
	public String addToCustomGame(GameInstance game, BotDifficulty difficulty) {
		if (stopped || !FakePlayers.isSupported()) return "This server's version can't run bots.";
		String problem = customGameProblem(game);
		if (problem != null) return problem;
		if (game.players.size() + pendingForGame.getOrDefault(game, 0) >= game.getMaxPlayerCount()) return "The game is full.";

		pendingForGame.merge(game, 1, Integer::sum);
		startTicking();
		prepareBot((name, textures) -> {
			finishPending(game);
			// The game may have started, filled up or closed while the name and skin were looked up
			if (customGameProblem(game) != null || game.players.size() >= game.getMaxPlayerCount()) {
				forgetName(name);
				return;
			}
			Bot bot = join(name, textures, Long.MAX_VALUE, difficulty, true);
			enterCustomGame(bot, game);
		}, () -> finishPending(game));
		return null;
	}

	/** Why a bot can't be added to this game right now, or null. */
	private String customGameProblem(GameInstance game) {
		if (!game.isCustomGame()) return "Bots can only be added to custom games.";
		if (!main.getGameManager().games.contains(game)) return "That game is closed.";
		if (game.state != GameState.WAITING) return "The game has already started.";
		if (game.isCustomGameCountdownStarted()) return "Stop the countdown first.";
		return null;
	}

	private void finishPending(GameInstance game) {
		if (pendingForGame.merge(game, -1, Integer::sum) <= 0) pendingForGame.remove(game);
	}

	/** Puts the bot in the game's lobby. The game's visibility doesn't keep it out: its host asked for it. */
	private void enterCustomGame(Bot bot, GameInstance game) {
		game.keepPlayers(Collections.singletonList(bot.player()));
		try {
			main.getGameManager().JoinGame(bot.player(), game);
		} finally {
			game.clearKeptPlayers();
		}
		if (!game.players.contains(bot.player())) remove(bot);
	}

	/** How many bots of this difficulty are in the custom game. */
	public int countInCustomGame(GameInstance game, BotDifficulty difficulty) {
		int count = 0;
		for (Bot bot : bots.values()) {
			if (bot.isCustomGameBot() && bot.difficulty() == difficulty && bot.game() == game) count++;
		}
		return count;
	}

	/** Takes one bot of this difficulty out of the custom game. Returns whether there was one. */
	public boolean removeFromCustomGame(GameInstance game, BotDifficulty difficulty) {
		for (Bot bot : bots.values()) {
			if (bot.isCustomGameBot() && bot.difficulty() == difficulty && bot.game() == game) {
				remove(bot);
				return true;
			}
		}
		return false;
	}

	/** Takes every bot out of the custom game. Returns how many there were. */
	public int removeAllFromCustomGame(GameInstance game) {
		int removed = 0;
		for (Bot bot : new ArrayList<>(bots.values())) {
			if (bot.isCustomGameBot() && bot.game() == game) {
				remove(bot);
				removed++;
			}
		}
		return removed;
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

	private Bot join(String name, Property textures, long stayMillis, BotDifficulty difficulty, boolean customGameBot) {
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

		long leavesAt = stayMillis == Long.MAX_VALUE ? Long.MAX_VALUE : System.currentTimeMillis() + stayMillis;
		Bot bot = new Bot(this, handle, leavesAt, difficulty, customGameBot);
		bots.put(id, bot);

		setUpInLobby(player, data);
		if (!customGameBot) announce(player, "&c jingled into the server!"); // the custom game says it joined instead
		return bot;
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
		if (!bot.isCustomGameBot()) announce(player, "&c jingled away!");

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
		ticksWithoutGame.remove(player.getUniqueId());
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
