package anthony.bots;

import org.bukkit.Location;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

/**
 * How a bot aims at someone, the way a hand on a mouse does: it sees where they were a moment ago, not where they are,
 * it aims a little off and the little changes, the head eases toward it instead of locking on, and now and then it looks
 * away. So it misses someone who moves sideways close to it, and hits someone who runs straight at it.
 */
final class BotAim {

	/** How many ticks old what it sees can be. */
	private static final int MIN_REACTION_TICKS = 2;
	private static final int MAX_REACTION_TICKS = 4;
	private static final int HISTORY_TICKS = MAX_REACTION_TICKS + 1;
	/** How far off the middle of the body it aims, in blocks, sideways and up or down. */
	private static final double SIDEWAYS_ERROR = 0.28;
	private static final double VERTICAL_ERROR = 0.3;
	private static final int MIN_WOBBLE_TICKS = 5;
	private static final int WOBBLE_SPREAD_TICKS = 8;
	private static final float MIN_TURN_SPEED = 12f;
	private static final float TURN_SPEED_SPREAD = 10f;
	private static final float TURN_SMOOTHING = 0.38f;
	/** Looks away this often (a chance each tick, in thousandths) and for this many ticks. */
	private static final int LOOK_AWAY_PER_MILLE = 12;
	private static final int MIN_LOOK_AWAY_TICKS = 5;
	private static final int LOOK_AWAY_SPREAD_TICKS = 9;
	private static final double CHEST_HEIGHT = 1.0;
	private static final double EYE_HEIGHT = 1.62;
	/** A hit lands if the head points within this many blocks of the middle of the body. */
	private static final double HIT_RADIUS = 0.42;

	private final Random random;
	private final Deque<double[]> seen = new ArrayDeque<>();

	private int reactionTicks = MIN_REACTION_TICKS;
	private double errorX;
	private double errorY;
	private double errorZ;
	private int ticksUntilWobble;
	private int lookAwayTicks;
	private float lookAwayYaw;
	private float lookAwayPitch;

	BotAim(Random random) {
		this.random = random;
	}

	/** Forgets who it was aiming at. */
	void reset() {
		seen.clear();
		lookAwayTicks = 0;
	}

	/** Looks at the target for this tick and turns the head a little toward where it saw them. */
	void aimAt(BotBody body, Location target) {
		remember(target);

		if (lookAwayTicks > 0) {
			lookAwayTicks--;
			body.lookInDirection(lookAwayYaw, lookAwayPitch);
		} else {
			if (random.nextInt(1000) < LOOK_AWAY_PER_MILLE) startLookingAway(body);
			double[] where = seenAt(reactionTicks);
			updateError();
			body.lookAt(where[0] + errorX, where[1] + CHEST_HEIGHT + errorY, where[2] + errorZ);
		}

		body.setTurnSpeed(MIN_TURN_SPEED + random.nextFloat() * TURN_SPEED_SPREAD);
		body.setTurnSmoothing(TURN_SMOOTHING);
	}

	/** Whether the head points at the target closely enough for a hit to land, the way the crosshair would be on the body. */
	boolean isOnTarget(BotBody body, Location target) {
		Location me = body.location();
		double dx = target.getX() - me.getX();
		double dy = target.getY() + CHEST_HEIGHT - (me.getY() + EYE_HEIGHT);
		double dz = target.getZ() - me.getZ();
		double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (distance < 0.5) return true;

		double yaw = Math.toRadians(body.yaw());
		double pitch = Math.toRadians(body.pitch());
		double lookX = -Math.sin(yaw) * Math.cos(pitch);
		double lookY = -Math.sin(pitch);
		double lookZ = Math.cos(yaw) * Math.cos(pitch);

		double along = lookX * dx + lookY * dy + lookZ * dz; // how far the target is in the direction it looks
		if (along <= 0) return false;

		double offX = dx - lookX * along;
		double offY = dy - lookY * along;
		double offZ = dz - lookZ * along;
		return Math.sqrt(offX * offX + offY * offY + offZ * offZ) <= HIT_RADIUS;
	}

	private void remember(Location target) {
		seen.addLast(new double[] {target.getX(), target.getY(), target.getZ()});
		if (seen.size() > HISTORY_TICKS) seen.removeFirst();
	}

	/** Where the target was that many ticks ago (or the oldest it knows of). */
	private double[] seenAt(int ticksAgo) {
		double[] found = seen.peekFirst();
		int back = 0;
		for (java.util.Iterator<double[]> it = seen.descendingIterator(); it.hasNext(); back++) {
			double[] position = it.next();
			if (back == ticksAgo) return position;
			found = position;
		}
		return found;
	}

	private void updateError() {
		if (--ticksUntilWobble > 0) return;

		ticksUntilWobble = MIN_WOBBLE_TICKS + random.nextInt(WOBBLE_SPREAD_TICKS);
		errorX = (random.nextDouble() - 0.5) * 2 * SIDEWAYS_ERROR;
		errorZ = (random.nextDouble() - 0.5) * 2 * SIDEWAYS_ERROR;
		errorY = (random.nextDouble() - 0.5) * 2 * VERTICAL_ERROR;
		reactionTicks = MIN_REACTION_TICKS + random.nextInt(MAX_REACTION_TICKS - MIN_REACTION_TICKS + 1);
	}

	/** A glance at something else, a bit to the side and lower: the hand drifts. */
	private void startLookingAway(BotBody body) {
		lookAwayTicks = MIN_LOOK_AWAY_TICKS + random.nextInt(LOOK_AWAY_SPREAD_TICKS);
		lookAwayYaw = body.yaw() + (random.nextBoolean() ? 1 : -1) * (25 + random.nextInt(45));
		lookAwayPitch = 5 + random.nextInt(25);
	}
}
