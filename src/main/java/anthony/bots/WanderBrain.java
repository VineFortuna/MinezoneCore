package anthony.bots;

import anthony.parkour.Arenas;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;

/**
 * A bot with nothing to do but be around (or, when restless, a bot that is looking for someone and keeps on the move): it stands for a while, looking about, then walks to some other spot far enough
 * away to be worth the walk, and stands there. Spots can be anywhere it can get to on foot around its home, so it covers
 * the whole place, goes up steps and down ledges, and never steps off an edge or into water or lava. Now and then it runs
 * and, where there is a long straight stretch, it double jumps along it, like players do in the lobby.
 */
final class WanderBrain implements BotBrain {

	/** How many spots are looked at to find where it can go: more is a bigger area but takes longer to work out. */
	private static final int SPOTS_LOOKED_AT = 1500;
	/** A trip is at least this far (as it has to be walked), when there is anywhere that far. */
	private static final double MIN_TRIP = 8;
	private static final double MIN_ANY_TRIP = 3;
	private static final int CANDIDATES_COMPARED = 3;
	private static final int VERTICAL_RANGE = 12;
	/** A restless bot goes all over a map: its islands are at all heights. */
	private static final int RESTLESS_VERTICAL_RANGE = 25; // (less than LOST_DEPTH)
	/** A restless bot looks around for a moment between trips, and goes far. */
	private static final int RESTLESS_MIN_STAND_TICKS = 5;
	private static final int RESTLESS_STAND_SPREAD_TICKS = 30;
	private static final double RESTLESS_MIN_TRIP = 16;
	/** Walking past this close to the start or end of a parkour would begin or end a run. */
	private static final double PARKOUR_KEEP_AWAY = 8;
	private static final int SPRINT_CHANCE_PERCENT = 40;
	private static final int DOUBLE_JUMP_CHANCE_PERCENT = 30;
	/** A double jump carries about this far, so the straight stretch must be longer than that. */
	private static final double MIN_DOUBLE_JUMP_STRAIGHT = 14;
	private static final float DOUBLE_JUMP_AIM_DEGREES = 20f;
	/** Below its home by this much is the void. */
	private static final double LOST_DEPTH = 30;
	private static final int MIN_STAND_TICKS = 60;
	private static final int STAND_SPREAD_TICKS = 240;
	private static final int LONG_STAND_CHANCE_PERCENT = 10;
	private static final int LONG_STAND_TICKS = 500;

	private final Random random = new Random();
	private final BotIdle idle = new BotIdle();
	private final BotNavigator navigator = new BotNavigator();
	private final double radius;
	private final boolean avoidParkour;
	private final Function<Bot, BotPathfinder.Rules> rules;
	private final boolean restless;

	/** Where it lives; null until it is first seen, and then it is where it was. */
	private Location home;
	private int ticksStanding = 20 + random.nextInt(100);
	private boolean sprinting;
	private boolean planDoubleJump;
	private boolean airJumpDone;

	/** A bot that wanders within that many blocks of this place (or of where it first is, if there is none). */
	private WanderBrain(Location home, double radius, boolean avoidParkour, Function<Bot, BotPathfinder.Rules> rules, boolean restless) {
		this.home = home == null ? null : home.clone();
		this.radius = radius;
		this.avoidParkour = avoidParkour;
		this.rules = rules;
		this.restless = restless;
	}

	/** Wanders on foot, standing around for a good while between trips: the lobby, or waiting for a game to start. */
	static WanderBrain calm(Location home, double radius, boolean avoidParkour) {
		return new WanderBrain(home, radius, avoidParkour, bot -> BotPathfinder.Rules.ON_FOOT, false);
	}

	/** Always on the move, over every island it can climb or jump to (by the rules it is given, which can change): looking for someone to fight. */
	static WanderBrain restless(double radius, Function<Bot, BotPathfinder.Rules> rules) {
		return new WanderBrain(null, radius, false, rules, true);
	}

	@Override
	public void tick(Bot bot) {
		Location here = bot.body().location();
		if (home == null) home = here.clone();

		if (here.getY() < home.getY() - LOST_DEPTH) {
			navigator.clear();
			bot.teleportTo(home); // it fell somewhere it should not have been
			return;
		}

		if (navigator.isActive()) travel(bot, here);
		else stand(bot, here);
	}

	// -----------------------------------------------------------------------
	//  Standing
	// -----------------------------------------------------------------------

	private void stand(Bot bot, Location here) {
		idle.tick(bot);
		if (--ticksStanding > 0) return;

		ticksStanding = standTicks();
		planTrip(bot, here);
	}

	private int standTicks() {
		if (restless) return RESTLESS_MIN_STAND_TICKS + random.nextInt(RESTLESS_STAND_SPREAD_TICKS);
		if (random.nextInt(100) < LONG_STAND_CHANCE_PERCENT) return LONG_STAND_TICKS + random.nextInt(LONG_STAND_TICKS);
		return MIN_STAND_TICKS + random.nextInt(STAND_SPREAD_TICKS);
	}

	// -----------------------------------------------------------------------
	//  Going somewhere
	// -----------------------------------------------------------------------

	private void planTrip(Bot bot, Location here) {
		BotCell start = BotPathfinder.cellAt(here);
		if (start == null) return;

		World world = here.getWorld();
		BotPathfinder.Search reachable = BotPathfinder.search(world, start, null, SPOTS_LOOKED_AT, this::isInsideArea, rules.apply(bot));
		BotCell destination = pickDestination(reachable);
		if (destination == null) return;

		navigator.start(BotPathfinder.smooth(world, reachable.pathTo(destination)));
		sprinting = random.nextInt(100) < SPRINT_CHANCE_PERCENT;
		planDoubleJump = random.nextInt(100) < DOUBLE_JUMP_CHANCE_PERCENT;
		airJumpDone = false;
	}

	/** Somewhere far enough, the farthest of a few picked at random so it does not always stay near. */
	private BotCell pickDestination(BotPathfinder.Search reachable) {
		List<BotCell> far = cellsAtLeast(reachable, restless ? RESTLESS_MIN_TRIP : MIN_TRIP);
		List<BotCell> candidates = far.isEmpty() ? cellsAtLeast(reachable, MIN_ANY_TRIP) : far;
		if (candidates.isEmpty()) return null;

		BotCell best = null;
		double bestCost = -1;
		for (int i = 0; i < CANDIDATES_COMPARED; i++) {
			BotCell candidate = candidates.get(random.nextInt(candidates.size()));
			double cost = reachable.costs().get(candidate);
			if (cost > bestCost) {
				best = candidate;
				bestCost = cost;
			}
		}
		return best;
	}

	private List<BotCell> cellsAtLeast(BotPathfinder.Search reachable, double cost) {
		List<BotCell> cells = new ArrayList<>();
		for (Map.Entry<BotCell, Double> entry : reachable.costs().entrySet()) {
			if (entry.getValue() >= cost) cells.add(entry.getKey());
		}
		return cells;
	}

	private void travel(Bot bot, Location here) {
		BotBody body = bot.body();
		BotNavigator.Status status = navigator.follow(bot, sprinting);

		if (status != BotNavigator.Status.FOLLOWING) {
			navigator.clear();
			body.stopWalking();
			return;
		}
		if (planDoubleJump && !airJumpDone) doubleJumpAlong(bot, here);
	}

	/** On a long straight stretch: a jump, and a second one in the air. */
	private void doubleJumpAlong(Bot bot, Location here) {
		BotBody body = bot.body();
		if (body.isOnGround()) {
			boolean straight = navigator.straightLengthAhead(here) >= MIN_DOUBLE_JUMP_STRAIGHT;
			if (straight && isAimedAlongPath(body, here)) body.jump();
		} else if (body.isFalling()) {
			bot.doubleJump();
			airJumpDone = true;
		}
	}

	/** Whether the bot looks the way it is going (the jump goes where it looks). */
	private boolean isAimedAlongPath(BotBody body, Location here) {
		BotCell destination = navigator.destination();
		if (destination == null) return false;

		float toDestination = (float) Math.toDegrees(Math.atan2(here.getX() - destination.centerX(), destination.centerZ() - here.getZ()));
		return Math.abs(BotBody.wrapDegrees(toDestination - body.yaw())) < DOUBLE_JUMP_AIM_DEGREES;
	}

	// -----------------------------------------------------------------------
	//  Where it may go
	// -----------------------------------------------------------------------

	/** Within reach of home, not far above or below it, and away from the parkour. */
	private boolean isInsideArea(BotCell cell) {
		double dx = cell.centerX() - home.getX();
		double dz = cell.centerZ() - home.getZ();
		if (dx * dx + dz * dz > radius * radius) return false;
		if (Math.abs(cell.y - home.getY()) > (restless ? RESTLESS_VERTICAL_RANGE : VERTICAL_RANGE)) return false;
		return !avoidParkour || !isNearParkour(cell);
	}

	private boolean isNearParkour(BotCell cell) {
		for (Arenas arena : Arenas.values()) {
			if (isNear(arena.getInstance().startLoc, cell) || isNear(arena.getInstance().endLoc, cell)) return true;
		}
		return false;
	}

	private boolean isNear(Location point, BotCell cell) {
		if (point.getWorld() != home.getWorld()) return false;
		double dx = point.getX() - cell.centerX();
		double dz = point.getZ() - cell.centerZ();
		return dx * dx + dz * dz < PARKOUR_KEEP_AWAY * PARKOUR_KEEP_AWAY;
	}
}
