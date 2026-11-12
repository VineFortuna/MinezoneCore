package anthony.SuperCraftBrawl.cosmetics;

import anthony.SuperCraftBrawl.mysterychest.ChestRarity;
import anthony.util.ChatColorHelper;
import anthony.util.ItemHelper;
import org.bukkit.ChatColor;
import org.bukkit.DyeColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * One equippable cosmetic. Concrete cosmetics are declared as small anonymous subclasses right
 * where they're registered.
 * <p>
 * Every cosmetic has a {@link CosmeticType} (what kind it is: Outfit, Gadget, Pet, ...) and usually a
 * {@link CosmeticCategory} (where it comes from: Crate, Holiday, Rank, Achievement).
 */
public abstract class Cosmetic {

    /** Colour of the first lore line of a menu icon, which names what kind of cosmetic it is. */
    private static final String TYPE_LINE_COLOR = "&8";

    public final String id;
    public final CosmeticType type;
    /** Where it comes from. Null for the cosmetics everybody starts with. */
    public final CosmeticCategory category;
    public final String displayName;

    /** e.g. "PRO Exclusive", "Fishing Reward", "Halloween 2025 Exclusive"; null if always unlocked. */
    private final String requirement;

    /** A cosmetic everybody has from the start: no category and nothing to unlock. */
    protected Cosmetic(String id, CosmeticType type, String displayName) {
        this(id, type, null, displayName, null);
    }

    protected Cosmetic(String id, CosmeticType type, CosmeticCategory category, String displayName, String requirement) {
        this.id = id;
        this.type = type;
        this.category = category;
        this.displayName = displayName;
        this.requirement = requirement;
    }

    /** Built per-player/per-open since some icons show live progress (e.g. basket counts). */
    public abstract ItemStack getIcon(Player player);

    public abstract boolean isUnlocked(Player player);

    /** Colorized message sent when the player clicks this while locked. */
    public abstract String getUnlockMessage(Player player);

    /** Apply the runtime effect (set armor, spawn pet, start rendering, etc). */
    public abstract void onEquip(Player player);

    /** Remove the runtime effect. Also called on quit for cleanup, and when another cosmetic
     *  in the same type is equipped in its place. */
    public abstract void onUnequip(Player player);

    /** Non-null if this cosmetic can be won from MysteryChests. The rarity decides how likely each
     *  chest tier is to roll it (see MysteryChestLoot). Only Crate cosmetics have a rarity. */
    public ChestRarity getChestRarity() {
        return null;
    }

    /** Called when a MysteryChest awards this cosmetic to someone who doesn't own it yet.
     *  Only cosmetics that return a rarity from getChestRarity() need to implement this. */
    public void grantFromChest(Player player) {
    }

    /** Override only for cosmetics that need a recurring visual (trails, the snowman's follow
     *  behavior). Returning 0 (the default) means this cosmetic never ticks. */
    public long getTickPeriod() {
        return 0;
    }

    public void tick(Player player) {
    }

    /**
     * What this cosmetic is called on the first line of its menu icon: its type's name ("Outfit", "Pet", ...).
     * A Gadget with limited uses overrides this to say "Supply" (see {@link SupplyCosmetic}); an ordinary
     * gadget just says "Gadget".
     */
    public String getSubtypeLabel() {
        return type.label;
    }

    /**
     * The icon as shown in the Cosmetics menu: {@link #getIcon} with the type (see {@link #getSubtypeLabel()}) as a
     * dark gray first lore line, or, when the player can't use this cosmetic, the same name and lore on a gray dye.
     * Use this for menus only: getIcon is also what ends up in the hotbar and what some effects read the look from.
     *
     * @param usable whether the player owns it (or is testing every cosmetic)
     */
    public final ItemStack getMenuIcon(Player player, boolean usable) {
        ItemStack icon = getIcon(player).clone();
        ItemMeta meta = icon.getItemMeta();

        List<String> lore = new ArrayList<>();
        if (meta != null && meta.hasLore())
            lore.addAll(meta.getLore());
        // The type line is directly followed by the description, so drop the blank line some icons start with
        if (!lore.isEmpty() && ChatColor.stripColor(lore.get(0)).trim().isEmpty())
            lore.remove(0);
        lore.add(0, ChatColorHelper.color(TYPE_LINE_COLOR + getSubtypeLabel()));

        String name = meta != null && meta.hasDisplayName() ? meta.getDisplayName() : ChatColor.YELLOW + displayName;

        if (!usable) {
            icon = ItemHelper.createDye(DyeColor.GRAY);
            meta = icon.getItemMeta();
        }
        meta.setDisplayName(name);
        meta.setLore(lore);
        icon.setItemMeta(meta);
        return icon;
    }

    /** Appends the standard requirement-badge + how-to-obtain lore lines to an icon. Call this
     *  last in getIcon() after building the rest of the lore. Does nothing if this cosmetic has
     *  no requirement (always unlocked). */
    protected final ItemStack withRequirementLore(ItemStack icon) {
        if (requirement == null) return icon;

        ItemMeta meta = icon.getItemMeta();
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        lore.add("");
        lore.add(ChatColorHelper.color("&c" + requirement));
        meta.setLore(lore);
        icon.setItemMeta(meta);
        return icon;
    }
}
