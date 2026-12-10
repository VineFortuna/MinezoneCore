package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.og.sethbling.OGClasses.OGSlime;
import anthony.util.ItemHelper;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The SethBling OG Slime with 7 slime balls, and a wooden sword with Sharpness I and Knockback I. */
public class SlimeClassOG extends OGSlime {

	public SlimeClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	protected int getSlimeBallAmount() {
		return 7;
	}

	@Override
	public ItemStack getAttackWeapon() {
		return ItemHelper.addEnchant(ItemHelper.addEnchant(super.getAttackWeapon(), Enchantment.DAMAGE_ALL, 1),
				Enchantment.KNOCKBACK, 1);
	}
}
