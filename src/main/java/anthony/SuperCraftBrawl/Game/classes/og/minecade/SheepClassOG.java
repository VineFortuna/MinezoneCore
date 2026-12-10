package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.all.SheepClass;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * The Minecade Sheep: it starts with a plain white wool and right clicking it gives a red, blue, green or purple one (no
 * Wool Enchanter). A kill gives another switch, like the normal Sheep. Its name stays white on the scoreboard.
 */
public class SheepClassOG extends SheepClass {

	private static final List<WoolType> WOOLS = Arrays.asList(WoolType.RED, WoolType.BLUE, WoolType.GREEN, WoolType.PURPLE);

	private final Random random = new Random();
	private int switches;

	public SheepClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	public void setItems(Inventory playerInv) {
		super.setItems(playerInv);
		playerInv.setItem(1, null); // no Wool Enchanter
		switches = 1;
	}

	/** The name never takes the color of the wool. */
	@Override
	protected ChatColor getTagColor(WoolType type) {
		return ChatColor.WHITE;
	}

	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getItem();
		Action action = event.getAction();
		if (item == null || item.getType() != Material.WOOL) return;
		if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

		event.setCancelled(true);
		if (!isPlayerAlive()) return;
		if (switches <= 0) {
			player.sendMessage(instance.color("&c&l(!) &rGet a kill to switch your wool again"));
			return;
		}
		switches--;

		List<WoolType> options = new ArrayList<>(WOOLS);
		options.remove(getCurrentWool());
		WoolType type = options.get(random.nextInt(options.size()));
		giveWool(type, createWool(type));
	}

	private ItemStack createWool(WoolType type) {
		switch (type) {
			case RED: return createRedWool();
			case BLUE: return createBlueWool();
			case GREEN: return createGreenWool();
			default: return createPurpleWool();
		}
	}

	@Override
	public void killEvent(Player damagerPlayer) {
		if (instance.classes.containsKey(damagerPlayer) && !checkIfDead(player, instance)) {
			switches++;
			damagerPlayer.sendMessage(instance.color("&r&l(!) &rYou got a kill and now you can switch your wool color if you'd like!"));
		}
	}
}
