package anthony.bots;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Random;

/**
 * Standing around the way a player does while they wait: looking about, glancing at whoever is close, and now and then
 * a hop. Used in the lobby and while waiting for a game to start.
 */
final class BotIdle {

	private static final double GLANCE_RANGE = 10;

	private final Random random = new Random();
	private int ticksUntilGlance = 20 + random.nextInt(60);
	private int ticksUntilHop = 600 + random.nextInt(1200);

	void tick(Bot bot) {
		BotBody body = bot.body();
		body.stopWalking();

		if (--ticksUntilGlance <= 0) {
			lookSomewhere(bot);
			ticksUntilGlance = 50 + random.nextInt(160);
		}
		if (--ticksUntilHop <= 0) {
			body.jump();
			ticksUntilHop = 600 + random.nextInt(1800);
		}
	}

	/** Mostly at a player who is near, otherwise somewhere around, a little up or down. */
	private void lookSomewhere(Bot bot) {
		BotBody body = bot.body();
		body.setTurnSpeed(3 + random.nextInt(4));
		body.setTurnSmoothing(0.12f); // eases in and out like a hand on a mouse

		Player human = random.nextInt(100) < 45 ? bot.nearestHuman(GLANCE_RANGE) : null;
		if (human != null) {
			Location eyes = human.getEyeLocation();
			body.lookAt(eyes.getX(), eyes.getY(), eyes.getZ());
		} else {
			body.lookInDirection(body.yaw() + random.nextInt(141) - 70, random.nextInt(31) - 10);
		}
	}
}
