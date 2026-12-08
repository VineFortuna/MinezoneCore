package anthony.bots;

/** A spot where a bot can stand: the block its feet are in. */
final class BotCell {

	/** How a bot gets into a spot from the one before it on its way. */
	enum Move {
		/** Walking, up a block (a jump) or down off a ledge. */
		WALK,
		/** Up a wall higher than a jump gets to: a jump, and a double jump at the top of it. */
		DOUBLE_JUMP_UP,
		/** Across a gap of air, water or lava that a running jump crosses. */
		JUMP_ACROSS,
		/** Across a gap that takes a running jump and a double jump at the top of it. */
		DOUBLE_JUMP_ACROSS
	}

	final int x;
	final int y;
	final int z;
	/** Not part of what makes two spots the same: it only says how this way of getting there goes. */
	final Move move;

	BotCell(int x, int y, int z) {
		this(x, y, z, Move.WALK);
	}

	BotCell(int x, int y, int z, Move move) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.move = move;
	}

	/** Whether getting here is a jump over a gap (so there is no floor to walk on until it is across). */
	boolean isGapJump() {
		return move == Move.JUMP_ACROSS || move == Move.DOUBLE_JUMP_ACROSS;
	}

	double centerX() {
		return x + 0.5;
	}

	double centerZ() {
		return z + 0.5;
	}

	double flatDistanceTo(BotCell other) {
		double dx = x - other.x;
		double dz = z - other.z;
		return Math.sqrt(dx * dx + dz * dz);
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) return true;
		if (!(other instanceof BotCell)) return false;
		BotCell cell = (BotCell) other;
		return x == cell.x && y == cell.y && z == cell.z;
	}

	@Override
	public int hashCode() {
		return 31 * (31 * x + y) + z;
	}

	@Override
	public String toString() {
		return x + "," + y + "," + z;
	}
}
