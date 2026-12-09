package anthony.SuperCraftBrawl.Game.classes.og;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import org.bukkit.entity.Player;

/**
 * The two OG game modes, which play the classes differently (each has its own package of classes next to this one).
 * A game is in one of them or in neither (see {@link GameInstance#getOGMode()}).
 */
public enum OGMode {

	/** How the classes played in SethBling's Super Craft Bros: the OG maps and the SethBling OG preset. */
	SETHBLING,
	/** How the classes and the lightning drops played on Minecade: the SCB OG game. */
	MINECADE;

	/** This mode's version of the class, or null when the class plays as normal in this mode. */
	public BaseClass createClass(ClassType type, GameInstance instance, Player player) {
		switch (this) {
			case SETHBLING:
				return anthony.SuperCraftBrawl.Game.classes.og.sethbling.OGClasses.create(type, instance, player);
			default:
				return anthony.SuperCraftBrawl.Game.classes.og.minecade.OGClasses.create(type, instance, player);
		}
	}
}
