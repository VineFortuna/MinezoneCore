package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.og.sethbling.OGClasses.OGIronGolem;
import anthony.util.ItemHelper;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** The SethBling OG Iron Golem (the Rose of Elevation launches whoever it hits), but the iron axe only has Knockback I. */
public class IronGolemClassOG extends OGIronGolem {

	private final ItemStack minecadeAxe = ItemHelper.setUnbreakable(ItemHelper.addEnchant(
			ItemHelper.setDetails(new ItemStack(Material.IRON_AXE), "&c&lPower Axe"), Enchantment.KNOCKBACK, 1));

	public IronGolemClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	public void setItems(Inventory inv) {
		inv.setItem(0, minecadeAxe);
		inv.setItem(1, rose);
	}

	@Override
	public ItemStack getAttackWeapon() {
		return minecadeAxe;
	}
}
