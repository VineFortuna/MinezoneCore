package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.Game.classes.og.OGMode;
import anthony.util.ChatColorHelper;
import org.bukkit.entity.Player;

import java.util.EnumMap;
import java.util.Map;

/**
 * How the classes played on Minecade (the SCB OG game, {@link OGMode#MINECADE}). Each class that played differently has its
 * own file here, named after the class it replaces (CactusClassOG.java, EnderDragonClassOG.java, ...), extending it and
 * overriding what was different. The ones that played like in SethBling's OG are taken from the sethbling package, and a
 * class with no version at all plays as normal. Minecade's own names for the Mooshroom and Piglin Brute are BabyCow and
 * ButterGolem (see {@link #getTag}).
 */
public final class OGClasses {

	/** The classes of the SCB OG game, the ones that were on Minecade (Wizard is still to come). Anvil, Bunny, Ocelot and Potato play as normal. */
	private static final ClassType[] CLASSES = {
			// Donor
			ClassType.Slime, ClassType.Bat, ClassType.Bedrock, ClassType.EnderDragon, ClassType.Firework, ClassType.Ghast,
			ClassType.Herobrine, ClassType.IronGolem, ClassType.MagmaCube, ClassType.Mooshroom, ClassType.PiglinBrute,
			ClassType.SethBling,
			// Free
			ClassType.Blaze, ClassType.Cactus, ClassType.Creeper, ClassType.Enderman, ClassType.FlintAndSteel,
			ClassType.Horse, ClassType.Pig, ClassType.Silverfish, ClassType.Skeleton, ClassType.Spider, ClassType.Squid,
			ClassType.Wither,
			// Token
			ClassType.WitherSkeleton, ClassType.Sheep, ClassType.Anvil, ClassType.Bunny, ClassType.Ocelot,
				ClassType.Chicken, ClassType.DarkSethBling, ClassType.Notch, ClassType.Potato, ClassType.Summoner,
				ClassType.Vampire};

	/** What /class calls the classes that have another name here than usual. */
	private static final Map<ClassType, String> COMMAND_NAMES = new EnumMap<>(ClassType.class);

	static {
		COMMAND_NAMES.put(ClassType.Mooshroom, "BabyCow");
		COMMAND_NAMES.put(ClassType.PiglinBrute, "ButterGolem");
		COMMAND_NAMES.put(ClassType.WitherSkeleton, "WitherSk");
	}

	private OGClasses() {
	}

	/** The classes that can be played in the SCB OG game. */
	public static ClassType[] getClasses() {
		return CLASSES.clone();
	}

	/** The Minecade version of this class, or null when it has none (it plays as normal). */
	public static BaseClass create(ClassType type, GameInstance instance, Player player) {
		switch (type) {
			case Bedrock: return new BedrockClassOG(instance, player);
			case EnderDragon: return new EnderDragonClassOG(instance, player);
			case Herobrine: return new HerobrineClassOG(instance, player);
			case IronGolem: return new IronGolemClassOG(instance, player);
			case Slime: return new SlimeClassOG(instance, player);
			case Mooshroom: return new BabyCowClassOG(instance, player);
			case PiglinBrute: return new ButterGolemClassOG(instance, player);
			case Creeper: return new CreeperClassOG(instance, player);
			case FlintAndSteel: return new FlintAndSteelClassOG(instance, player);
			case Horse: return new HorseClassOG(instance, player);
			case Pig: return new PigClassOG(instance, player);
			case Silverfish: return new SilverfishClassOG(instance, player);
			case Spider: return new SpiderClassOG(instance, player);
			case WitherSkeleton: return new WitherSkeletonClassOG(instance, player);
			case Sheep: return new SheepClassOG(instance, player);
			case Chicken: return new ChickenClassOG(instance, player);
			case DarkSethBling: return new DarkSethBlingClassOG(instance, player);
			case Summoner: return new SummonerClassOG(instance, player);
			case Vampire: return new VampireClassOG(instance, player);

			// Played like in SethBling's OG
			case Blaze:
			case Cactus:
			case Enderman:
			case Skeleton:
			case Squid:
			case Wither:
			case Ghast:
			case MagmaCube:
				return anthony.SuperCraftBrawl.Game.classes.og.sethbling.OGClasses.create(type, instance, player);

			default:
				return null;
		}
	}

	/** The name typed in /class for this class in the SCB OG game (BabyCow, WitherSk, ...), which is its usual name for most. */
	public static String getCommandName(ClassType type) {
		String renamed = COMMAND_NAMES.get(type);
		return renamed != null ? renamed : type.name();
	}

	/** The SCB OG class that goes by this name in /class, or null. Only the classes of the game count. */
	public static ClassType fromCommandName(String name) {
		for (ClassType type : CLASSES) {
			if (getCommandName(type).equalsIgnoreCase(name)) return type;
		}
		return null;
	}

	/** Whether this is a name that only exists in the SCB OG game (BabyCow, ButterGolem, WitherSk). */
	public static boolean isOnlyNamedHere(String name) {
		for (String renamed : COMMAND_NAMES.values()) {
			if (renamed.equalsIgnoreCase(name)) return true;
		}
		return false;
	}

	/** How this class is named in the SCB OG game, or null when it keeps its usual name. */
	public static String getTag(ClassType type) {
		switch (type) {
			case Bedrock: return ChatColorHelper.color("&0&l&oBedrock&r");
			case EnderDragon: return ChatColorHelper.color("&5&lEnder&0&lDragon&r");
			case Mooshroom: return ChatColorHelper.color("&c&l&oBabyCow&r");
			case PiglinBrute: return ChatColorHelper.color("&6&lButterGolem&r");
			case WitherSkeleton: return ChatColorHelper.color("&0&lWitherSk&r");
			case Notch: return ChatColorHelper.color("&0&lNotch&r");
			case Summoner: return ChatColorHelper.color("&0&lSummoner&r");
			default: return null;
		}
	}
}
