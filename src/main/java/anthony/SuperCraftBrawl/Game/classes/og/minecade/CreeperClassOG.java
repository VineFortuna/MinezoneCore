package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.Ability;
import anthony.SuperCraftBrawl.Game.classes.og.sethbling.OGClasses.OGCreeper;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** The SethBling OG Creeper, except the TNT has a 5 second cooldown. */
public class CreeperClassOG extends OGCreeper {

	private static final double TNT_COOLDOWN_SECONDS = 5;

	private final Ability tntAbility = new Ability("&a&lDestructionators", TNT_COOLDOWN_SECONDS, player);

	public CreeperClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	public void setItems(Inventory inv) {
		super.setItems(inv);
		tntAbility.getCooldownInstance().reset();
	}

	@Override
	public void tick(int gameTicks) {
		if (isPlayerAlive()) tntAbility.updateActionBar(player, this);
	}

	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getItem();
		if (item == null || item.getType() != Material.TNT) {
			super.useItem(event);
			return;
		}
		Action action = event.getAction();
		if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
		if (player.getGameMode() == GameMode.SPECTATOR || !tntAbility.isReady()) return;

		spawnTnt();
		tntAbility.use();
	}
}
