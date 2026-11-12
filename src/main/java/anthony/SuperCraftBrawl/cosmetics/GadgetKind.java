package anthony.SuperCraftBrawl.cosmetics;

import anthony.util.ChatColorHelper;
import anthony.util.ItemHelper;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * The lobby gadgets won from MysteryChests. They have no ammo (unlike Paintballs and Melons): each can
 * be used again after a short cooldown. The item in the hotbar is recognised by its material and name.
 */
public enum GadgetKind {

    PARTY_POPPER("party_popper", "Party Popper", Material.FIREWORK_CHARGE, "&d&lParty Popper",
            "&7Right click for a burst of confetti!", 40),
    FIREWORK_LAUNCHER("firework_launcher", "Firework Launcher", Material.FIREWORK, "&c&lFirework Launcher",
            "&7Right click to launch a firework!", 80),
    BLINK_STAFF("blink_staff", "Blink Staff", Material.BLAZE_ROD, "&5&lBlink Staff",
            "&7Right click to blink forward!", 60),
    RAINBOW_WAND("rainbow_wand", "Rainbow Wand", Material.STICK,
            "&c&lR&6&la&e&li&a&ln&b&lb&9&lo&5&lw &d&lWand",
            "&7Right click to shoot a rainbow!", 16),
    BUBBLE_WAND("bubble_wand", "Bubble Wand", Material.SLIME_BALL, "&b&lBubble Wand",
            "&7Right click to blow bubbles!", 30),
    DISCO_BALL("disco_ball", "Disco Ball", Material.SEA_LANTERN, "&e&lDisco Ball",
            "&7Right click to start a disco!", 300);

    public final String id;
    /** Plain name, as in the Cosmetics menu. */
    public final String displayName;
    public final Material material;
    /** Colored name of the item in the hotbar. */
    public final String itemName;
    public final String useLine;
    /** Ticks before the owner can use it again. */
    public final int cooldownTicks;

    GadgetKind(String id, String displayName, Material material, String itemName, String useLine, int cooldownTicks) {
        this.id = id;
        this.displayName = displayName;
        this.material = material;
        this.itemName = itemName;
        this.useLine = useLine;
        this.cooldownTicks = cooldownTicks;
    }

    /** The item that goes in the hotbar. */
    public ItemStack item() {
        return ItemHelper.setDetails(new ItemStack(material), itemName, useLine);
    }

    /** Which gadget this item is, or null if it isn't one. */
    public static GadgetKind of(ItemStack item) {
        if (item == null || !item.hasItemMeta())
            return null;

        ItemMeta meta = item.getItemMeta();
        if (!meta.hasDisplayName())
            return null;

        String name = ChatColor.stripColor(meta.getDisplayName());
        for (GadgetKind kind : values()) {
            if (kind.material == item.getType() && name.equals(ChatColor.stripColor(ChatColorHelper.color(kind.itemName))))
                return kind;
        }
        return null;
    }
}
