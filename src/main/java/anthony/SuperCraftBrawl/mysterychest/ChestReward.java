package anthony.SuperCraftBrawl.mysterychest;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.cosmetics.Cosmetic;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * What one MysteryChest gave. By the time one of these exists the prize has already been added to
 * the player's data, so it's only used to tell them (and the animation) what they won.
 */
public final class ChestReward {

    public enum Type {PAINTBALLS, MELONS, COSMETIC, DUPLICATE}

    public final Type type;
    /** Rarity of the prize itself. For Paintballs/Melons that's just the chest's own tier. */
    public final ChestRarity rarity;
    /** Paintballs/Melons won, or tokens refunded for a duplicate. */
    public final int amount;
    /** Only for COSMETIC and DUPLICATE. */
    public final Cosmetic cosmetic;

    private ChestReward(Type type, ChestRarity rarity, int amount, Cosmetic cosmetic) {
        this.type = type;
        this.rarity = rarity;
        this.amount = amount;
        this.cosmetic = cosmetic;
    }

    public static ChestReward paintballs(ChestRarity chest, int amount) {
        return new ChestReward(Type.PAINTBALLS, chest, amount, null);
    }

    public static ChestReward melons(ChestRarity chest, int amount) {
        return new ChestReward(Type.MELONS, chest, amount, null);
    }

    public static ChestReward cosmetic(Cosmetic cosmetic, ChestRarity rarity) {
        return new ChestReward(Type.COSMETIC, rarity, 0, cosmetic);
    }

    public static ChestReward duplicate(Cosmetic cosmetic, ChestRarity rarity, int tokens) {
        return new ChestReward(Type.DUPLICATE, rarity, tokens, cosmetic);
    }

    /** Colored name of the prize, e.g. "&e23 Paintballs" or "&9Ender Aura". */
    public String displayName() {
        switch (type) {
            case PAINTBALLS:
                return "&e" + amount + " Paintballs";
            case MELONS:
                return "&e" + amount + " Melons";
            default:
                return rarity.color + cosmetic.displayName;
        }
    }

    /** The item that bursts out of the chest on the reveal. */
    public ItemStack lootIcon(Player player) {
        switch (type) {
            case PAINTBALLS:
                return new ItemStack(Material.SNOW_BALL, Math.min(amount, 64));
            case MELONS:
                return new ItemStack(Material.MELON, Math.min(amount, 64));
            default:
                // Just the look of the cosmetic's icon, without its name and lore
                ItemStack icon = cosmetic.getIcon(player);
                return new ItemStack(icon.getType(), 1, icon.getDurability());
        }
    }

    /** Chat message + title telling the player what they got. */
    public void announce(Core main, Player player) {
        switch (type) {
            case DUPLICATE:
                player.sendMessage(main.color("&9&l(!) &rYou received &e" + amount + " Tokens &rfor a duplicate "
                        + rarity.titleCase() + " &ritem"));
                player.sendTitle(main.color("&c&lDUPLICATE"), main.color(displayName()));
                break;
            case COSMETIC:
                player.sendMessage(main.color("&9&l(!) &rYou unlocked " + rarity.boldLabel() + " "
                        + displayName() + "&r!"));
                player.sendTitle(main.color("&e&lUNLOCKED"), main.color(displayName()));
                break;
            default:
                player.sendMessage(main.color("&9&l(!) &rYou unlocked " + displayName() + "&r!"));
                player.sendTitle(main.color("&e&lUNLOCKED"), main.color(displayName()));
                break;
        }
    }
}
