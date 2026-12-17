package anthony.SuperCraftBrawl.gui;

import anthony.SuperCraftBrawl.Core;
import anthony.util.ChatColorHelper;
import anthony.util.ItemHelper;
import anthony.util.SoundManager;
import fr.minuskube.inv.ClickableItem;
import fr.minuskube.inv.SmartInventory;
import fr.minuskube.inv.content.InventoryContents;
import fr.minuskube.inv.content.InventoryProvider;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Opened from the lobby's Extras item (the emerald): the active games, and the SCB classes. */
public class ExtrasGUI implements InventoryProvider {

	public Core main;
	public SmartInventory inv;

	public ExtrasGUI(Core main) {
		inv = SmartInventory.builder().id("extras").provider(this).size(3, 9)
				.title(ChatColorHelper.color("&8&lExtras")).build();
		this.main = main;
	}

	@Override
	public void init(Player player, InventoryContents contents) {
		ItemStack pane = ItemHelper.setDetails(new ItemStack(Material.STAINED_GLASS_PANE, 1, (short) 7), " ");
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				if (row == 0 || row == 2 || col == 0 || col == 8) {
					contents.set(row, col, ClickableItem.of(pane, e -> {}));
				}
			}
		}

		// Active Games, the same menu the Eye of Ender item used to open
		contents.set(1, 3, ClickableItem.of(
				ItemHelper.setDetails(new ItemStack(Material.EYE_OF_ENDER),
						"&6&lACTIVE GAMES",
						"",
						"&7See the games that are running",
						"&7and join or spectate one",
						"",
						"&eClick to view!"),
				e -> {
					SoundManager.playClickSound(player);
					new ActiveGamesGUI(main).inv.open(player);
				}));

		// SCB Classes, the Class Selector
		contents.set(1, 5, ClickableItem.of(
				ItemHelper.setDetails(new ItemStack(Material.ENCHANTED_BOOK),
						"&6&lSCB CLASSES",
						"",
						"&7Browse every Super Craft Bros class,",
						"&7see which ones you have unlocked",
						"&7and pick your favorites",
						"",
						"&eClick to view!"),
				e -> {
					SoundManager.playClickSound(player);
					new ClassesGUI(main).inv.open(player);
				}));
	}

	@Override
	public void update(Player player, InventoryContents contents) {
	}
}
