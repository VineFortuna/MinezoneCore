package anthony.SuperCraftBrawl.cosmetics;

/**
 * Where a cosmetic comes from (its source). Not to be confused with {@link CosmeticType}, which is what
 * KIND of cosmetic it is (Outfit, Gadget, Pet, ...).
 * <p>
 * Only Crate cosmetics have a rarity (see {@link Cosmetic#getChestRarity()}). Cosmetics everybody starts
 * with have no category at all.
 */
public enum CosmeticCategory {
    /** Won from MysteryChests. */
    CRATE("Crate"),
    /** Limited-time cosmetics of a holiday event or season (Halloween, Christmas, the Battle Pass). */
    HOLIDAY("Holiday"),
    /** Exclusive to a donor rank (VIP, PRO, ...). */
    RANK("Rank"),
    /** Earned by doing something (fishing rewards, tournament wins, ...). */
    ACHIEVEMENT("Achievement");

    public final String label;

    CosmeticCategory(String label) {
        this.label = label;
    }
}
