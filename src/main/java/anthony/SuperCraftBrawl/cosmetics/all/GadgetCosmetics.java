package anthony.SuperCraftBrawl.cosmetics.all;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.cosmetics.ChestCosmetic;
import anthony.SuperCraftBrawl.cosmetics.Cosmetic;
import anthony.SuperCraftBrawl.cosmetics.CosmeticCategory;
import anthony.SuperCraftBrawl.cosmetics.CosmeticType;
import anthony.SuperCraftBrawl.cosmetics.CosmeticRegistry;
import anthony.SuperCraftBrawl.cosmetics.GadgetKind;
import anthony.SuperCraftBrawl.cosmetics.SupplyCosmetic;
import anthony.SuperCraftBrawl.mysterychest.ChestRarity;
import anthony.SuperCraftBrawl.mysterychest.MysteryChestLoot;
import anthony.SuperCraftBrawl.ranks.Rank;
import anthony.util.ItemHelper;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class GadgetCosmetics {

    private static final int GADGET_SLOT = 5;

    private GadgetCosmetics() {
    }

    public static void registerAll(Core main, CosmeticRegistry registry) {
        registry.register(magicBroom(main));
        registry.register(paintballGun(main));
        registry.register(melon(main));
        registry.register(fishingRod(main));

        // Won from MysteryChests. They have no ammo, just a short cooldown (see ChestGadgets).
        registry.register(chestGadget(main, GadgetKind.PARTY_POPPER, ChestRarity.COMMON,
                "&7Pop it for a burst of", "&7colorful confetti!"));
        registry.register(chestGadget(main, GadgetKind.BUBBLE_WAND, ChestRarity.COMMON,
                "&7Blow bubbles that drift", "&7away and pop."));
        registry.register(chestGadget(main, GadgetKind.RAINBOW_WAND, ChestRarity.UNCOMMON,
                "&7Shoot a streak of rainbow", "&7light wherever you look."));
        registry.register(chestGadget(main, GadgetKind.FIREWORK_LAUNCHER, ChestRarity.UNCOMMON,
                "&7Launch a firework that bursts", "&7high in the sky."));
        registry.register(chestGadget(main, GadgetKind.BLINK_STAFF, ChestRarity.RARE,
                "&7Blink forward a few blocks", "&7in a puff of ender smoke."));
        registry.register(chestGadget(main, GadgetKind.DISCO_BALL, ChestRarity.LEGENDARY,
                "&7Hang a disco ball in the air", "&7and start the party!"));
    }

    /** A gadget won from MysteryChests: equipping it puts its item in the gadget slot. */
    private static Cosmetic chestGadget(Core main, final GadgetKind kind, ChestRarity rarity, String... description) {
        return new ChestCosmetic(main, CosmeticType.GADGET, kind.id, kind.displayName, rarity,
                new ItemStack(kind.material), description) {
            @Override
            public void onEquip(Player player) {
                player.getInventory().setItem(GADGET_SLOT, kind.item());
            }

            @Override
            public void onUnequip(Player player) {
                player.getInventory().setItem(GADGET_SLOT, null);
            }
        };
    }

    private static Cosmetic magicBroom(Core main) {
        return new Cosmetic("magic_broom", CosmeticType.GADGET, CosmeticCategory.RANK, "Magic Broom",
                Rank.PRO.getTag() + "&c Exclusive") {
            public ItemStack getIcon(Player player) {
                List<String> lore = new ArrayList<>();
                lore.add(main.color("&7Fly around like a Witch!"));
                return withRequirementLore(ItemHelper.create(Material.WHEAT, main.color("&6Magic Broom"), lore));
            }

            public boolean isUnlocked(Player player) {
                return player.hasPermission("scb.wheat");
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou need the rank " + Rank.PRO.getTag() + "&f to use this!");
            }

            public void onEquip(Player player) {
                player.getInventory().setItem(GADGET_SLOT, getIcon(player));
            }

            public void onUnequip(Player player) {
                player.getInventory().setItem(GADGET_SLOT, null);
            }
        };
    }

    /** A Supply: every shot uses one of the player's paintballs. */
    private static Cosmetic paintballGun(Core main) {
        return new SupplyCosmetic(main, "paintball_gun", CosmeticCategory.CRATE, "Paintball Gun",
                MysteryChestLoot.REQUIREMENT) {
            public ItemStack getIcon(Player player) {
                int paintballs = getCharges(player);
                List<String> lore = new ArrayList<>();
                lore.add(main.color("&7Shoot paintballs as you want"));
                lore.add("");
                lore.add(main.color(isUnlimited(player) ? "&fTesting: &aunlimited paintballs"
                        : "&fYou have &a" + paintballs + "&f paintballs"));
                return withRequirementLore(ItemHelper.create(Material.GOLD_BARDING, main.color("&9Paintball Gun"), lore));
            }

            public int getCharges(Player player) {
                return main.getDataManager().getPlayerData(player).paintball;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou do not have any paintballs! Go collect from MysteryChests");
            }

            public void onEquip(Player player) {
                ItemStack item = ItemHelper.setDetails(new ItemStack(Material.GOLD_BARDING),
                        main.color("&9Paintball Gun"),
                        main.color("&7Right click to shoot a paintball!"));
                player.getInventory().setItem(GADGET_SLOT, item);
            }

            public void onUnequip(Player player) {
                player.getInventory().setItem(GADGET_SLOT, null);
            }
        };
    }

    /** A Supply: every melon eaten uses one of the player's melons. */
    private static Cosmetic melon(Core main) {
        return new SupplyCosmetic(main, "melon", CosmeticCategory.CRATE, "Melons",
                MysteryChestLoot.REQUIREMENT) {
            public ItemStack getIcon(Player player) {
                int melons = getCharges(player);
                List<String> lore = new ArrayList<>();
                lore.add(main.color("&7A delicious melon that gives you..."));
                lore.add(main.color("&7Superpowers!"));
                lore.add("");
                lore.add(main.color(isUnlimited(player) ? "&fTesting: &aunlimited melons"
                        : "&fYou have &a" + melons + "&f melons"));
                return withRequirementLore(ItemHelper.create(Material.MELON, main.color("&aMelons"), lore));
            }

            public int getCharges(Player player) {
                return main.getDataManager().getPlayerData(player).melon;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou do not have any melons! Go collect from MysteryChests");
            }

            public void onEquip(Player player) {
                player.getInventory().setItem(GADGET_SLOT, getIcon(player));
            }

            public void onUnequip(Player player) {
                player.getInventory().setItem(GADGET_SLOT, null);
            }
        };
    }

    private static Cosmetic fishingRod(Core main) {
        return new Cosmetic("fishing_rod", CosmeticType.GADGET, "Fishing Rod") {
            public ItemStack getIcon(Player player) {
                return main.getFishingRod(player);
            }

            public boolean isUnlocked(Player player) {
                return true;
            }

            public String getUnlockMessage(Player player) {
                return "";
            }

            public void onEquip(Player player) {
                player.getInventory().setItem(GADGET_SLOT, getIcon(player));
            }

            public void onUnequip(Player player) {
                player.getInventory().setItem(GADGET_SLOT, null);
            }
        };
    }
}