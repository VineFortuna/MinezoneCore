package anthony.bots;

import net.minecraft.server.v1_8_R3.Entity;
import net.minecraft.server.v1_8_R3.EntityPlayer;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;

/**
 * What a bot can do with its body, the way a player does it: walk, sprint, jump, turn its head and hit.
 * <p>
 * It uses the server's own movement (the same acceleration, friction, gravity and knockback a player has), only the keys
 * are pressed by the brain instead of by someone at a keyboard. Turning the head is gradual, never a snap.
 */
final class BotBody {

	private static final double EYE_HEIGHT = 1.62;
	/** A jump can be repeated once this many ticks are over, like holding the key down. */
	private static final int JUMP_DELAY_TICKS = 10;
	/** The most the head turns in one tick, so it can't turn faster than a hand can move a mouse. */
	private static final float MAX_PITCH_STEP = 25f;

	private final EntityPlayer handle;

	private float forward;
	private float strafe;
	private float yawGoal;
	private float pitchGoal;
	private float turnStep = 10f;
	/** The part of the way to where it looks that the head turns each tick: less than 1 eases in and out like a hand does. */
	private float turnSmoothing = 1f;
	private int ticksSinceJump = JUMP_DELAY_TICKS;

	BotBody(EntityPlayer handle) {
		this.handle = handle;
		this.yawGoal = handle.yaw;
		this.pitchGoal = handle.pitch;
	}

	// -----------------------------------------------------------------------
	//  What the brain asks for
	// -----------------------------------------------------------------------

	/** Keys held down: forward is 1 for W and -1 for S, strafe is 1 for A (left) and -1 for D. */
	void walk(float forward, float strafe) {
		this.forward = forward;
		this.strafe = strafe;
	}

	void stopWalking() {
		walk(0, 0);
		handle.setSprinting(false);
	}

	void setSprinting(boolean sprinting) {
		handle.setSprinting(sprinting);
	}

	/** Jumps if it is standing on something and has not jumped a moment ago. */
	boolean jump() {
		if (!handle.onGround || ticksSinceJump < JUMP_DELAY_TICKS) return false;
		handle.bF();
		ticksSinceJump = 0;
		return true;
	}

	/** The head turns toward this, a few degrees each tick. */
	void lookAt(double x, double y, double z) {
		double dx = x - handle.locX;
		double dy = y - (handle.locY + EYE_HEIGHT);
		double dz = z - handle.locZ;
		yawGoal = (float) Math.toDegrees(Math.atan2(-dx, dz));
		pitchGoal = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
	}

	void lookInDirection(float yaw, float pitch) {
		yawGoal = yaw;
		pitchGoal = pitch;
	}

	/** Degrees the head turns each tick at most: slow for looking around, fast for fighting. */
	void setTurnSpeed(float degreesPerTick) {
		turnStep = degreesPerTick;
	}

	/** 1 turns at the full speed until it is there; less, a part of what is left each tick, so it eases in and out. */
	void setTurnSmoothing(float smoothing) {
		turnSmoothing = smoothing;
	}

	/** Swings the arm, like a left click that hits nothing. */
	void swing() {
		handle.bw();
	}

	/** Swings the arm and hits, like a left click on that entity. */
	void attack(org.bukkit.entity.Entity target) {
		Entity victim = ((CraftEntity) target).getHandle();
		handle.bw();
		handle.attack(victim);
	}

	/** What a client does when the server tells it it was pushed: from now on it moves like that. */
	void setMotion(double x, double y, double z) {
		handle.motX = x;
		handle.motY = y;
		handle.motZ = z;
	}

	// -----------------------------------------------------------------------
	//  What it is doing
	// -----------------------------------------------------------------------

	boolean isOnGround() {
		return handle.onGround;
	}

	/** Whether it is going down in the air: after a jump's top, or off an edge. */
	boolean isFalling() {
		return !handle.onGround && handle.motY < 0;
	}

	boolean isBlocked() {
		return handle.positionChanged;
	}

	boolean isSprinting() {
		return handle.isSprinting();
	}

	float yaw() {
		return handle.yaw;
	}

	float pitch() {
		return handle.pitch;
	}

	Location location() {
		return handle.getBukkitEntity().getLocation();
	}

	// -----------------------------------------------------------------------
	//  Each tick
	// -----------------------------------------------------------------------

	/** Turns the head a little, then lets the server move the body the way the held keys say, and takes the fall damage. */
	void update() {
		turnHead();
		ticksSinceJump++;

		handle.ba = forward;
		handle.aZ = strafe;

		double heightBefore = handle.locY;
		handle.l(); // what a player gets with each movement packet: the living update, which moves the body
		handle.a(handle.locY - heightBefore, handle.onGround); // and what that packet's handling does about a fall
	}

	private void turnHead() {
		float yawDifference = wrapDegrees(yawGoal - handle.yaw);
		float yawChange = clamp(yawDifference * turnSmoothing, turnStep);
		float pitchChange = clamp((pitchGoal - handle.pitch) * turnSmoothing, Math.min(turnStep, MAX_PITCH_STEP));

		handle.yaw = wrapDegrees(handle.yaw + yawChange);
		handle.pitch = Math.max(-90f, Math.min(90f, handle.pitch + pitchChange));
		handle.aK = handle.yaw; // the head follows where it is turned to
	}

	private static float clamp(float value, float limit) {
		return Math.max(-limit, Math.min(limit, value));
	}

	/** The same angle, between -180 and 180. */
	static float wrapDegrees(float degrees) {
		float wrapped = degrees % 360f;
		if (wrapped >= 180f) wrapped -= 360f;
		if (wrapped < -180f) wrapped += 360f;
		return wrapped;
	}
}
