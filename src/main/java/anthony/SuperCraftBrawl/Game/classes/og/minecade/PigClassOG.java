package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.all.PigClass;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The Pig without the grilled porkchop: the plain Sharpness IV pork, and the quicker one while it has speed. */
public class PigClassOG extends PigClass {

	public PigClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	protected ItemStack getDesiredPork(boolean onFire, boolean hasSpeed) {
		return hasSpeed ? speedPork : pork;
	}
}
