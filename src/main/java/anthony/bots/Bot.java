package anthony.bots;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import net.minecraft.server.v1_8_R3.EntityPlayer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** One bot: a player that is run by the server instead of by someone, with the brain that decides what it does. */
final class Bot {

	/** The server only sends a move event for a player who moved or turned this much since the last one. */
	private static final double MOVE_EVENT_DISTANCE_SQUARED = 0.00390625;
	private static final float MOVE_EVENT_TURN = 10f;

	private final BotManager manager;
	private final EntityPlayer handle;
	private final Player player;
	private final BotBody body;
	private final WanderBrain lobbyBrain;
	private final FighterBrain fighterBrain;
	private final long leavesAtMillis;
	private final BotDifficulty difficulty;
	/** Added to a custom game by its host: it stays as long as that game does, instead of leaving after a while. */
	private final boolean customGameBot;

	private Location lastEventLocation;
	private int ticks;
	/** The second jump is used up until it is back on the ground. */
	private boolean airJumpUsed;

	Bot(BotManager manager, EntityPlayer handle, long leavesAtMillis, BotDifficulty difficulty, boolean customGameBot) {
		this.manager = manager;
		this.handle = handle;
		this.difficulty = difficulty;
		this.customGameBot = customGameBot;
		this.player = FakePlayers.bukkitPlayer(handle);
		this.body = new BotBody(handle);
		this.lobbyBrain = WanderBrain.calm(manager.getHub(), BotSettings.LOBBY_ROAM_RADIUS, true);
		this.fighterBrain = new FighterBrain(manager, difficulty);
		this.leavesAtMillis = leavesAtMillis;
		this.lastEventLocation = body.location();
	}

	Player player() {
		return player;
	}

	EntityPlayer handle() {
		return handle;
	}

	BotBody body() {
		return body;
	}

	BotManager manager() {
		return manager;
	}

	BotDifficulty difficulty() {
		return difficulty;
	}

	boolean isCustomGameBot() {
		return customGameBot;
	}

	boolean isDue(long nowMillis) {
		return nowMillis >= leavesAtMillis;
	}

	/** The game this bot is playing, or null when it is in the lobby. */
	GameInstance game() {
		return manager.gameOf(player);
	}

	void tick() {
		ticks++;
		Location here = body.location();
		if (!BotTerrain.isLoaded(here.getWorld(), here.getX(), here.getZ())) return; // nothing to stand on yet

		applyPush();
		if (body.isOnGround()) airJumpUsed = false;
		GameInstance game = game();
		if (game != null && game.getGameSettings().botsAfk) {
			body.stopWalking(); // AFK Bots: it stands there like a test dummy, though it still falls and is knocked back
		} else {
			(game != null ? fighterBrain : lobbyBrain).tick(this);
		}
		body.update();
		sendMoveEvent();

		if (ticks % 100 == 0) player.setFoodLevel(20); // nobody has them go hungry
	}

	/** What a client does with the push it is told about when it is hit: from now on it moves like that. */
	private void applyPush() {
		double[] push = FakePlayers.connectionOf(handle).takePush();
		if (push != null) body.setMotion(push[0], push[1], push[2]);
	}

	/**
	 * How far and how high this bot's jumps get: from its class's double jump velocity, and the Jump Boost it has now (from
	 * its class, or a jump pad).
	 */
	BotJumpReach jumpReach() {
		double doubleJumpVelocity = 1.0;
		GameInstance game = game();
		BaseClass playing = game == null ? null : game.classes.get(player);
		if (playing != null) doubleJumpVelocity = playing.baseVerticalJump;

		int jumpBoost = 0;
		for (PotionEffect effect : player.getActivePotionEffects()) {
			if (effect.getType().equals(PotionEffectType.JUMP)) jumpBoost = Math.max(jumpBoost, effect.getAmplifier() + 1);
		}
		return BotJumpReach.of(doubleJumpVelocity, jumpBoost);
	}

	/** Whether pressing jump now would double jump: in the air, and not done since it left the ground. */
	boolean canDoubleJump() {
		return !airJumpUsed && !body.isOnGround();
	}

	/** Presses jump a second time in the air, which is what a player does to double jump. */
	void doubleJump() {
		airJumpUsed = true;
		if (player.getAllowFlight()) Bukkit.getPluginManager().callEvent(new PlayerToggleFlightEvent(player, true));
	}

	/** Puts the bot there at once, standing still. */
	void teleportTo(Location location) {
		handle.setLocation(location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());
		handle.motX = 0;
		handle.motY = 0;
		handle.motZ = 0;
		handle.fallDistance = 0;
		lastEventLocation = location.clone();
	}

	/** The one non-bot player closest to this bot, within that many blocks, or null. */
	Player nearestHuman(double range) {
		Player nearest = null;
		double nearestDistance = range * range;
		for (Player other : player.getWorld().getPlayers()) {
			if (manager.isBot(other)) continue;
			double distance = other.getLocation().distanceSquared(body.location());
			if (distance < nearestDistance) {
				nearest = other;
				nearestDistance = distance;
			}
		}
		return nearest;
	}

	/** What the server does for a player's movement packet: tell everyone listening that they moved, and undo it if someone says no. */
	private void sendMoveEvent() {
		Location now = body.location();
		if (lastEventLocation.getWorld() != now.getWorld()) {
			lastEventLocation = now;
			return;
		}

		boolean moved = lastEventLocation.distanceSquared(now) > MOVE_EVENT_DISTANCE_SQUARED;
		boolean turned = Math.abs(BotBody.wrapDegrees(now.getYaw() - lastEventLocation.getYaw())) > MOVE_EVENT_TURN
				|| Math.abs(now.getPitch() - lastEventLocation.getPitch()) > MOVE_EVENT_TURN;
		if (!moved && !turned) return;

		PlayerMoveEvent event = new PlayerMoveEvent(player, lastEventLocation, now);
		Bukkit.getPluginManager().callEvent(event);

		if (event.isCancelled()) {
			teleportTo(event.getFrom());
		} else {
			lastEventLocation = now;
		}
	}
}
