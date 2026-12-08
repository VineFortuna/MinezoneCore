package anthony.SuperCraftBrawl.Game.map;

import anthony.SuperCraftBrawl.Game.classes.ClassType;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/**
 * The OG Minecade maps, where only the original characters can be played. Everything else about a game on them
 * (unlocks, ranks, levels, Frenzy) works as usual, just with this shorter list of classes.
 */
public final class OGMaps {

	private static final Set<String> MAPS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"StrongholdOG", "TheEndOG", "NetherFortressOG", "MushroomOG", "TowerControl", "VillageOG", "MansionOG")));

	private static final Set<ClassType> CLASSES = Collections.unmodifiableSet(EnumSet.of(
			ClassType.Blaze, ClassType.EnderDragon, ClassType.Cactus, ClassType.Squid, ClassType.Silverfish,
			ClassType.Creeper, ClassType.PiglinBrute, ClassType.Slime, ClassType.Herobrine, ClassType.Bat,
			ClassType.Ghast, ClassType.Mooshroom, ClassType.IronGolem, ClassType.Zombie, ClassType.Wither,
			ClassType.Spider, ClassType.Skeleton, ClassType.MagmaCube));

	private OGMaps() {
	}

	public static boolean isOGMap(Maps map) {
		return map != null && MAPS.contains(map.name());
	}

	public static boolean isOGClass(ClassType type) {
		return CLASSES.contains(type);
	}

	/** The OG classes, in the order of the class list. */
	public static ClassType[] getClasses() {
		return CLASSES.toArray(new ClassType[0]);
	}
}
