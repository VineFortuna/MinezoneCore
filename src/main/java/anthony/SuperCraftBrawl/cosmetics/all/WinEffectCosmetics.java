package anthony.SuperCraftBrawl.cosmetics.all;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.cosmetics.ChestCosmetic;
import anthony.SuperCraftBrawl.cosmetics.Cosmetic;
import anthony.SuperCraftBrawl.cosmetics.CosmeticCategory;
import anthony.SuperCraftBrawl.cosmetics.CosmeticType;
import anthony.SuperCraftBrawl.cosmetics.CosmeticRegistry;
import anthony.SuperCraftBrawl.cosmetics.PassCosmetic;
import anthony.SuperCraftBrawl.mysterychest.ChestRarity;
import anthony.SuperCraftBrawl.ranks.Rank;
import anthony.util.ItemHelper;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class WinEffectCosmetics {

    private static final String SETHBLING_TEXTURE = "e3RleHR1cmVzOntTS0lOOnt1cmw6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvM2I4NmI4MjE1YjM2MTBlYWE2NDhjMjNjNGEyMGFkNjc1OWYyNTFlZjg1NDc2ODI5ZGQ2ZDE4NDI4MjNiMTEzIn19fQ==";
    private static final String SANTA_TEXTURE = "e3RleHR1cmVzOntTS0lOOnt1cmw6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTExYjFiM2U3NzI4ZWQzZTI2NzMzZGZhYjljNTBhNmM3YzY4OTEzODk3MTU3ZDY4MmY4Njg3NTZkYzY2YWUifX19";

    private WinEffectCosmetics() {
    }

    public static void registerAll(Core main, CosmeticRegistry registry) {
        registry.register(defaultEffect(main));
        registry.register(magicBroom(main));
        registry.register(santa(main));
        registry.register(enderDragon(main));
        registry.register(fishRain(main));
        registry.register(flood(main));
        registry.register(treasureHoard(main));
        registry.register(ritual(main));
        registry.register(presentRain(main));
        registry.register(winterWonderland(main));

        // Won from MysteryChests. The effects themselves are in cosmetics/fx/WinShows.
        registry.register(chestWin(main, "confetti_cannons", "Confetti Cannons", ChestRarity.UNCOMMON,
                new ItemStack(Material.FIREWORK_CHARGE),
                "&7Four cannons fire arcs of colorful", "&7confetti all around you!"));
        registry.register(chestWin(main, "crowned_champion", "Crowned Champion", ChestRarity.RARE,
                new ItemStack(Material.GOLD_HELMET),
                "&7A golden crown floats above your", "&7head, trailing gold sparkles."));
        registry.register(chestWin(main, "aurora", "Aurora", ChestRarity.RARE,
                new ItemStack(Material.STAINED_GLASS, 1, (short) 5),
                "&7Ribbons of green, cyan and purple", "&7light ripple across the sky."));
        registry.register(chestWin(main, "meteor_shower", "Meteor Shower", ChestRarity.LEGENDARY,
                new ItemStack(Material.FIREBALL),
                "&7Flaming meteors streak down and", "&7crash all around you!"));
        registry.register(chestWin(main, "lightning_storm", "Lightning Storm", ChestRarity.LEGENDARY,
                new ItemStack(Material.BLAZE_ROD),
                "&7A thunderstorm rolls in, with", "&7lightning striking all around you."));
        registry.register(chestWin(main, "black_hole", "Black Hole", ChestRarity.LEGENDARY,
                new ItemStack(Material.ENDER_PORTAL_FRAME),
                "&7Purple light spirals in like water", "&7down a drain, then bursts out."));
    }

    private static Cosmetic chestWin(Core main, String id, String name, ChestRarity rarity, ItemStack icon,
                                     String... description) {
        return new ChestCosmetic(main, CosmeticType.WIN_EFFECT, id, name, rarity, icon, description) {
        };
    }

    // The effects themselves run in Game/WinEffects, picked by these ids.

    private static Cosmetic presentRain(Core main) {
        return new PassCosmetic(main, CosmeticType.WIN_EFFECT, "present_rain", "Present Rain", "&ePresent Rain",
                Material.WOOL, 14, "&7Cover the map with presents", "&7falling from the sky!");
    }

    private static Cosmetic winterWonderland(Core main) {
        return new PassCosmetic(main, CosmeticType.WIN_EFFECT, "winter_wonderland", "Winter Wonderland",
                "&eWinter Wonderland", Material.SNOW_BLOCK, 0,
                "&7Snow falls and covers the map as a", "&7glittering Christmas tree rises", "&7to the sound of jingle bells!");
    }

    private static Cosmetic defaultEffect(Core main) {
        return new Cosmetic("default", CosmeticType.WIN_EFFECT, "Default Effect") {
            public ItemStack getIcon(Player player) {
                return ItemHelper.setDetails(ItemHelper.createSkullTexture(SETHBLING_TEXTURE), main.color("&eDefault Effect"),
                        "", main.color("&7Fireworks shoot up when"), main.color("&7winning a game!"));
            }

            public boolean isUnlocked(Player player) {
                return true;
            }

            public String getUnlockMessage(Player player) {
                return "";
            }

            public void onEquip(Player player) {
            }

            public void onUnequip(Player player) {
            }
        };
    }

    private static Cosmetic magicBroom(Core main) {
        return new Cosmetic("magic_broom", CosmeticType.WIN_EFFECT, CosmeticCategory.RANK, "Magic Broom",
                Rank.PRO.getTag() + "&c Exclusive") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.setDetails(new ItemStack(Material.WHEAT), main.color("&eMagic Broom"),
                        "", main.color("&7Fly around the map with"), main.color("&7this when you win!")));
            }

            public boolean isUnlocked(Player player) {
                return player.hasPermission("scb.winEffects");
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou need the rank " + Rank.PRO.getTag() + "&r to use this!");
            }

            public void onEquip(Player player) {
            }

            public void onUnequip(Player player) {
            }
        };
    }

    private static Cosmetic santa(Core main) {
        return new Cosmetic("santa", CosmeticType.WIN_EFFECT, CosmeticCategory.RANK, "Santa Claus",
                Rank.PRO.getTag() + "&c Exclusive") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.setDetails(ItemHelper.createSkullTexture(SANTA_TEXTURE), main.color("&eSanta Claus"),
                        "", main.color("&7Become old Saint Nick himself"), main.color("&7and ride along!")));
            }

            public boolean isUnlocked(Player player) {
                return player.hasPermission("scb.winEffects");
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou need the rank " + Rank.PRO.getTag() + "&r to use this!");
            }

            public void onEquip(Player player) {
            }

            public void onUnequip(Player player) {
            }
        };
    }

    private static Cosmetic enderDragon(Core main) {
        return new Cosmetic("ender_dragon", CosmeticType.WIN_EFFECT, CosmeticCategory.RANK, "EnderDragon",
                Rank.PRO.getTag() + "&c Exclusive") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.setDetails(new ItemStack(Material.DRAGON_EGG), main.color("&eEnderDragon"), "",
                        main.color("&7Fly around the map with an"), main.color("&7EnderDragon when you win!")));
            }

            public boolean isUnlocked(Player player) {
                return player.hasPermission("scb.winEffects");
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou need the rank " + Rank.PRO.getTag() + "&r to use this!");
            }

            public void onEquip(Player player) {
            }

            public void onUnequip(Player player) {
            }
        };
    }

    private static Cosmetic fishRain(Core main) {
        return new Cosmetic("fish_rain", CosmeticType.WIN_EFFECT, CosmeticCategory.ACHIEVEMENT, "Fish Rain",
                "Fishing Reward") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.setDetails(new ItemStack(Material.RAW_FISH), main.color("&eFish Rain"), "",
                        main.color("&7Cover the map with fish"), main.color("&7falling from the sky")));
            }

            public boolean isUnlocked(Player player) {
                return main.getDataManager().getPlayerData(player).rewardLevel >= 4;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou have not unlocked this yet! Better get fishin'");
            }

            public void onEquip(Player player) {
            }

            public void onUnequip(Player player) {
            }
        };
    }

    private static Cosmetic flood(Core main) {
        return new Cosmetic("flood", CosmeticType.WIN_EFFECT, CosmeticCategory.ACHIEVEMENT, "Flood",
                "Fishing Reward") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.setDetails(new ItemStack(Material.BOAT), main.color("&eFlood"), "",
                        main.color("&7Flood the map and"), main.color("&7ride a boat to safety")));
            }

            public boolean isUnlocked(Player player) {
                return main.getFishing().hasAllFish(player);
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou have not unlocked this yet! Better get fishin'");
            }

            public void onEquip(Player player) {
            }

            public void onUnequip(Player player) {
            }
        };
    }

    private static Cosmetic treasureHoard(Core main) {
        return new Cosmetic("treasure_hoard", CosmeticType.WIN_EFFECT, CosmeticCategory.ACHIEVEMENT, "Treasure Hoard",
                "Fishing Reward") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.setDetails(new ItemStack(Material.GOLD_BLOCK), main.color("&eTreasure Hoard"), "",
                        main.color("&7Plunder shiny riches"), main.color("&7like a true pirate")));
            }

            public boolean isUnlocked(Player player) {
                return main.getDataManager().getPlayerData(player).treasureOpened == 1;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou have not unlocked this yet! Better get fishin'");
            }

            public void onEquip(Player player) {
            }

            public void onUnequip(Player player) {
            }
        };
    }

    private static Cosmetic ritual(Core main) {
        return new Cosmetic("ritual", CosmeticType.WIN_EFFECT, CosmeticCategory.HOLIDAY, "Ritual",
                "Halloween 2025 Exclusive") {
            public ItemStack getIcon(Player player) {
                int found = main.getHalloweenManager() != null
                        ? main.getHalloweenManager().getFoundCount(player.getUniqueId()) : 0;
                return withRequirementLore(ItemHelper.setDetails(new ItemStack(Material.NETHERRACK), main.color("&eRitual"), "",
                        main.color("&7Herobrine totem and bats"), main.color("&7take over the map..."), "",
                        main.color("&7Progress: &e" + Math.min(found, 3) + "&7/3 baskets")));
            }

            public boolean isUnlocked(Player player) {
                return main.getListener().getHalloweenEventProgress(player) >= 3;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou need &e3&r baskets to use this!");
            }

            public void onEquip(Player player) {
            }

            public void onUnequip(Player player) {
            }
        };
    }
}
