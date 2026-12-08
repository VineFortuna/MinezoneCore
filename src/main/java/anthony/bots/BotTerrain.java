package anthony.bots;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.EnumSet;
import java.util.Set;

/**
 * What a bot knows about the ground: what it can stand on, walk through, and must keep out of.
 * Only chunks that are loaded are looked at, so this never loads or generates anything.
 */
final class BotTerrain {

	/** Blocks a player walking around would not walk into on purpose. */
	private static final Set<Material> HAZARDS = EnumSet.of(
			Material.LAVA, Material.STATIONARY_LAVA, Material.WATER, Material.STATIONARY_WATER,
			Material.FIRE, Material.CACTUS, Material.WEB, Material.PORTAL, Material.ENDER_PORTAL,
			Material.STONE_PLATE, Material.WOOD_PLATE, Material.GOLD_PLATE, Material.IRON_PLATE,
			Material.TRIPWIRE, Material.TRIPWIRE_HOOK);

	/** Solid blocks that are not a floor: they are taller than a block, or not there to be stood on. */
	private static final Set<Material> NOT_A_FLOOR = EnumSet.of(
			Material.FENCE, Material.FENCE_GATE, Material.NETHER_FENCE, Material.COBBLE_WALL, Material.BARRIER,
			Material.SPRUCE_FENCE, Material.BIRCH_FENCE, Material.JUNGLE_FENCE, Material.DARK_OAK_FENCE,
			Material.ACACIA_FENCE, Material.SPRUCE_FENCE_GATE, Material.BIRCH_FENCE_GATE,
			Material.JUNGLE_FENCE_GATE, Material.DARK_OAK_FENCE_GATE, Material.ACACIA_FENCE_GATE);

	private BotTerrain() {}

	static boolean isLoaded(World world, double x, double z) {
		return world.isChunkLoaded((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4);
	}

	@SuppressWarnings("deprecation")
	static Material typeAt(World world, int x, int y, int z) {
		Material type = Material.getMaterial(world.getBlockTypeIdAt(x, y, z));
		return type == null ? Material.AIR : type;
	}

	/** Something to stand on. */
	static boolean isFloor(Material type) {
		return type.isSolid() && !HAZARDS.contains(type) && !NOT_A_FLOOR.contains(type);
	}

	/** Room to fly through, even over water or lava: anything that is not solid (and in a chunk that is there). */
	static boolean isOpen(World world, int x, int y, int z) {
		return world.isChunkLoaded(x >> 4, z >> 4) && !typeAt(world, x, y, z).isSolid();
	}

	/** Something a player walks through and is safe in: air, grass, a sign. */
	static boolean isFree(Material type) {
		return !type.isSolid() && !HAZARDS.contains(type);
	}

	/**
	 * The height of the floor someone could stand on at this spot, looking down from the given height, or
	 * {@link Double#NaN} if there is none that close, it is not safe, or the chunk is not there.
	 */
	static double floorBelow(World world, double x, double z, double fromY, int maxDrop) {
		if (!isLoaded(world, x, z)) return Double.NaN;

		int blockX = (int) Math.floor(x);
		int blockZ = (int) Math.floor(z);
		int top = (int) Math.floor(fromY);

		for (int y = top; y >= Math.max(0, top - maxDrop); y--) {
			Material type = typeAt(world, blockX, y, blockZ);
			if (HAZARDS.contains(type)) return Double.NaN; // would land in it or on it
			if (!type.isSolid()) continue;

			boolean room = isFree(typeAt(world, blockX, y + 1, blockZ)) && isFree(typeAt(world, blockX, y + 2, blockZ));
			return room && isFloor(type) ? y + 1.0 : Double.NaN;
		}
		return Double.NaN;
	}

	/** Whether there is something to stand on a short way below the spot: the edge of a platform is not. */
	static boolean hasGroundBelow(Location at, int maxDrop) {
		return !Double.isNaN(floorBelow(at.getWorld(), at.getX(), at.getZ(), at.getY() + 0.5, maxDrop));
	}

	/** Whether there is a solid block right at the height of the feet in that direction (to jump over). */
	static boolean isWallAhead(Location at, double dirX, double dirZ) {
		double length = Math.sqrt(dirX * dirX + dirZ * dirZ);
		if (length == 0) return false;

		int x = (int) Math.floor(at.getX() + dirX / length * 0.8);
		int z = (int) Math.floor(at.getZ() + dirZ / length * 0.8);
		if (!world(at).isChunkLoaded(x >> 4, z >> 4)) return true;

		Material feet = typeAt(world(at), x, at.getBlockY(), z);
		Material above = typeAt(world(at), x, at.getBlockY() + 1, z);
		return feet.isSolid() && !above.isSolid();
	}

	private static World world(Location location) {
		return location.getWorld();
	}
}
