package anthony.SuperCraftBrawl.mysterychest;

import anthony.SuperCraftBrawl.cosmetics.Cosmetic;
import anthony.SuperCraftBrawl.cosmetics.CosmeticType;
import anthony.SuperCraftBrawl.cosmetics.CosmeticRegistry;
import anthony.SuperCraftBrawl.playerdata.PlayerData;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The loot tables of all four MysteryChest tiers.
 * <p>
 * Every prize can drop from every chest. What changes is how likely each kind of prize is: the
 * better the chest, the more weight goes to rare cosmetics (and the bigger the Paintball/Melon
 * stacks get, see ChestRarity). No weight is ever 0.
 * <p>
 * Cosmetics aren't listed here. Anything registered with a non-null getChestRarity() joins the pool
 * for that rarity automatically, so a new chest cosmetic needs no change in this file.
 */
public final class MysteryChestLoot {

    /** Shown at the bottom of every chest cosmetic ("how do I get this?"). */
    public static final String REQUIREMENT = "Found in MysteryChests";

    private static final ChestRarity[] TIERS = ChestRarity.values();

    /**
     * Weight of each kind of prize, per chest tier. Columns: Paintballs/Melons, then cosmetics of
     * COMMON, UNCOMMON, RARE, LEGENDARY rarity. Every row adds up to 100, so a weight is also its
     * percentage chance.
     */
    private static final int[][] WEIGHTS = {
            /* COMMON chest    */ {50, 30, 14, 5, 1},
            /* UNCOMMON chest  */ {35, 25, 25, 12, 3},
            /* RARE chest      */ {20, 12, 25, 33, 10},
            /* LEGENDARY chest */ {10, 5, 15, 40, 30},
    };

    private final Map<ChestRarity, List<Cosmetic>> pool = new EnumMap<>(ChestRarity.class);
    private final Random random = new Random();

    /** Collects every chest cosmetic in the registry. Build it after the cosmetics are registered. */
    public MysteryChestLoot(CosmeticRegistry registry) {
        for (ChestRarity rarity : TIERS)
            pool.put(rarity, new ArrayList<Cosmetic>());

        for (CosmeticType type : CosmeticType.values()) {
            for (Cosmetic cosmetic : registry.getAll(type)) {
                ChestRarity rarity = cosmetic.getChestRarity();
                if (rarity != null)
                    pool.get(rarity).add(cosmetic);
            }
        }
    }

    /**
     * Rolls a prize from a chest of the given tier and gives it to the player straight away
     * (the player data is changed here, the caller saves it). Main thread only.
     */
    public ChestReward open(Player player, PlayerData data, ChestRarity chest) {
        int[] weights = WEIGHTS[chest.ordinal()];
        int roll = random.nextInt(total(weights));

        int prizeClass = 0;
        while (roll >= weights[prizeClass]) {
            roll -= weights[prizeClass];
            prizeClass++;
        }

        if (prizeClass > 0) {
            ChestRarity rarity = TIERS[prizeClass - 1];
            List<Cosmetic> candidates = pool.get(rarity);
            if (!candidates.isEmpty()) {
                Cosmetic cosmetic = candidates.get(random.nextInt(candidates.size()));

                if (cosmetic.isUnlocked(player)) {
                    data.tokens += rarity.duplicateTokens;
                    return ChestReward.duplicate(cosmetic, rarity, rarity.duplicateTokens);
                }

                cosmetic.grantFromChest(player);
                return ChestReward.cosmetic(cosmetic, rarity);
            }
            // No cosmetic of that rarity exists (not expected): fall through to a gadget refill
        }

        if (random.nextBoolean()) {
            data.paintball += chest.paintballs;
            return ChestReward.paintballs(chest, chest.paintballs);
        }
        data.melon += chest.melons;
        return ChestReward.melons(chest, chest.melons);
    }

    // ---------------------------------------------------------------- shared lore / odds

    /** The lore line every chest cosmetic shows: its rarity. */
    public static List<String> rarityLore(ChestRarity rarity) {
        return Collections.singletonList("&7Rarity: " + rarity.boldLabel());
    }

    /** The drop chance lines shown on a chest in the MysteryChests menu, one short line per kind of prize. */
    public static List<String> oddsLore(ChestRarity chest) {
        int[] weights = WEIGHTS[chest.ordinal()];
        int total = total(weights);

        List<String> lore = new ArrayList<>();
        lore.add("&7Refills&7: &f" + percent(weights[0], total));
        for (ChestRarity rarity : TIERS)
            lore.add(rarity.titleCase() + "&7: &f" + percent(weights[rarity.ordinal() + 1], total));
        return lore;
    }

    private static int total(int[] weights) {
        int total = 0;
        for (int weight : weights)
            total += weight;
        return total;
    }

    private static String percent(int weight, int total) {
        double value = weight * 100.0 / total;
        return value == Math.floor(value) ? (int) value + "%" : String.format("%.1f%%", value);
    }
}
