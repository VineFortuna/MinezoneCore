package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.og.sethbling.OGClasses.OGSilverfish;
import anthony.util.ItemHelper;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Silverfish;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * The SethBling OG Silverfish (the iron hoe), but with a single Pokeball that is not thrown: right click and 3 silverfish
 * appear on every other player in the game. (Its name must not say silverfish: the game throws eggs that do.)
 */
public class SilverfishClassOG extends OGSilverfish {

	private static final int SILVERFISH_PER_PLAYER = 3;
	private static final String POKEBALL_NAME = "&7&lSwarm Pokeball";

	public SilverfishClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	public void setItems(Inventory inv) {
		super.setItems(inv);
		inv.setItem(1, ItemHelper.setDetails(ItemHelper.createMonsterEgg(EntityType.SILVERFISH, 1, POKEBALL_NAME),
				POKEBALL_NAME, "", "&7Right click to spawn " + SILVERFISH_PER_PLAYER + " silverfish", "&7on every other player"));
	}

	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getItem();
		if (item == null || item.getType() != Material.MONSTER_EGG) return;

		event.setCancelled(true);
		Action action = event.getAction();
		if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
		if (player.getGameMode() == GameMode.SPECTATOR) return;

		player.getInventory().clear(player.getInventory().getHeldItemSlot());
		for (Player target : instance.players) {
			if (target == player || checkIfDead(target, instance) || instance.HasSpectator(target)) continue;
			if (instance.getGameManager().spawnProt.containsKey(target)) continue;
			if (instance.duosMap != null && instance.team.get(target).equals(instance.team.get(player))) continue;

			for (int i = 0; i < SILVERFISH_PER_PLAYER; i++) {
				Silverfish silverfish = (Silverfish) target.getWorld().spawnCreature(target.getLocation(), EntityType.SILVERFISH);
				instance.getGameManager().customizeMob(silverfish, player);
				silverfish.setTarget(target);
			}
		}
	}
}
