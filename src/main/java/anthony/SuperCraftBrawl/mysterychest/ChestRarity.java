package anthony.SuperCraftBrawl.mysterychest;

import org.bukkit.Color;
import org.bukkit.Material;

/**
 * The four MysteryChest tiers. The same four names are also used as the rarity of each cosmetic
 * and prize, so a cosmetic's rarity is also "the chest it fits best in".
 */
public enum ChestRarity {

    //            label        color  cost  dupe  balls melons  chest icon                firework
    COMMON("COMMON", "&f", 50, 20, 15, 10, Material.CHEST, Color.WHITE),
    UNCOMMON("UNCOMMON", "&a", 100, 40, 25, 14, Material.TRAPPED_CHEST, Color.LIME),
    RARE("RARE", "&9", 200, 100, 40, 20, Material.ENDER_CHEST, Color.BLUE),
    LEGENDARY("LEGENDARY", "&6", 500, 250, 60, 35, Material.ENDER_CHEST, Color.ORANGE);

    public final String label;
    /** Minecraft color code, e.g. "&9". */
    public final String color;
    /** Token price of a chest of this tier. */
    public final int cost;
    /** Tokens refunded when a prize of this rarity turns out to be one the player already owns. */
    public final int duplicateTokens;
    /** How many Paintballs / Melons a chest of this tier gives when it rolls those. */
    public final int paintballs;
    public final int melons;
    public final Material chestIcon;
    public final Color fireworkColor;

    ChestRarity(String label, String color, int cost, int duplicateTokens, int paintballs, int melons,
                Material chestIcon, Color fireworkColor) {
        this.label = label;
        this.color = color;
        this.cost = cost;
        this.duplicateTokens = duplicateTokens;
        this.paintballs = paintballs;
        this.melons = melons;
        this.chestIcon = chestIcon;
        this.fireworkColor = fireworkColor;
    }

    /** Only the two top tiers announce themselves to the whole server. */
    public boolean broadcastsOpening() {
        return this == RARE || this == LEGENDARY;
    }

    /** "&9&lRARE" */
    public String boldLabel() {
        return color + "&l" + label;
    }

    /** "Rare" - no color, for places that can't show it (like inventory titles). */
    public String niceName() {
        return label.charAt(0) + label.substring(1).toLowerCase();
    }

    /** "&9Rare" - for sentences like "Rare cosmetics". */
    public String titleCase() {
        return color + niceName();
    }
}
