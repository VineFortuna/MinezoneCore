package anthony.bots;

import java.util.HashMap;
import java.util.Map;

/**
 * How far and how high a bot gets with a jump, and with a jump followed by a double jump at its top: worked out by
 * stepping through the same motion the server gives a player (gravity, air drag, the pull of the held forward key), not
 * guessed. It depends on two things: the velocity the class's double jump gives (its baseVerticalJump), and the Jump
 * Boost the bot has (from its class or from a jump pad), which makes the first jump higher.
 *
 * Distances are in blocks, from where the bot leaves the ground, to where its feet come down on a floor that many
 * blocks higher (negative: lower) than the one it left.
 */
final class BotJumpReach {

	private static final double GRAVITY = 0.08;
	private static final double DRAG = 0.98;
	private static final double AIR_FRICTION = 0.91;
	/** What the held forward key adds to the speed each tick in the air, while sprinting. */
	private static final double AIR_PUSH = 0.026;
	/** The speed a sprinting bot is carrying when it jumps (what is left after the ground's friction), and what a sprinting jump adds to it: a plain jump then carries about 4 blocks, as in the game. */
	private static final double SPRINT_SPEED = 0.153;
	private static final double SPRINT_JUMP_BOOST = 0.2;
	/** The server's double jump sends the bot forward at only this speed (with the head level), and up with the class's velocity. */
	private static final double DOUBLE_JUMP_FORWARD = 0.2;
	private static final double BASE_JUMP = 0.42;
	private static final double JUMP_BOOST_PER_LEVEL = 0.1;
	/** The feet must clear a ledge by this much to get onto it. */
	private static final double LEDGE_CLEARANCE = 0.1;

	private static final int LOWEST = -12;
	private static final int HIGHEST = 12;
	private static final int MAX_TICKS = 200;
	private static final Map<Long, BotJumpReach> CACHE = new HashMap<>();

	private final double[] plain = new double[HIGHEST - LOWEST + 1];
	private final double[] doubled = new double[HIGHEST - LOWEST + 1];
	private final int maxUpPlain;
	private final int maxUpDoubled;
	private final double maxFlat;

	/** The reach for a class's double jump velocity and a Jump Boost level (0 = none, 1 = Jump Boost I). */
	static BotJumpReach of(double doubleJumpVelocity, int jumpBoostLevel) {
		long key = Math.round(doubleJumpVelocity * 100) * 100 + jumpBoostLevel;
		synchronized (CACHE) {
			return CACHE.computeIfAbsent(key, k -> new BotJumpReach(doubleJumpVelocity, jumpBoostLevel));
		}
	}

	private BotJumpReach(double doubleJumpVelocity, int jumpBoostLevel) {
		double jumpVelocity = BASE_JUMP + JUMP_BOOST_PER_LEVEL * jumpBoostLevel;
		int plainUp = 0;
		int doubledUp = 0;
		double flat = 0;

		for (int dy = LOWEST; dy <= HIGHEST; dy++) {
			int slot = dy - LOWEST;
			plain[slot] = fly(jumpVelocity, -1, dy);
			doubled[slot] = fly(jumpVelocity, doubleJumpVelocity, dy);
			if (plain[slot] >= 0 && dy > plainUp) plainUp = dy;
			if (doubled[slot] >= 0 && dy > doubledUp) doubledUp = dy;
			flat = Math.max(flat, Math.max(plain[slot], doubled[slot]));
		}
		this.maxUpPlain = plainUp;
		this.maxUpDoubled = doubledUp;
		this.maxFlat = flat;
	}

	/**
	 * The distance a jump (and, with a double jump velocity of 0 or more, the double jump at the top of it) carries, to
	 * come down on a floor that many blocks above. -1 if it never gets that high.
	 */
	private static double fly(double jumpVelocity, double doubleJumpVelocity, int dy) {
		double x = 0;
		double y = 0;
		double vx = SPRINT_SPEED + SPRINT_JUMP_BOOST;
		double vy = jumpVelocity;
		double peak = 0;
		boolean doubleJumped = doubleJumpVelocity < 0; // (never going to, for the plain jump)

		for (int tick = 0; tick < MAX_TICKS; tick++) {
			vx += AIR_PUSH;
			x += vx;
			y += vy;
			peak = Math.max(peak, y);
			vx *= AIR_FRICTION;
			vy = (vy - GRAVITY) * DRAG;

			if (!doubleJumped && vy < 0) { // at the top, the second jump
				doubleJumped = true;
				vx = DOUBLE_JUMP_FORWARD;
				vy = doubleJumpVelocity;
			}
			if (vy < 0 && y <= dy) return peak >= dy + LEDGE_CLEARANCE ? x : -1;
		}
		return -1;
	}

	/** How far a jump (or a jump and double jump) carries to a floor that many blocks higher. -1 if it can't get up there. */
	double reach(int up, boolean doubleJump) {
		if (up < LOWEST || up > HIGHEST) return -1;
		return (doubleJump ? doubled : plain)[up - LOWEST];
	}

	/** The highest ledge, in blocks, that a jump (or a jump and a double jump) gets onto. */
	int maxUp(boolean doubleJump) {
		return doubleJump ? maxUpDoubled : maxUpPlain;
	}

	/** The furthest it carries on any level. */
	double maxFlat() {
		return maxFlat;
	}
}
