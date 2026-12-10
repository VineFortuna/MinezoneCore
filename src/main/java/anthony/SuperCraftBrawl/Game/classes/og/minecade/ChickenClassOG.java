package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.all.ChickenClass;
import anthony.util.ItemHelper;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The Minecade Chicken: the eggs hit harder and a kill doesn't give any back. */
public class ChickenClassOG extends ChickenClass {

	/** What an egg does around where it lands, in health points (the normal Chicken's does 4). */
	private static final double EGG_DAMAGE = 6.0;

	public ChickenClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	protected double getEggDamage() {
		return EGG_DAMAGE;
	}

	@Override
	protected ItemStack getBarrier() {
		return ItemHelper.setDetails(new ItemStack(Material.BARRIER), instance.color("&c&lOut of Eggs!"));
	}

	@Override
	public void killEvent(Player damagerPlayer) {
		// The eggs don't regenerate
	}
}
