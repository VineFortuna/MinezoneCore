package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.all.FlintAndSteelClass;
import anthony.util.ItemHelper;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

/**
 * A Flint (Sharpness III) and an Iron Ingot (Knockback II): hit someone with the Flint, then with the Iron Ingot within a
 * second, and they are set on fire for 5 seconds. (Nothing of the Flint&Steel fusion.)
 */
public class FlintAndSteelClassOG extends FlintAndSteelClass {

	private static final long COMBO_WINDOW_MILLIS = 1000;
	private static final int FIRE_TICKS = 5 * 20;

	private final ItemStack flint = ItemHelper.addEnchant(ItemHelper.setDetails(new ItemStack(Material.FLINT),
			"&8&lFlint", "", "&7Hit someone with the &8&lFlint&7, then with the", "&f&lSteel &7within a second to set them on fire"),
			Enchantment.DAMAGE_ALL, 3);
	private final ItemStack steel = ItemHelper.addEnchant(ItemHelper.setDetails(new ItemStack(Material.IRON_INGOT),
			"&f&lSteel", "", "&7Hit someone with the &8&lFlint&7, then with the", "&f&lSteel &7within a second to set them on fire"),
			Enchantment.KNOCKBACK, 2);

	private UUID flintVictim;
	private long flintHitAt;

	public FlintAndSteelClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	public void setItems(Inventory inv) {
		flintVictim = null;
		inv.setItem(0, flint);
		inv.setItem(1, steel);
	}

	@Override
	public ItemStack getAttackWeapon() {
		return flint;
	}

	@Override
	public void doDamage(EntityDamageByEntityEvent event) {
		if (!isPlayerAlive() || !(event.getEntity() instanceof Player)) return;

		Player victim = (Player) event.getEntity();
		if (instance.getGameManager().spawnProt.containsKey(victim)) return;
		if (instance.duosMap != null && instance.team.get(victim).equals(instance.team.get(player))) return;

		Material held = player.getItemInHand().getType();
		if (held == Material.FLINT) {
			flintVictim = victim.getUniqueId();
			flintHitAt = System.currentTimeMillis();
		} else if (held == Material.IRON_INGOT && victim.getUniqueId().equals(flintVictim)
				&& System.currentTimeMillis() - flintHitAt <= COMBO_WINDOW_MILLIS) {
			flintVictim = null;
			victim.setFireTicks(FIRE_TICKS);
			player.sendMessage(instance.color("&2&l(!) &rYou set &e" + victim.getName() + " &ron fire"));
		}
	}
}
