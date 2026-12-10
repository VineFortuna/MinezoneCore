package anthony.SuperCraftBrawl.Game.classes.og.gui;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.Game.classes.og.OGMode;
import anthony.SuperCraftBrawl.Game.map.OGMaps;
import anthony.util.ItemHelper;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * What the class menus show in an OG game: the names and colors the classes have in it (the SCB OG game renames some of
 * them), and the paper that says which classes can be played. Outside an OG game everything is as usual.
 */
public final class OGClassDisplay {

	private OGClassDisplay() {
	}

	/** The name of this class for this player: the game they are in can name it differently. */
	public static String name(Core main, Player player, ClassType type) {
		GameInstance game = main.getGameManager().GetInstanceOfPlayer(player);
		return game == null ? type.getTag() : game.classTag(type);
	}

	/** The paper that explains why the menus are short in this game, and lists the classes that can be played. */
	public static ItemStack infoItem(Core main, GameInstance game) {
		boolean minecade = game.getOGMode() == OGMode.MINECADE;

		List<String> lore = new ArrayList<>();
		if (minecade) {
			lore.add(main.color("&7This is SCB OG, so only the"));
			lore.add(main.color("&7classes from Minecade can be played."));
		} else {
			lore.add(main.color("&7This is an OG map, so only the"));
			lore.add(main.color("&7original characters can be played."));
		}
		lore.add("");

		ClassType[] classes = minecade ? game.getSelectableClasses() : OGMaps.getClasses();
		for (ClassType type : classes) lore.add(game.classTag(type));

		return ItemHelper.setDetails(new ItemStack(Material.PAPER),
				main.color(minecade ? "&6&lSCB OG" : "&6&lOG Map"), lore.toArray(new String[0]));
	}
}
