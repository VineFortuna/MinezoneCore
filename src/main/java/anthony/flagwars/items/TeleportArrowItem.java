package anthony.flagwars.items;

import anthony.util.ItemHelper;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * The only arrow the Teleport Bow can shoot, and the Teleport Bow is the only bow that can shoot it. Glows so it
 * can't be mistaken for a regular arrow. Which bow gets which arrow is enforced in FWPlayerListener#onShootBow.
 */
public final class TeleportArrowItem {

	public static final String NAME = "Teleport Arrow";

	private TeleportArrowItem() {
	}

	public static ItemStack create() {
		return ItemHelper.setGlowing(ItemHelper.setDetails(new ItemStack(Material.ARROW), "&d" + NAME,
				"&7Only works with the",
				"&7Teleport Bow."), true);
	}

	public static boolean matches(ItemStack item) {
		if (ItemHelper.isAirOrNull(item) || item.getType() != Material.ARROW) return false;
		ItemMeta meta = item.getItemMeta();
		return meta != null && meta.hasDisplayName()
				&& meta.getDisplayName().contains(NAME);
	}
}
