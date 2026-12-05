package anthony.bots;

/** A spot where a bot can stand: the block its feet are in. */
final class BotCell {

	final int x;
	final int y;
	final int z;

	BotCell(int x, int y, int z) {
		this.x = x;
		this.y = y;
		this.z = z;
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
