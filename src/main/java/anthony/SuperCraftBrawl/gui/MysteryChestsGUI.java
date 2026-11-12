package anthony.SuperCraftBrawl.gui;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.mysterychest.ChestRarity;
import anthony.SuperCraftBrawl.mysterychest.ChestStorage;
import anthony.SuperCraftBrawl.mysterychest.MysteryChestLoot;
import anthony.SuperCraftBrawl.playerdata.PlayerData;
import anthony.util.ItemHelper;
import anthony.util.SoundManager;
import fr.minuskube.inv.ClickableItem;
import fr.minuskube.inv.SmartInventory;
import fr.minuskube.inv.content.InventoryContents;
import fr.minuskube.inv.content.InventoryProvider;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The lobby MysteryChest menu: one chest per tier (COMMON to LEGENDARY).
 * Left-click opens a chest the player owns, right-click buys one with tokens (it is only saved to
 * their chests, not opened).
 */
public class MysteryChestsGUI implements InventoryProvider {

    /** Chests at least this expensive ask "are you sure?" before they're bought, so a misclick can't cost 500 tokens. */
    private static final int CONFIRM_FROM_COST = 200;

    /** Inner columns of row 1 that hold the four chests. */
    private static final int[] CHEST_COLUMNS = {1, 3, 5, 7};

    public Core main;
    public SmartInventory inv;
    private final Location loc;

    public MysteryChestsGUI(Core main, Location loc) {
        inv = SmartInventory.builder()
                .id("myInventory")
                .provider(this)
                .size(3, 9)
                .title(main.color("&d&lMYSTERY CHESTS"))
                .build();
        this.main = main;
        this.loc = loc;
    }

    @Override
    public void init(Player player, InventoryContents contents) {
        PlayerData data = main.getDataManager().getPlayerData(player);
        if (data == null) return;

        contents.fillBorders(ClickableItem.empty(ItemHelper.getGlassFiller()));

        ChestRarity[] tiers = ChestRarity.values();
        for (int i = 0; i < tiers.length; i++) {
            contents.set(1, CHEST_COLUMNS[i], chestItem(player, data, tiers[i]));
        }
    }

    private ClickableItem chestItem(final Player player, final PlayerData data, final ChestRarity tier) {
        boolean canAfford = data.tokens >= tier.cost;
        ChestStorage storage = main.getChestStorage();
        final int owned = storage == null ? 0 : storage.getChests(player, tier);

        List<String> lore = new ArrayList<>();
        lore.add("");
        lore.add("&7Price: " + (canAfford ? "&e" : "&c") + tier.cost + " Tokens");
        lore.add("&7You own: " + (owned > 0 ? "&a" : "&c") + owned);
        lore.add("");
        lore.addAll(MysteryChestLoot.oddsLore(tier));
        lore.add("");
        lore.add(owned > 0 ? "&eLeft-click &7to open" : "&8Left-click to open");
        lore.add(canAfford ? "&eRight-click &7to buy" : "&8Right-click to buy");

        ItemStack icon = ItemHelper.setDetails(new ItemStack(tier.chestIcon),
                tier.color + "&l" + tier.label + " CHEST", lore.toArray(new String[0]));
        if (tier == ChestRarity.LEGENDARY)
            ItemHelper.setGlowing(icon, true);
        ItemHelper.setHideFlags(icon, true);

        return ClickableItem.of(icon, e -> {
            if (e.isLeftClick()) {
                // Open one they own. If they have none the manager tells them so, and the menu stays open.
                if (main.getMysteryChestManager().openChest(player, loc, tier)) {
                    SoundManager.playClickSound(player);
                    inv.close(player);
                } else {
                    SoundManager.playErrorSound(player);
                }
            } else if (e.isRightClick()) {
                // Buy one. It is only saved to their chests, the menu stays open so they can buy more.
                if (data.tokens < tier.cost) {
                    SoundManager.playErrorSound(player);
                    main.getMysteryChestManager().buyChest(player, tier); // tells them how many tokens they need
                } else if (tier.cost >= CONFIRM_FROM_COST) {
                    SoundManager.playClickSound(player);
                    new ConfirmationGUI(main, "Buy " + tier.niceName() + " (" + tier.cost + " Tokens)",
                            p -> {
                                main.getMysteryChestManager().buyChest(p, tier);
                                inv.open(p); // back to the menu with the new counts
                            },
                            null).inv.open(player);
                } else {
                    if (main.getMysteryChestManager().buyChest(player, tier))
                        SoundManager.playClickSound(player);
                    inv.open(player); // redraw with the new counts
                }
            }
        });
    }

    @Override
    public void update(Player player, InventoryContents contents) {
        // no-op
    }
}
