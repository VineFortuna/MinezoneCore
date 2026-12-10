package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.og.sethbling.OGClasses.OGPiglinBrute;
import anthony.util.ItemHelper;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The SethBling OG Piglin Brute (10 gold balls, none back on a kill), under its Minecade names: Budder Balls and Budder Axe. */
public class ButterGolemClassOG extends OGPiglinBrute {

	public ButterGolemClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	public ItemStack getGoldBalls() {
		return ItemHelper.setDetails(new ItemStack(Material.GOLD_BLOCK, 1),
				"&6&lBudder Balls", "&7Right click to throw DEADLY budder balls!");
	}

	@Override
	public ItemStack getAttackWeapon() {
		return ItemHelper.setDetails(super.getAttackWeapon(), "&6&lBudder Axe");
	}
}
