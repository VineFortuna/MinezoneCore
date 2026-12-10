package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.all.DarkSethBlingClass;
import anthony.util.ItemHelper;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** The Minecade DarkSethBling: just a coal block with Sharpness IV and Knockback II (no Item Stealer or Teleporter). */
public class DarkSethBlingClassOG extends DarkSethBlingClass {

	private final ItemStack coalBlock = ItemHelper.addEnchant(ItemHelper.addEnchant(
			ItemHelper.setDetails(new ItemStack(Material.COAL_BLOCK), "" + ChatColor.DARK_GRAY + "Dark Command Block"),
			Enchantment.DAMAGE_ALL, 4), Enchantment.KNOCKBACK, 2);

	public DarkSethBlingClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	public void setItems(Inventory playerInv) {
		playerInv.setItem(0, coalBlock);
	}

	/** The action bar about the next lightning drop belongs to the Item Teleporter. */
	@Override
	public void tick(int gameTicks) {
	}

	@Override
	public ItemStack getAttackWeapon() {
		return coalBlock;
	}
}
