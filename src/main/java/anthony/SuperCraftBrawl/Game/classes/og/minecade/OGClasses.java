package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.Game.classes.og.OGMode;
import org.bukkit.entity.Player;

/**
 * How the classes played on Minecade (the SCB OG game, {@link OGMode#MINECADE}). Each class that played differently has its
 * own file here, named after the class it replaces (CactusClassOG.java, EnderDragonClassOG.java, ...), extending it and
 * overriding what was different. A class with no file here plays as normal. They are added to {@link #create} as they are
 * written.
 */
public final class OGClasses {

	private OGClasses() {
	}

	/** The Minecade version of this class, or null when it has none (it plays as normal). */
	public static BaseClass create(ClassType type, GameInstance instance, Player player) {
		switch (type) {
			default:
				return null;
		}
	}
}
