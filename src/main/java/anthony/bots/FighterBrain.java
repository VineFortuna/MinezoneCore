package anthony.bots;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.GameState;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Random;

/**
 * A bot in a Super Craft Bros game. How well it fights (misses, reach, clicks, aim, the jump back over the void) comes
 * from its {@link BotDifficulty}.
 *
 * Before the game starts it waits around like anyone. Once it is on, it picks someone to
 * fight, runs to them the way a person would (over the ground, up steps, never off an edge, and with its double jump up
 * high walls and across gaps, as far as its class's jumps reach), fights them close up with strafing, hops and clicks that sometimes miss, and when it is
 * knocked off the island it double jumps back. It never waits for someone to come (a player or another bot): it looks
 * around the map until it sees them and then goes their way, and with nobody it can get to, it keeps walking all over
 * the map looking for them.
 */
final class FighterBrain implements BotBrain {

	/** Fights close up (steering by hand instead of along a path) from this far, when about level. */
	private static final double CLOSE_RANGE = 6.5;
	private static final double CLOSE_HEIGHT = 2.5;
	private static final double SWING_RANGE = 3.4;
	/** The reach MEDIUM hits from: the other difficulties move how close they stay by the difference from this. */
	private static final double BASE_REACH = 2.2;

	private static final int MIN_RETARGET_TICKS = 40;
	private static final int RETARGET_SPREAD_TICKS = 40;
	/** Someone else must be this much closer than who it is fighting to be worth turning to. */
	private static final double SWITCH_FACTOR = 0.7;

	private static final int PATH_SPOTS_LOOKED_AT = 1500;
	private static final int REPLAN_TICKS = 20;
	private static final int REPLAN_SPREAD_TICKS = 10;
	private static final double GOAL_MOVED_BLOCKS = 3;

	private static final double APPROACH_RANGE = 2.6;
	private static final double TOO_CLOSE_RANGE = 1.5;
	private static final int MIN_STRAFE_TICKS = 12;
	private static final int STRAFE_SPREAD_TICKS = 24;
	private static final int NO_STRAFE_PERCENT = 25;
	private static final int HOP_PER_MILLE = 25;
	private static final double SAFE_STEP_AHEAD = 1.3;
	private static final double SAFE_STEP_SIDEWAYS = 1.1;
	private static final double SAFE_JUMP_AHEAD = 2.4;
	private static final int SAFE_DROP = 3;

	private static final int WAITING_ROOM_RADIUS = 8;
	private static final int ROAMING_RADIUS = 70;
	/** Ground this close below is not the void: so a long fall onto the island is fine, and a step off its edge is not. */
	private static final int VOID_DEPTH = 12;
	private static final int RECOVERY_RADIUS = 10;
	private static final int RECOVERY_UP = 12;
	private static final int RECOVERY_DOWN = 3;
	/** After it could jump, how long it waits for its aim to point at the ground before jumping anyway. */
	private static final int RECOVERY_AIM_GRACE_TICKS = 6;
	private static final float RECOVERY_AIM_DEGREES = 40f;

	/** A leap is risky when someone is this close to where it would land. */
	private static final double LEAP_DANGER_RADIUS = 7;
	private static final double LEAP_DANGER_HEIGHT = 4;
	/** Looking around for the target: the head sweeps this many degrees each tick, and tips a little up and down. */
	private static final float SCAN_DEGREES_PER_TICK = 5f;
	private static final float SCAN_TURN_SPEED = 12f;
	private static final float SCAN_TURN_SMOOTHING = 0.35f;
	private static final double SCAN_PITCH_DEGREES = 10;
	private static final double SCAN_PITCH_SPEED = 0.12;
	/** It has found them once they are within this many degrees of where it looks, or this close (it can't miss them). */
	private static final float SPOT_FIELD_OF_VIEW_DEGREES = 35f;
	private static final double NOTICE_RANGE = 10;
	/** A search never goes on longer than this: it goes the way they are anyway. */
	private static final int SCAN_GIVE_UP_TICKS = 90;
	/** Whether there is floor all the way to them is looked at this often, along the line to them. */
	private static final int GAP_CHECK_TICKS = 5;
	private static final double GAP_SAMPLE_STEP = 0.6;
	/** Not looked at close to them: someone in the air above a hole is still right there to fight. */
	private static final double GAP_END_MARGIN = 1.5;

	private final Random random = new Random();
	private final BotManager manager;
	private final BotNavigator navigator = new BotNavigator();
	private final BotDifficulty difficulty;
	private final BotAim aim;
	/** Fights from this far (the distance it stops at, a little beyond what its clicks reach). */
	private final double approachRange;

	/** Reset for each game. */
	private GameInstance lastGame;
	private WanderBrain waiting;
	private WanderBrain roaming;

	private Player target;
	private int ticksUntilRetarget;
	private int ticksUntilReplan;
	/** It decided to jump over to where someone is (see {@link BotDifficulty#riskyLeapPerMille}). */
	private boolean leapApproved;
	/** Whether it has found the one it fights yet: before that it looks around the map for them. */
	private boolean spotted;
	private float scanYaw;
	private int scanDirection = 1;
	private int scanTicks;
	private int ticksUntilGapCheck;
	private boolean gapToTarget;
	private int ticksUntilSwing;
	private int ticksUntilStrafeChange;
	private float strafe = 1;
	private BotCell recoveryCell;
	private int recoveryTicks;
	/** How long after going over the void it presses the second jump: chosen again for every fall. */
	private int recoveryDelay;

	FighterBrain(BotManager manager, BotDifficulty difficulty) {
		this.manager = manager;
		this.difficulty = difficulty;
		this.aim = new BotAim(random, difficulty);
		this.approachRange = APPROACH_RANGE + (difficulty.getAverageReach() - BASE_REACH);
	}

	@Override
	public void tick(Bot bot) {
		GameInstance game = bot.game();
		BotBody body = bot.body();
		if (game != lastGame) startGame(game);

		if (game == null || game.state != GameState.STARTED) {
			waiting.tick(bot); // waiting for the game to start, or it is over
			return;
		}
		if (!isFighting(game, bot.player())) {
			navigator.clear();
			body.stopWalking(); // dead and waiting to come back
			return;
		}

		Location me = body.location();
		if (body.isOnGround()) {
			recoveryCell = null;
			recoveryTicks = 0;
		} else if (body.isFalling() && !navigator.isJumpingAcross(body) && !BotTerrain.hasGroundBelow(me, VOID_DEPTH)) {
			recoverFromFall(bot, me);
			return;
		}

		updateTarget(game, bot, me);
		if (target == null) {
			navigator.clear();
			roaming.tick(bot);
			return;
		}

		Location them = target.getLocation();
		double flat = flatDistance(me, them);
		boolean close = flat <= CLOSE_RANGE && Math.abs(them.getY() - me.getY()) <= CLOSE_HEIGHT;
		if (close && !isGapBetween(me, them)) {
			navigator.clear();
			aim.aimAt(body, them);
			fight(bot, me, them, flat);
		} else {
			aim.reset();
			if (spotted || hasSpotted(bot, me, them)) approach(bot, me, them);
		}
	}

	private void startGame(GameInstance game) {
		lastGame = game;
		waiting = WanderBrain.calm(null, WAITING_ROOM_RADIUS, false);
		roaming = WanderBrain.restless(ROAMING_RADIUS, this::rulesFor);
		navigator.clear();
		aim.reset();
		target = null;
		leapApproved = false;
		spotted = false;
		recoveryCell = null;
		recoveryTicks = 0;
	}

	// -----------------------------------------------------------------------
	//  Getting to the enemy
	// -----------------------------------------------------------------------

	private void approach(Bot bot, Location me, Location them) {
		boolean goalMoved = navigator.isActive() && flatDistance(them, navigator.destination()) > GOAL_MOVED_BLOCKS;
		if (--ticksUntilReplan <= 0 || goalMoved) {
			ticksUntilReplan = REPLAN_TICKS + random.nextInt(REPLAN_SPREAD_TICKS);
			planWayTo(bot, me, them);
		}

		if (navigator.isActive()) {
			if (isHoldingBackFromLeap(bot, me, them)) return;
			if (navigator.follow(bot, true) != BotNavigator.Status.FOLLOWING) navigator.clear();
			return;
		}

		// No way to them from here, even with its double jump: it does not wait, it goes looking around the map
		roaming.tick(bot);
	}

	/**
	 * Looks for the one it is going to fight, the way a person who doesn't know where they are does: the head sweeps around
	 * (tipping a little up and down), and only once they are in view does it go their way. Right next to them it doesn't
	 * need to look. Returns whether it has found them.
	 */
	private boolean hasSpotted(Bot bot, Location me, Location them) {
		BotBody body = bot.body();
		double dx = them.getX() - me.getX();
		double dz = them.getZ() - me.getZ();
		float yawToThem = (float) Math.toDegrees(Math.atan2(-dx, dz));
		boolean inView = Math.abs(BotBody.wrapDegrees(yawToThem - body.yaw())) < SPOT_FIELD_OF_VIEW_DEGREES;

		if (inView || flatDistance(me, them) <= NOTICE_RANGE || ++scanTicks > SCAN_GIVE_UP_TICKS) {
			spotted = true;
			return true;
		}

		scanYaw = BotBody.wrapDegrees(scanYaw + SCAN_DEGREES_PER_TICK * scanDirection);
		body.stopWalking();
		body.setTurnSpeed(SCAN_TURN_SPEED);
		body.setTurnSmoothing(SCAN_TURN_SMOOTHING);
		body.lookInDirection(scanYaw, (float) (Math.sin(scanTicks * SCAN_PITCH_SPEED) * SCAN_PITCH_DEGREES));
		return false;
	}

	/**
	 * At the edge of a gap with someone on the island across, a double jump over is risky (landing next to them is an easy
	 * way to get knocked off), so how often it goes for it depends on the difficulty. Once it decided to, it goes.
	 */
	private boolean isHoldingBackFromLeap(Bot bot, Location me, Location them) {
		BotCell next = navigator.upcoming();
		boolean aboutToLeap = next != null && next.isGapJump() && bot.body().isOnGround();
		if (!aboutToLeap) {
			leapApproved = false;
			return false;
		}
		if (leapApproved) return false;

		if (!isSomeoneNear(bot, next) || random.nextInt(1000) < difficulty.riskyLeapPerMille()) {
			leapApproved = true;
			return false;
		}
		bot.body().stopWalking();
		bot.body().lookAt(them.getX(), me.getY() + 1.4, them.getZ());
		return true;
	}

	/** Whether an enemy is around this spot, which is where a leap would land. */
	private boolean isSomeoneNear(Bot bot, BotCell landing) {
		GameInstance game = bot.game();
		if (game == null) return false;
		for (Player candidate : game.players) {
			if (!isValidTarget(game, bot.player(), candidate)) continue;
			Location at = candidate.getLocation();
			double dx = at.getX() - landing.centerX();
			double dz = at.getZ() - landing.centerZ();
			if (dx * dx + dz * dz <= LEAP_DANGER_RADIUS * LEAP_DANGER_RADIUS && Math.abs(at.getY() - landing.y) <= LEAP_DANGER_HEIGHT) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Whether there is no floor somewhere along the line to them (so it can't just walk up and fight, and has to get across).
	 * Checked every few ticks; while it is in the air on its way across, that stays true until it lands.
	 */
	private boolean isGapBetween(Location me, Location them) {
		if (--ticksUntilGapCheck > 0) return gapToTarget;
		ticksUntilGapCheck = GAP_CHECK_TICKS;

		gapToTarget = false;
		double dx = them.getX() - me.getX();
		double dz = them.getZ() - me.getZ();
		double length = Math.sqrt(dx * dx + dz * dz);
		int samples = (int) Math.floor((length - GAP_END_MARGIN) / GAP_SAMPLE_STEP);
		for (int i = 1; i <= samples && !gapToTarget; i++) {
			double x = me.getX() + dx / length * GAP_SAMPLE_STEP * i;
			double z = me.getZ() + dz / length * GAP_SAMPLE_STEP * i;
			gapToTarget = Double.isNaN(BotTerrain.floorBelow(me.getWorld(), x, z, Math.max(me.getY(), them.getY()) + 1.0, SAFE_DROP + 2));
		}
		return gapToTarget;
	}

	private void planWayTo(Bot bot, Location me, Location them) {
		BotCell start = BotPathfinder.cellAt(me);
		BotCell goal = BotPathfinder.nearestWalkable(me.getWorld(), them.getBlockX(), them.getBlockY(), them.getBlockZ(), 2, 3, 6);
		if (start == null || goal == null) {
			navigator.clear();
			return;
		}

		BotPathfinder.Search search = BotPathfinder.search(me.getWorld(), start, goal, PATH_SPOTS_LOOKED_AT, null, rulesFor(bot));
		List<BotCell> way = search.pathTo(search.closest());
		if (way.size() > 1) navigator.start(BotPathfinder.smooth(me.getWorld(), way)); // all the way, or as near as it got
		else navigator.clear();
	}

	/** What this bot can do right now: how far its jumps carry depends on its class's double jump and any Jump Boost it has. */
	private BotPathfinder.Rules rulesFor(Bot bot) {
		return BotPathfinder.Rules.superCraftBros(bot.jumpReach());
	}

	// -----------------------------------------------------------------------
	//  Fighting up close
	// -----------------------------------------------------------------------

	private void fight(Bot bot, Location me, Location them, double flat) {
		BotBody body = bot.body();

		double dx = them.getX() - me.getX();
		double dz = them.getZ() - me.getZ();
		float yawToThem = (float) Math.toDegrees(Math.atan2(-dx, dz));
		boolean facing = Math.abs(BotBody.wrapDegrees(yawToThem - body.yaw())) < 70;

		float forward = 0;
		if (facing) {
			if (flat > approachRange) forward = 1;
			else if (flat < TOO_CLOSE_RANGE) forward = -0.3f;
			else forward = 0.4f;
		}

		float sideways = 0;
		if (flat < CLOSE_RANGE) {
			if (--ticksUntilStrafeChange <= 0) {
				strafe = random.nextBoolean() ? 1 : -1;
				if (random.nextInt(100) < NO_STRAFE_PERCENT) strafe = 0;
				ticksUntilStrafeChange = MIN_STRAFE_TICKS + random.nextInt(STRAFE_SPREAD_TICKS);
			}
			sideways = strafe;
		}

		if (body.isOnGround()) {
			float[] safe = keepOnTheIsland(me, body.yaw(), forward, sideways);
			forward = safe[0];
			sideways = safe[1];
		}

		body.walk(forward, sideways);
		body.setSprinting(forward > 0.5f && flat > TOO_CLOSE_RANGE);

		jumpIfWanted(bot, me, them, flat, forward, dx, dz);
		click(bot, me, them, flat);
	}

	/** Pressing a key toward nothing is not done: that part of the movement is dropped, or turned the other way. */
	private float[] keepOnTheIsland(Location me, float yaw, float forward, float sideways) {
		double yawRadians = Math.toRadians(yaw);
		double forwardX = -Math.sin(yawRadians);
		double forwardZ = Math.cos(yawRadians);
		double leftX = Math.cos(yawRadians);
		double leftZ = Math.sin(yawRadians);

		if (forward > 0 && !isSafe(me, forwardX, forwardZ, SAFE_STEP_AHEAD)) forward = 0;
		if (forward < 0 && !isSafe(me, -forwardX, -forwardZ, SAFE_STEP_AHEAD)) forward = 0;
		if (sideways != 0 && !isSafe(me, leftX * sideways, leftZ * sideways, SAFE_STEP_SIDEWAYS)) sideways = -sideways;
		return new float[] {forward, sideways};
	}

	/** Whether there is ground a block or so from here in that direction. */
	private boolean isSafe(Location me, double dirX, double dirZ, double ahead) {
		double length = Math.sqrt(dirX * dirX + dirZ * dirZ);
		if (length == 0) return true;

		double x = me.getX() + dirX / length * ahead;
		double z = me.getZ() + dirZ / length * ahead;
		return !Double.isNaN(BotTerrain.floorBelow(me.getWorld(), x, z, me.getY() + 1.0, SAFE_DROP));
	}

	private void jumpIfWanted(Bot bot, Location me, Location them, double flat, float forward, double dx, double dz) {
		BotBody body = bot.body();
		double higher = them.getY() - me.getY();

		if (body.isOnGround()) {
			double yawRadians = Math.toRadians(body.yaw());
			boolean landingIsSafe = isSafe(me, -Math.sin(yawRadians), Math.cos(yawRadians), SAFE_JUMP_AHEAD);
			boolean wallInTheWay = forward > 0 && BotTerrain.isWallAhead(me, dx, dz);
			boolean enemyIsHigher = higher > 1.2 && flat < 4;
			boolean hop = flat < 3.5 && random.nextInt(1000) < HOP_PER_MILLE;
			if (landingIsSafe && (wallInTheWay || enemyIsHigher || hop)) body.jump();
		} else if (higher > 2 && body.isFalling() && bot.canDoubleJump()) {
			bot.doubleJump(); // to get up to someone above
		}
	}

	/** Clicks every few ticks while they are near: some clicks land, some miss, and the damage only counts every half second anyway. */
	private void click(Bot bot, Location me, Location them, double flat) {
		if (--ticksUntilSwing > 0 || flat > SWING_RANGE) return;
		ticksUntilSwing = difficulty.swingDelay(random);

		// Each click lands from a slightly different distance, but never from further than a player could
		double reach = difficulty.reach(random);
		boolean inReach = me.distanceSquared(them) <= reach * reach;
		if (inReach && aim.isOnTarget(bot.body(), them) && !difficulty.misses(random)) bot.body().attack(target);
		else bot.body().swing();
	}

	// -----------------------------------------------------------------------
	//  Knocked off
	// -----------------------------------------------------------------------

	/** Off the island and falling into the void: a double jump back toward the closest ground, and steering to it. */
	private void recoverFromFall(Bot bot, Location me) {
		BotBody body = bot.body();
		if (recoveryTicks == 0) recoveryDelay = difficulty.voidJumpDelay(random); // a new fall
		if (recoveryCell == null) {
			recoveryCell = BotPathfinder.nearestWalkable(me.getWorld(), me.getBlockX(), me.getBlockY(), me.getBlockZ(),
					RECOVERY_RADIUS, RECOVERY_UP, RECOVERY_DOWN);
		}

		double goalX = recoveryCell != null ? recoveryCell.centerX() : target != null ? target.getLocation().getX() : me.getX();
		double goalY = recoveryCell != null ? recoveryCell.y + 1.0 : me.getY() + 1.62; // the head tips up toward the ground it is going for
		double goalZ = recoveryCell != null ? recoveryCell.centerZ() : target != null ? target.getLocation().getZ() : me.getZ();

		body.setTurnSpeed(40f);
		body.setTurnSmoothing(1f);
		body.lookAt(goalX, goalY, goalZ);
		body.walk(1, 0);
		body.setSprinting(true);

		recoveryTicks++;
		float toGoal = (float) Math.toDegrees(Math.atan2(me.getX() - goalX, goalZ - me.getZ()));
		boolean aimed = Math.abs(BotBody.wrapDegrees(toGoal - body.yaw())) < RECOVERY_AIM_DEGREES;
		// A player needs a moment to notice and press the key: how long depends on the difficulty and differs each time
		boolean reacted = recoveryTicks >= recoveryDelay;
		if (bot.canDoubleJump() && reacted && (aimed || recoveryTicks >= recoveryDelay + RECOVERY_AIM_GRACE_TICKS)) {
			bot.doubleJump();
		}
	}

	// -----------------------------------------------------------------------
	//  Who to fight
	// -----------------------------------------------------------------------

	private void updateTarget(GameInstance game, Bot bot, Location me) {
		boolean stillGood = isValidTarget(game, bot.player(), target);
		if (--ticksUntilRetarget > 0 && stillGood) return;
		ticksUntilRetarget = MIN_RETARGET_TICKS + random.nextInt(RETARGET_SPREAD_TICKS);

		Player closest = null;
		double closestDistance = Double.MAX_VALUE;
		for (Player candidate : game.players) {
			if (!isValidTarget(game, bot.player(), candidate)) continue;
			double distance = candidate.getLocation().distanceSquared(me);
			if (distance < closestDistance) {
				closest = candidate;
				closestDistance = distance;
			}
		}

		// Someone only a little closer is not worth turning around for
		boolean keep = stillGood && closest != null
				&& target.getLocation().distanceSquared(me) * SWITCH_FACTOR * SWITCH_FACTOR <= closestDistance;
		if (!keep && closest != target) {
			target = closest;
			spotted = false;
			scanTicks = 0;
			scanYaw = bot.body().yaw();
			scanDirection = random.nextBoolean() ? 1 : -1;
			aim.reset();
			navigator.clear();
		}
	}

	private boolean isValidTarget(GameInstance game, Player me, Player candidate) {
		if (candidate == null || candidate == me || !candidate.isOnline()) return false;
		if (candidate.getWorld() != me.getWorld()) return false;
		return isFighting(game, candidate) && !manager.hasSpawnProtection(candidate);
	}

	/** In the game with lives left and not waiting to come back. */
	private boolean isFighting(GameInstance game, Player player) {
		BaseClass playing = game.classes.get(player);
		return playing != null && playing.isPlayerAlive() && player.getGameMode() != GameMode.SPECTATOR;
	}

	private static double flatDistance(Location a, Location b) {
		double dx = a.getX() - b.getX();
		double dz = a.getZ() - b.getZ();
		return Math.sqrt(dx * dx + dz * dz);
	}

	private static double flatDistance(Location a, BotCell b) {
		double dx = a.getX() - b.centerX();
		double dz = a.getZ() - b.centerZ();
		return Math.sqrt(dx * dx + dz * dz);
	}
}
