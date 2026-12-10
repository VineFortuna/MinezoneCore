package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.all.MooshroomClass;
import anthony.util.ItemHelper;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.util.ArrayList;

/** The Mooshroom (called BabyCow on Minecade), but Mommy's Milk only cancels every effect you have. */
public class BabyCowClassOG extends MooshroomClass {

	public BabyCowClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	public void setItems(Inventory inv) {
		super.setItems(inv);
		inv.setItem(2, ItemHelper.setDetails(new ItemStack(Material.MILK_BUCKET),
				"&r&lMommy's Milk &7(Right Click)", "", "&7Right click to cancel", "&7every effect you have"));
	}

	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getItem();
		Action action = event.getAction();
		if (item == null || item.getType() != Material.MILK_BUCKET) return;
		if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
		if (player.getGameMode() == GameMode.SPECTATOR) return;

		event.setCancelled(true);
		for (PotionEffect effect : new ArrayList<>(player.getActivePotionEffects())) {
			player.removePotionEffect(effect.getType());
		}
		player.getInventory().clear(player.getInventory().getHeldItemSlot());
		player.sendMessage(instance.color("&2&l(!) &rYour &eMommy's Milk &rcancelled all your effects"));
	}
}
