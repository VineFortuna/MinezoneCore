package anthony.SuperCraftBrawl.cosmetics;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.mysterychest.ChestRarity;
import anthony.SuperCraftBrawl.mysterychest.ChestStorage;
import anthony.SuperCraftBrawl.mysterychest.MysteryChestLoot;
import anthony.util.ItemHelper;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * A cosmetic that's won from MysteryChests. Ownership is stored permanently by the
 * ChestStorage, and the "how to unlock" lines at the bottom of the icon come from
 * MysteryChestLoot, so every chest cosmetic describes itself the same way.
 * <p>
 * Subclass anonymously and override whatever the cosmetic actually does (onEquip, tick, ...).
 */
public abstract class ChestCosmetic extends Cosmetic {

    protected final Core main;
    private final ChestRarity rarity;
    private final ItemStack iconBase;
    private final String[] description;

    /**
     * @param iconBase    what the icon looks like (never modified, a copy is made per icon)
     * @param description gray lore lines under the name (& color codes)
     */
    protected ChestCosmetic(Core main, CosmeticType type, String id, String displayName,
                            ChestRarity rarity, ItemStack iconBase, String... description) {
        super(id, type, CosmeticCategory.CRATE, displayName, MysteryChestLoot.REQUIREMENT);
        this.main = main;
        this.rarity = rarity;
        this.iconBase = iconBase;
        this.description = description;
    }

    @Override
    public ChestRarity getChestRarity() {
        return rarity;
    }

    @Override
    public void grantFromChest(Player player) {
        ChestStorage unlocks = main.getChestStorage();
        if (unlocks != null)
            unlocks.unlockCosmetic(player, type, id);
    }

    /** Name with the rarity color, e.g. "&9Ender Aura". */
    public String getColoredName() {
        return rarity.color + displayName;
    }

    @Override
    public ItemStack getIcon(Player player) {
        List<String> lore = new ArrayList<>();
        lore.add("");
        for (String line : description)
            lore.add(line);
        lore.add("");
        lore.addAll(MysteryChestLoot.rarityLore(rarity));

        ItemStack icon = ItemHelper.setDetails(iconBase.clone(), getColoredName(), lore.toArray(new String[0]));
        ItemHelper.setHideFlags(icon, true);
        return withRequirementLore(icon);
    }

    @Override
    public boolean isUnlocked(Player player) {
        ChestStorage unlocks = main.getChestStorage();
        return unlocks != null && unlocks.hasCosmetic(player, type, id);
    }

    @Override
    public String getUnlockMessage(Player player) {
        return main.color("&c&l(!) &rYou have not unlocked this cosmetic!");
    }

    @Override
    public void onEquip(Player player) {
    }

    @Override
    public void onUnequip(Player player) {
    }
}
