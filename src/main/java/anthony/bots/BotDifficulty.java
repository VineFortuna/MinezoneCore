package anthony.bots;

import java.util.Random;

/**
 * How well a bot plays. Every number that makes a bot better or worse is here: how often a click misses, how far away it
 * lands hits (never further than a player's reach), how quickly it sees what the target does, how steady its aim is, how
 * fast it clicks, how long it takes to double jump after being knocked over the void, and how readily it jumps
 * over gaps. MEDIUM is how the bots played before there were difficulties.
 */
public enum BotDifficulty {

	//     name         color  miss  reach spread  swing   react   aim error     turn         look   void jump       gap jump
	//                         %     blocks        delay   ticks   side  up      speed        away   avg  spread     cost
	EASY("Easy",        "&a", 35, 1.90, 0.15, 5, 6, 4, 7, 0.40, 0.40, 8, 8,   20, 12, 3,    0),
	MEDIUM("Medium",    "&e", 12, 2.20, 0.12, 3, 4, 2, 4, 0.28, 0.30, 12, 10, 12, 7.5, 2,  3),
	HARD("Hard",        "&c", 5,  2.50, 0.10, 3, 3, 2, 3, 0.18, 0.20, 16, 12, 6,  4.5, 1.2, 6),
	IMPOSSIBLE("Impossible", "&4", 1, 2.75, 0.08, 2, 2, 1, 2, 0.06, 0.08, 24, 14, 0, 2, 0.8,  10);

	/** The furthest a player can hit from in survival. No bot ever hits from further than this. */
	static final double MAX_REACH = 3.0;

	private final String displayName;
	private final String color;
	private final int missPercent;
	private final double averageReach;
	private final double reachSpread;
	private final int minSwingDelay;
	private final int swingDelaySpread;
	private final int minReactionTicks;
	private final int maxReactionTicks;
	private final double sidewaysError;
	private final double verticalError;
	private final float minTurnSpeed;
	private final float turnSpeedSpread;
	private final int lookAwayPerMille;
	private final double averageVoidJumpTicks;
	private final double voidJumpSpreadTicks;
	private final int gapJumpCost;

	BotDifficulty(String displayName, String color, int missPercent, double averageReach, double reachSpread,
				  int minSwingDelay, int swingDelaySpread, int minReactionTicks, int maxReactionTicks,
				  double sidewaysError, double verticalError, float minTurnSpeed, float turnSpeedSpread,
				  int lookAwayPerMille, double averageVoidJumpTicks, double voidJumpSpreadTicks, int gapJumpCost) {
		this.displayName = displayName;
		this.color = color;
		this.missPercent = missPercent;
		this.averageReach = averageReach;
		this.reachSpread = reachSpread;
		this.minSwingDelay = minSwingDelay;
		this.swingDelaySpread = swingDelaySpread;
		this.minReactionTicks = minReactionTicks;
		this.maxReactionTicks = maxReactionTicks;
		this.sidewaysError = sidewaysError;
		this.verticalError = verticalError;
		this.minTurnSpeed = minTurnSpeed;
		this.turnSpeedSpread = turnSpeedSpread;
		this.lookAwayPerMille = lookAwayPerMille;
		this.averageVoidJumpTicks = averageVoidJumpTicks;
		this.voidJumpSpreadTicks = voidJumpSpreadTicks;
		this.gapJumpCost = gapJumpCost;
	}

	public String getDisplayName() {
		return displayName;
	}

	/** The name with its color code, like "&aEasy". */
	public String getTag() {
		return color + displayName;
	}

	public String getColor() {
		return color;
	}

	public int getMissPercent() {
		return missPercent;
	}

	public double getAverageReach() {
		return averageReach;
	}

	/** On average how long it takes, in seconds, to double jump after being knocked over the void (each jump is a bit faster or slower). */
	public double getVoidReactionSeconds() {
		return averageVoidJumpTicks / 20;
	}

	/** How often it jumps over gaps (air, water, lava), for a menu: easy bots do it whenever it saves them a walk. */
	public String getGapJumping() {
		switch (this) {
			case EASY:
				return "Very Often";
			case MEDIUM:
				return "Often";
			case HARD:
				return "Sometimes";
			default:
				return "Rarely";
		}
	}

	/** How far the distance each click lands from varies, either way, from the average reach. */
	public double getReachSpread() {
		return reachSpread;
	}

	/** Ticks between clicks: from this many... */
	public int getMinSwingDelayTicks() {
		return minSwingDelay;
	}

	/** ...to this many. */
	public int getMaxSwingDelayTicks() {
		return minSwingDelay + swingDelaySpread - 1;
	}

	/** How many ticks behind what the target does its aim is, at least... */
	public int getMinReactionTicks() {
		return minReactionTicks;
	}

	/** ...and at most. */
	public int getMaxReactionTicks() {
		return maxReactionTicks;
	}

	/** How far off, in blocks, its aim can be sideways. */
	public double getSidewaysAimError() {
		return sidewaysError;
	}

	/** How far off, in blocks, its aim can be up or down. */
	public double getVerticalAimError() {
		return verticalError;
	}

	/** The slowest and fastest its head turns when fighting, in degrees each tick. */
	public float getMinTurnSpeed() {
		return minTurnSpeed;
	}

	public float getMaxTurnSpeed() {
		return minTurnSpeed + turnSpeedSpread;
	}

	/** How many in a thousand ticks of aiming it looks away from its target for a moment. */
	public int getLookAwayPerMille() {
		return lookAwayPerMille;
	}

	/** On average how many ticks it takes to double jump after being knocked over the void, and how many either way it varies. */
	public double getAverageVoidJumpTicks() {
		return averageVoidJumpTicks;
	}

	public double getVoidJumpSpreadTicks() {
		return voidJumpSpreadTicks;
	}

	/** How many blocks of walking a jump over a gap counts as costing extra (the higher, the less it jumps over gaps). */
	public int getGapJumpCost() {
		return gapJumpCost;
	}

	/** One line for a menu. */
	public String getDescription() {
		switch (this) {
			case EASY:
				return "Misses a lot and is slow to react";
			case MEDIUM:
				return "A fair fight";
			case HARD:
				return "Rarely misses and reacts fast";
			default:
				return "Hardly ever misses and reacts at once";
		}
	}

	// -----------------------------------------------------------------------
	//  What the brains use
	// -----------------------------------------------------------------------

	/** How far away this click can land a hit: around the average, and never further than a player's reach. */
	double reach(Random random) {
		return Math.min(MAX_REACH, averageReach + (random.nextDouble() * 2 - 1) * reachSpread);
	}

	/** Ticks until the next click. */
	int swingDelay(Random random) {
		return minSwingDelay + random.nextInt(swingDelaySpread);
	}

	/** Whether this click misses, whatever the aim. */
	boolean misses(Random random) {
		return random.nextInt(100) < missPercent;
	}

	/** Ticks between being knocked over the void and pressing the second jump: around the average, but different every time. */
	int voidJumpDelay(Random random) {
		double delay = averageVoidJumpTicks + random.nextGaussian() * voidJumpSpreadTicks;
		return (int) Math.max(1, Math.round(delay));
	}

	int minReactionTicks() {
		return minReactionTicks;
	}

	int maxReactionTicks() {
		return maxReactionTicks;
	}

	double sidewaysError() {
		return sidewaysError;
	}

	double verticalError() {
		return verticalError;
	}

	float minTurnSpeed() {
		return minTurnSpeed;
	}

	float turnSpeedSpread() {
		return turnSpeedSpread;
	}

	int lookAwayPerMille() {
		return lookAwayPerMille;
	}

	/**
	 * How many blocks longer than walking a jump over a gap counts as when it plans its way: easy bots jump across whenever
	 * it is shorter, better bots only when the walk around is much longer (or there is none). Jumping across is an easy
	 * way to get knocked off.
	 */
	int gapJumpCost() {
		return gapJumpCost;
	}
}
