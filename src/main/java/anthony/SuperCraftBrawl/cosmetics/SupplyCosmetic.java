package anthony.SuperCraftBrawl.cosmetics;

import anthony.SuperCraftBrawl.Core;
import org.bukkit.entity.Player;

/**
 * A Supply: a Gadget with limited uses (the Paintball Gun and Melons).
 * <p>
 * It works like any gadget: equipping it puts its trigger item in the gadget slot of the hotbar, and it
 * is listed in the Gadgets tab among the ordinary gadgets. What makes it a Supply is that every use costs
 * one charge from the player's own stock (refilled from MysteryChests), and with no charges left it
 * can't be used. The menu tells it apart only by its first lore line, which says "Supply" instead of "Gadget";
 * filtering and sorting treat supplies and gadgets alike.
 * <p>
 * While a player is testing every cosmetic (/enableallcosmetics) supplies have no limit: they work with no charges
 * and never use any up, see {@link CosmeticManager#hasUnlimitedSupplies(Player)}.
 */
public abstract class SupplyCosmetic extends Cosmetic {

    protected final Core main;

    protected SupplyCosmetic(Core main, String id, CosmeticCategory category, String displayName, String requirement) {
        super(id, CosmeticType.GADGET, category, displayName, requirement);
        this.main = main;
    }

    /** How many uses this player has left. */
    public abstract int getCharges(Player player);

    /** Whether this player's uses of it are free right now (testing mode): nothing is needed and nothing is used up. */
    protected final boolean isUnlimited(Player player) {
        CosmeticManager manager = main.getCosmeticManager();
        return manager != null && manager.hasUnlimitedSupplies(player);
    }

    /** Owning a supply means having charges left for it. */
    @Override
    public boolean isUnlocked(Player player) {
        return getCharges(player) > 0;
    }

    @Override
    public final String getSubtypeLabel() {
        return "Supply";
    }
}
