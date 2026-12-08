package anthony.bots;

import anthony.SuperCraftBrawl.Game.classes.ClassType;

import java.util.Arrays;
import java.util.List;

/** Everything about the bots that is a number or a list to adjust. */
final class BotSettings {

	private BotSettings() {}

	// Population

	/** How many bots are around in the lobby (the ones in a game are part of it). */
	static final int BOT_COUNT = 6;
	/** A bot leaves after this long, and another one joins: the same faces for hours would give them away. */
	static final int MIN_STAY_MINUTES = 25;
	static final int MAX_STAY_MINUTES = 70;

	/** How well the bots that join by themselves play. */
	static final BotDifficulty AUTO_DIFFICULTY = BotDifficulty.MEDIUM;

	// Super Craft Bros

	static final int MIN_BOTS_PER_GAME = 2;
	static final int MAX_BOTS_PER_GAME = 3;
	/** Classes a bot plays: free ones that are about hitting things, since bots only fight with melee. */
	static final List<ClassType> GAME_CLASSES = Arrays.asList(
			ClassType.Cactus, ClassType.Enderman, ClassType.Horse, ClassType.Rabbit, ClassType.Spider,
			ClassType.Pig, ClassType.Zombie, ClassType.Silverfish, ClassType.Villager);

	// Lobby

	/** How far from the main spawn they walk around: all of the lobby they can get to on foot. */
	static final double LOBBY_ROAM_RADIUS = 55;

	// Looks

	/** Accounts whose skin the bots wear (never their name). Anything that can't be fetched leaves the bot with a default skin. */
	static final List<String> SKIN_DONORS = Arrays.asList(
			"Notch", "jeb_", "Dinnerbone", "Grumm", "Searge", "Marc_IRL", "KrisJelbring", "deadmau5", "C418", "Xlson");

	static final List<String> NAMES = Arrays.asList(
			"PixelPanda99", "NotAhmed", "lilBlockhead", "Tomm_Cat", "RyanPlaysMC", "EmberFalls", "ZachTheGamer",
			"CreeperSlayer_", "MoonlightMia", "jxmes", "FrostByte77", "Nova_Gaming", "SushiNinja", "Danny_o7",
			"BlueberryBoi", "TheRealKyle", "Aiden_2011", "Sk1llz_", "WaffleKing12", "DarkMatter_X", "ItzLogan",
			"Mr_Cheesecake", "sophie_mc", "TwistedLegend", "CobaltKnight", "OreoCookie9", "Hxrry", "BigChungus_",
			"Ethan_Plays", "LavaLamp", "Jaxon_YT", "PotatoPrince", "Zenith_MC", "ChillZone", "Marcus_Builds",
			"DiamondDan", "Lunar_Wolf", "n0tNoah", "Ollie_T", "Brookie_", "StormRider5", "JellyBean", "CasualCarl",
			"Redstone_Ria", "AxelTheGreat", "VoidWalker_", "SnowyOwl18", "Kiwi_Kai", "TacoTuesday7", "Blaze_Bro");
}
