package anthony.bots;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;

/**
 * Finds the way for a bot, over what it can really walk: along the ground, up one block (a jump) and down off a ledge,
 * never onto anything dangerous. With the right {@link Rules} it also climbs walls and crosses gaps with its double jump.
 * A bot that follows such a way can't walk off an edge by mistake.
 */
final class BotPathfinder {

	/** What a bot can do, and so where a way can go. */
	static final class Rules {
		/** Fall damage matters (the lobby, and Flag Wars if bots ever play it): ledges only as high as a fall that does no damage. */
		static final Rules ON_FOOT = new Rules(3, 0, 0);
		/**
		 * Super Craft Bros has no fall damage, so a ledge is only as high as it is safe to be from the void (the fall must
		 * end on ground well before FighterBrain thinks it is the void). Bots also double jump up walls and across gaps.
		 */
		static final Rules SCB = new Rules(10, 4, 5);

		final int maxDrop;
		/** Walls up to this many blocks high are climbed with a double jump (0 = none, 1 is just a jump). */
		final int maxDoubleJumpUp;
		/** Gaps up to this many blocks wide are crossed with a double jump (0 = none). */
		final int maxLeapGap;

		private Rules(int maxDrop, int maxDoubleJumpUp, int maxLeapGap) {
			this.maxDrop = maxDrop;
			this.maxDoubleJumpUp = maxDoubleJumpUp;
			this.maxLeapGap = maxLeapGap;
		}
	}

	/** A leap lands at most this far above or below where it began. */
	private static final int LEAP_MAX_UP = 2;
	private static final int LEAP_MAX_DOWN = 3;
	private static final int[][] DIRECTIONS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
	private static final double STEP_COST = 1.0;
	private static final double JUMP_EXTRA_COST = 0.4;
	private static final double DROP_EXTRA_COST = 0.3;
	/** Climbing and crossing take a bot's double jump, so they are only taken when the walk is much longer. */
	private static final double CLIMB_COST = 2.5;
	private static final double CLIMB_COST_PER_BLOCK = 0.5;
	private static final double LEAP_COST = 5.0;
	/** The corners of the body, so a way close to a wall is not taken diagonally through its corner. */
	private static final double BODY_RADIUS = 0.3;
	private static final double CLEAR_STEP = 0.4;

	private BotPathfinder() {}

	/** What a search found. */
	static final class Search {
		private final Map<BotCell, BotCell> parents = new HashMap<>();
		private final Map<BotCell, Double> costs = new HashMap<>();
		private BotCell closest;
		private boolean reached;
		private boolean exhausted;

		/** Whether it got to the goal. */
		boolean reached() {
			return reached;
		}

		/** Whether it looked at everything it could get to without finding the goal: the goal can not be reached. */
		boolean exhausted() {
			return exhausted;
		}

		/** Every spot it got to, with what getting there costs. */
		Map<BotCell, Double> costs() {
			return costs;
		}

		/** The spot it got to that is closest to the goal. */
		BotCell closest() {
			return closest;
		}

		List<BotCell> pathTo(BotCell cell) {
			List<BotCell> path = new ArrayList<>();
			for (BotCell step = cell; step != null; step = parents.get(step)) path.add(step);
			Collections.reverse(path);
			return path;
		}
	}

	/** Remembers what each spot is, since a search asks about the same ones again and again. */
	private static final class Grid {
		private final World world;
		private final Map<Long, Boolean> walkable = new HashMap<>();

		Grid(World world) {
			this.world = world;
		}

		boolean isWalkable(int x, int y, int z) {
			long key = ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
			Boolean known = walkable.get(key);
			if (known == null) {
				known = BotPathfinder.isWalkable(world, x, y, z);
				walkable.put(key, known);
			}
			return known;
		}

		boolean isFree(int x, int y, int z) {
			return BotTerrain.isFree(BotTerrain.typeAt(world, x, y, z));
		}

		boolean isOpen(int x, int y, int z) {
			return BotTerrain.isOpen(world, x, y, z);
		}
	}

	// -----------------------------------------------------------------------
	//  Spots
	// -----------------------------------------------------------------------

	/** A spot a bot can stand in: something to stand on, and room for its body. */
	static boolean isWalkable(World world, int x, int y, int z) {
		if (y < 1 || !world.isChunkLoaded(x >> 4, z >> 4)) return false;
		return BotTerrain.isFloor(BotTerrain.typeAt(world, x, y - 1, z))
				&& BotTerrain.isFree(BotTerrain.typeAt(world, x, y, z))
				&& BotTerrain.isFree(BotTerrain.typeAt(world, x, y + 1, z));
	}

	/** The spot this location is in, or the closest one around it if it is in the air or inside a block. Null if there is none. */
	static BotCell cellAt(Location at) {
		return nearestWalkable(at.getWorld(), at.getBlockX(), (int) Math.floor(at.getY() + 0.05), at.getBlockZ(), 1, 1, 3);
	}

	/**
	 * The walkable spot closest to this one: looking at columns further and further out, within the given distance sideways,
	 * up and down. Null if there is none.
	 */
	static BotCell nearestWalkable(World world, int x, int y, int z, int radius, int up, int down) {
		BotCell best = null;
		double bestDistance = Double.MAX_VALUE;

		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				for (int dy = up; dy >= -down; dy--) {
					if (!isWalkable(world, x + dx, y + dy, z + dz)) continue;
					double distance = dx * dx + dz * dz + dy * dy * 1.5;
					if (distance < bestDistance) {
						bestDistance = distance;
						best = new BotCell(x + dx, y + dy, z + dz);
					}
				}
			}
		}
		return best;
	}

	// -----------------------------------------------------------------------
	//  Searching
	// -----------------------------------------------------------------------

	/**
	 * The way from one spot to another. With no goal it finds every spot it can get to instead (for a bot that just wants
	 * somewhere to go). It looks at no more than that many spots, and only at the ones the zone allows.
	 */
	static Search search(World world, BotCell start, BotCell goal, int maxSpots, Predicate<BotCell> zone, Rules rules) {
		Search search = new Search();
		Grid grid = new Grid(world);

		PriorityQueue<Node> queue = new PriorityQueue<>();
		queue.add(new Node(start, 0, 0));
		search.costs.put(start, 0.0);
		search.closest = start;
		double closestDistance = goal == null ? 0 : distance(start, goal);

		int looked = 0;
		List<BotCell> neighbors = new ArrayList<>(8);
		while (!queue.isEmpty() && looked < maxSpots) {
			Node node = queue.poll();
			if (node.cost > search.costs.get(node.cell)) continue; // a cheaper way here was found since

			looked++;
			if (goal != null && node.cell.equals(goal)) {
				search.reached = true;
				search.closest = node.cell;
				return search;
			}

			if (goal != null) {
				double distance = distance(node.cell, goal);
				if (distance < closestDistance) {
					closestDistance = distance;
					search.closest = node.cell;
				}
			}

			neighbors.clear();
			neighbors(grid, node.cell, neighbors, rules);
			for (BotCell next : neighbors) {
				if (zone != null && !zone.test(next)) continue;

				double cost = node.cost + stepCost(node.cell, next);
				Double known = search.costs.get(next);
				if (known != null && known <= cost) continue;

				search.costs.put(next, cost);
				search.parents.put(next, node.cell);
				queue.add(new Node(next, cost, goal == null ? 0 : distance(next, goal)));
			}
		}

		search.exhausted = queue.isEmpty();
		return search;
	}

	private static final class Node implements Comparable<Node> {
		final BotCell cell;
		final double cost;
		final double priority;

		Node(BotCell cell, double cost, double distanceToGoal) {
			this.cell = cell;
			this.cost = cost;
			this.priority = cost + distanceToGoal;
		}

		@Override
		public int compareTo(Node other) {
			return Double.compare(priority, other.priority);
		}
	}

	private static double distance(BotCell from, BotCell to) {
		return Math.abs(from.x - to.x) + Math.abs(from.z - to.z) + Math.abs(from.y - to.y);
	}

	private static double stepCost(BotCell from, BotCell to) {
		if (to.move == BotCell.Move.DOUBLE_JUMP_UP) return CLIMB_COST + CLIMB_COST_PER_BLOCK * (to.y - from.y);
		if (to.move == BotCell.Move.LEAP) return LEAP_COST + from.flatDistanceTo(to);
		double cost = STEP_COST;
		if (to.y > from.y) cost += JUMP_EXTRA_COST;
		if (to.y < from.y) cost += DROP_EXTRA_COST * (from.y - to.y);
		return cost;
	}

	/** The spots a bot can get to from this one: level, up one (a jump), down off a ledge, and what its rules add. */
	private static void neighbors(Grid grid, BotCell from, List<BotCell> out, Rules rules) {
		for (int[] direction : DIRECTIONS) {
			int x = from.x + direction[0];
			int z = from.z + direction[1];
			int before = out.size();

			if (grid.isWalkable(x, from.y, z)) {
				out.add(new BotCell(x, from.y, z));
			} else if (grid.isWalkable(x, from.y + 1, z) && grid.isFree(from.x, from.y + 2, from.z)) {
				out.add(new BotCell(x, from.y + 1, z));
			} else if (grid.isFree(x, from.y, z) && grid.isFree(x, from.y + 1, z)) {
				addDrop(grid, x, from.y, z, rules.maxDrop, out);
			}

			if (out.size() == before && rules.maxDoubleJumpUp >= 2) addClimb(grid, from, x, z, rules.maxDoubleJumpUp, out);
			if (rules.maxLeapGap > 0) addLeaps(grid, from, direction, rules.maxLeapGap, out);
		}
	}

	/** A wall higher than a block: up to the first top of it a double jump gets to, if there is room above to go up. */
	private static void addClimb(Grid grid, BotCell from, int x, int z, int maxUp, List<BotCell> out) {
		for (int up = 2; up <= maxUp; up++) {
			if (!grid.isFree(from.x, from.y + up + 1, from.z)) return; // a ceiling over where it jumps from
			if (grid.isWalkable(x, from.y + up, z)) {
				out.add(new BotCell(x, from.y + up, z, BotCell.Move.DOUBLE_JUMP_UP));
				return;
			}
		}
	}

	/**
	 * Across a gap in this direction (where there is no floor to walk on, only air, water or lava): every place on the
	 * other side that a running jump and a double jump reach.
	 */
	private static void addLeaps(Grid grid, BotCell from, int[] direction, int maxGap, List<BotCell> out) {
		int nextX = from.x + direction[0];
		int nextZ = from.z + direction[1];
		if (grid.isWalkable(nextX, from.y, nextZ) || grid.isWalkable(nextX, from.y + 1, nextZ)) return; // just walk

		for (int distance = 1; distance <= maxGap + 1; distance++) {
			int x = from.x + direction[0] * distance;
			int z = from.z + direction[1] * distance;

			if (distance >= 2) {
				for (int up = LEAP_MAX_UP; up >= -LEAP_MAX_DOWN; up--) {
					if (grid.isWalkable(x, from.y + up, z)) {
						out.add(new BotCell(x, from.y + up, z, BotCell.Move.LEAP));
						break;
					}
				}
			}

			// It flies at head height, so that has to be open to go on past here (the first column also at its feet, to step off)
			if (!grid.isOpen(x, from.y + 1, z) || !grid.isOpen(x, from.y + 2, z)) return;
			if (distance == 1 && !grid.isOpen(x, from.y, z)) return;
		}
	}

	/** Walking off a ledge: the first place down that can be stood on, if it is not too far. */
	private static void addDrop(Grid grid, int x, int fromY, int z, int maxDrop, List<BotCell> out) {
		for (int drop = 1; drop <= maxDrop; drop++) {
			if (grid.isWalkable(x, fromY - drop, z)) {
				out.add(new BotCell(x, fromY - drop, z));
				return;
			}
			if (!grid.isFree(x, fromY - drop, z)) return;
		}
	}

	// -----------------------------------------------------------------------
	//  Making a way look walked by a person
	// -----------------------------------------------------------------------

	/**
	 * Takes out the corners a person would cut: wherever a stretch of the way is level and clear in a straight line, the
	 * steps in between are left out, so the bot walks the line.
	 */
	static List<BotCell> smooth(World world, List<BotCell> path) {
		List<BotCell> smooth = new ArrayList<>();
		int index = 0;
		smooth.add(path.get(0));

		while (index < path.size() - 1) {
			int next = index + 1;
			for (int candidate = path.size() - 1; candidate > index + 1; candidate--) {
				if (isClearLine(world, path, index, candidate)) {
					next = candidate;
					break;
				}
			}
			smooth.add(path.get(next));
			index = next;
		}
		return smooth;
	}

	/** Level all the way, and room for the whole body along the straight line between the two. */
	private static boolean isClearLine(World world, List<BotCell> path, int from, int to) {
		BotCell start = path.get(from);
		BotCell end = path.get(to);
		for (int i = from; i <= to; i++) {
			if (path.get(i).y != start.y) return false;
			if (i > from && path.get(i).move != BotCell.Move.WALK) return false; // a climb or a leap is its own step
		}

		double length = start.flatDistanceTo(end);
		int samples = (int) Math.ceil(length / CLEAR_STEP);
		for (int i = 1; i < samples; i++) {
			double progress = (double) i / samples;
			double x = start.centerX() + (end.centerX() - start.centerX()) * progress;
			double z = start.centerZ() + (end.centerZ() - start.centerZ()) * progress;

			for (int cornerX = -1; cornerX <= 1; cornerX += 2) {
				for (int cornerZ = -1; cornerZ <= 1; cornerZ += 2) {
					int blockX = (int) Math.floor(x + cornerX * BODY_RADIUS);
					int blockZ = (int) Math.floor(z + cornerZ * BODY_RADIUS);
					if (!isWalkable(world, blockX, start.y, blockZ)) return false;
				}
			}
		}
		return true;
	}
}
