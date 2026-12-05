package anthony.bots;

import org.bukkit.Location;

import java.util.Collections;
import java.util.List;

/** Walks a bot along a way from {@link BotPathfinder}: looks where it is going, walks, and jumps up the steps. */
final class BotNavigator {

	enum Status { FOLLOWING, ARRIVED, STUCK }

	/** A spot is reached when the feet are this close to its middle. */
	private static final double REACHED = 0.5;
	private static final double MAX_HEIGHT_ERROR = 1.3;
	private static final double JUMP_DISTANCE = 1.7;
	private static final int STUCK_JUMP_TICKS = 8;
	private static final int STUCK_TICKS = 30;
	private static final double MIN_PROGRESS = 0.03;
	private static final float TURN_SPEED = 14f;
	private static final float TURN_SMOOTHING = 0.3f;
	/** The head turns this far from the way before the legs wait for it. */
	private static final float WALK_WHILE_TURNING_DEGREES = 60f;
	private static final double STRAIGHT_TOLERANCE_DEGREES = 15;

	private List<BotCell> path = Collections.emptyList();
	private int index;
	private int stuckTicks;
	private double lastX;
	private double lastZ;

	/** Starts along this way, from where the bot is. */
	void start(List<BotCell> path) {
		this.path = path;
		this.index = path.size() > 1 ? 1 : path.size();
		this.stuckTicks = 0;
		this.lastX = Double.NaN;
	}

	boolean isActive() {
		return index < path.size();
	}

	void clear() {
		path = Collections.emptyList();
		index = 0;
	}

	/** The spot it is going to in the end, or null. */
	BotCell destination() {
		return path.isEmpty() ? null : path.get(path.size() - 1);
	}

	Status follow(Bot bot, boolean sprint) {
		BotBody body = bot.body();
		Location me = body.location();

		BotCell next = null;
		double distance = 0;
		while (index < path.size()) {
			next = path.get(index);
			double dx = next.centerX() - me.getX();
			double dz = next.centerZ() - me.getZ();
			distance = Math.sqrt(dx * dx + dz * dz);
			if (distance >= REACHED || Math.abs(me.getY() - next.y) >= MAX_HEIGHT_ERROR) break;

			index++;
			stuckTicks = 0;
		}
		if (index >= path.size()) {
			body.stopWalking();
			return Status.ARRIVED;
		}

		BotCell look = index + 1 < path.size() ? path.get(index + 1) : next;
		body.setTurnSpeed(TURN_SPEED);
		body.setTurnSmoothing(TURN_SMOOTHING);
		body.lookAt(look.centerX(), me.getY() + 1.4, look.centerZ());

		float yawToNext = (float) Math.toDegrees(Math.atan2(me.getX() - next.centerX(), next.centerZ() - me.getZ()));
		boolean facing = Math.abs(BotBody.wrapDegrees(yawToNext - body.yaw())) < WALK_WHILE_TURNING_DEGREES;
		body.walk(facing ? 1 : 0, 0);
		body.setSprinting(sprint && facing);

		boolean stepUp = next.y > (int) Math.floor(me.getY() + 0.05) && distance < JUMP_DISTANCE;
		if (stepUp || stuckTicks >= STUCK_JUMP_TICKS) body.jump();

		return trackProgress(body, me);
	}

	private Status trackProgress(BotBody body, Location me) {
		double moved = Double.isNaN(lastX) ? 1 : Math.abs(me.getX() - lastX) + Math.abs(me.getZ() - lastZ);
		lastX = me.getX();
		lastZ = me.getZ();

		if (body.isOnGround()) stuckTicks = moved < MIN_PROGRESS ? stuckTicks + 1 : 0;
		return stuckTicks >= STUCK_TICKS ? Status.STUCK : Status.FOLLOWING;
	}

	/**
	 * How far the rest of the way is in a straight line on level ground, from where the bot is: a long stretch is somewhere a
	 * person might run, or double jump over.
	 */
	double straightLengthAhead(Location me) {
		if (!isActive()) return 0;

		double length = 0;
		double fromX = me.getX();
		double fromZ = me.getZ();
		double firstDirection = Double.NaN;

		for (int i = index; i < path.size(); i++) {
			BotCell cell = path.get(i);
			if (cell.y != path.get(index).y) break;

			double dx = cell.centerX() - fromX;
			double dz = cell.centerZ() - fromZ;
			double direction = Math.toDegrees(Math.atan2(dz, dx));
			if (Double.isNaN(firstDirection)) firstDirection = direction;
			if (Math.abs(BotBody.wrapDegrees((float) (direction - firstDirection))) > STRAIGHT_TOLERANCE_DEGREES) break;

			length += Math.sqrt(dx * dx + dz * dz);
			fromX = cell.centerX();
			fromZ = cell.centerZ();
		}
		return length;
	}
}
