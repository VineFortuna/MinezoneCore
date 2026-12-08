package anthony.bots;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.GameManager;
import anthony.SuperCraftBrawl.Game.GameState;
import anthony.SuperCraftBrawl.Game.GameType;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Decides which Super Craft Bros games the bots join, so that someone who joins an empty server finds a game that starts.
 * <p>
 * A bot only joins a normal game that is waiting for players and has at least one real player in it, a few at a time
 * with a pause in between, and never takes the last seats. When the real players have gone from a game that has not
 * started, the bots go too. A bot that has lost all its lives goes back to the lobby after a few seconds.
 * <p>
 * The bots that the host of a custom game added are not part of any of that: they stay in their game, and are only
 * given a class here.
 */
final class BotMatchmaker {

	private static final int MIN_FIRST_JOIN_SECONDS = 4;
	private static final int FIRST_JOIN_SPREAD_SECONDS = 8;
	private static final int MIN_NEXT_JOIN_SECONDS = 3;
	private static final int NEXT_JOIN_SPREAD_SECONDS = 6;
	/** Seats that are left for real players however many bots want in. */
	private static final int SEATS_KEPT_FREE = 1;
	private static final int SPECTATE_SECONDS = 8;

	private final Core main;
	private final BotManager manager;
	private final Random random = new Random();
	/** How many bots each waiting game gets, chosen once. */
	private final Map<GameInstance, Integer> botsWanted = new HashMap<>();
	private final Map<GameInstance, Long> nextJoinAt = new HashMap<>();
	private final Map<UUID, Long> spectatingSince = new HashMap<>();

	BotMatchmaker(Core main, BotManager manager) {
		this.main = main;
		this.manager = manager;
	}

	void tick(Collection<Bot> bots) {
		GameManager games = main.getGameManager();
		forgetFinishedGames(games);

		for (GameInstance game : new ArrayList<>(games.games)) {
			if (!isWaitingNormalGame(game)) continue;

			if (humansIn(game) == 0) removeBotsFrom(game, bots);
			else addBotTo(game, bots);
		}
		sendHomeSpectators(games, bots);
	}

	/** Nothing is kept for a game that no longer exists. */
	void clear() {
		botsWanted.clear();
		nextJoinAt.clear();
		spectatingSince.clear();
	}

	// -----------------------------------------------------------------------
	//  Filling a game
	// -----------------------------------------------------------------------

	private boolean isWaitingNormalGame(GameInstance game) {
		return game.getMap() != null && game.gameType == GameType.CLASSIC && !game.isCustomGame()
				&& game.state == GameState.WAITING;
	}

	private void addBotTo(GameInstance game, Collection<Bot> bots) {
		int wanted = botsWanted.computeIfAbsent(game, g -> BotSettings.MIN_BOTS_PER_GAME
				+ random.nextInt(BotSettings.MAX_BOTS_PER_GAME - BotSettings.MIN_BOTS_PER_GAME + 1));
		int seatsLeft = game.getMaxPlayerCount() - game.players.size();
		if (botsIn(game) >= wanted || seatsLeft <= SEATS_KEPT_FREE) return;

		long now = System.currentTimeMillis();
		Long due = nextJoinAt.get(game);
		if (due == null) {
			nextJoinAt.put(game, now + seconds(MIN_FIRST_JOIN_SECONDS + random.nextInt(FIRST_JOIN_SPREAD_SECONDS)));
			return;
		}
		if (now < due) return;

		Bot bot = freeBot(bots);
		if (bot == null) return;

		main.getGameManager().JoinGame(bot.player(), game);
		if (game.players.contains(bot.player())) game.setClass(bot.player(), randomClass());
		nextJoinAt.put(game, now + seconds(MIN_NEXT_JOIN_SECONDS + random.nextInt(NEXT_JOIN_SPREAD_SECONDS)));
	}

	/** A bot that is in the lobby doing nothing in particular. */
	private Bot freeBot(Collection<Bot> bots) {
		List<Bot> free = new ArrayList<>();
		for (Bot bot : bots) {
			boolean inLobby = bot.player().getWorld() == main.getLobbyWorld();
			if (!bot.isCustomGameBot() && inLobby && bot.game() == null && main.getGameManager().GetInstanceOfSpectator(bot.player()) == null) free.add(bot);
		}
		return free.isEmpty() ? null : free.get(random.nextInt(free.size()));
	}

	private ClassType randomClass() {
		return BotSettings.GAME_CLASSES.get(random.nextInt(BotSettings.GAME_CLASSES.size()));
	}

	/**
	 * Gives the custom game bots that are in a lobby without a class one: they are new, or the game began a new round.
	 * One that fights with its fists is picked from what the game allows, or any class it allows if there is none of those.
	 */
	void chooseCustomGameClasses(Collection<Bot> bots) {
		for (Bot bot : bots) {
			if (!bot.isCustomGameBot()) continue;

			GameInstance game = bot.game();
			if (game == null || game.state != GameState.WAITING || game.classSelection.containsKey(bot.player())) continue;
			if (game.gameType == GameType.FRENZY || game.getGameSettings().randomClasses || game.isOneForAll()) continue; // not picked

			game.setClass(bot.player(), classFor(game));
		}
	}

	private ClassType classFor(GameInstance game) {
		ClassType[] allowed = game.getSelectableClasses();
		List<ClassType> melee = new ArrayList<>();
		for (ClassType type : allowed) {
			if (BotSettings.GAME_CLASSES.contains(type)) melee.add(type);
		}
		return melee.isEmpty() ? allowed[random.nextInt(allowed.length)] : melee.get(random.nextInt(melee.size()));
	}

	// -----------------------------------------------------------------------
	//  Leaving
	// -----------------------------------------------------------------------

	private void removeBotsFrom(GameInstance game, Collection<Bot> bots) {
		for (Bot bot : new ArrayList<>(bots)) {
			if (!bot.isCustomGameBot() && bot.game() == game) main.getCommands().leaveGame(bot.player());
		}
	}

	private void sendHomeSpectators(GameManager games, Collection<Bot> bots) {
		long now = System.currentTimeMillis();
		for (Bot bot : bots) {
			if (bot.isCustomGameBot()) continue; // its game decides
			UUID id = bot.player().getUniqueId();
			if (games.GetInstanceOfSpectator(bot.player()) == null) {
				spectatingSince.remove(id);
				continue;
			}

			Long since = spectatingSince.putIfAbsent(id, now);
			if (since != null && now - since > seconds(SPECTATE_SECONDS)) {
				spectatingSince.remove(id);
				main.getCommands().leaveGame(bot.player());
			}
		}
	}

	private void forgetFinishedGames(GameManager games) {
		botsWanted.keySet().retainAll(games.games);
		nextJoinAt.keySet().retainAll(games.games);
	}

	// -----------------------------------------------------------------------
	//  Counting
	// -----------------------------------------------------------------------

	private int humansIn(GameInstance game) {
		int humans = 0;
		for (Player player : game.players) {
			if (!manager.isBot(player)) humans++;
		}
		return humans;
	}

	private int botsIn(GameInstance game) {
		return game.players.size() - humansIn(game);
	}

	private static long seconds(int seconds) {
		return seconds * 1000L;
	}
}
