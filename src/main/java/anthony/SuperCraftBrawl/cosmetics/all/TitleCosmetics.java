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
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class TitleCosmetics {

    private static final String FREDDY_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZWRiMjdjY2I0ZjEyNjQwZjFiNThlYTYyZDkwY2RhY2U0NGMwZjJkYTlmMzkwOGUyNWViMTZiZGI1YmJiNWE2NSJ9fX0";
    private static final String HOHOHO_TEXTURE = "e3RleHR1cmVzOntTS0lOOnt1cmw6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTExYjFiM2U3NzI4ZWQzZTI2NzMzZGZhYjljNTBhNmM3YzY4OTEzODk3MTU3ZDY4MmY4Njg3NTZkYzY2YWUifX19";
    private static final String GRINCH_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNWVkYmRjNDFiZjQ4OWNjMWU5NjhmNDA0YWFjNWYyNDEwZTllZjk1MzViYjBhYWU3ZGEyZDljYTQxYWI1ZmY4MyJ9fX0=";

    private TitleCosmetics() {
    }

    public static void registerAll(Core main, CosmeticRegistry registry) {
        main.getTitlePacket().registerTitle("Trick-or-Treater", main.color("&6&lTrick-or-Treater"), 0.2);
        main.getTitlePacket().registerTitle("Freddy Fazbear", main.color("&6&lFreddy Fazbear"), 0.2);
        main.getTitlePacket().registerTitle("Fiesta De La Noche", main.color("&b&lFIESTA DE LA NOCHE"), 0.2);
        main.getTitlePacket().registerTitle("Merry", main.color("&c&lMerry"), 0.2);
        main.getTitlePacket().registerTitle("Ho Ho Ho", main.color("&c&lHO &2&lHO &c&lHO"), 0.2);
        main.getTitlePacket().registerTitle("Mr. Grinch", main.color("&2&lMR. GRINCH"), 0.2);
        main.getTitlePacket().registerTitle("SCB Summer Champ 2021", main.color("&b&lSCB SUMMER CHAMP (2021)"), 0.2);
        main.getTitlePacket().registerTitle("SCB Summer Champ 2022", main.color("&b&lSCB SUMMER CHAMP (2022)"), 0.2);
        main.getTitlePacket().registerTitle("SCB Cash Cup Champ 2023", main.color("&a&lSCB CASH CUP CHAMP (2023)"), 0.2);
        main.getTitlePacket().registerTitle("SCB Halloween Champ 2024", main.color("&6&lSCB HALLOWEEN CHAMP (2024)"), 0.2);
        main.getTitlePacket().registerTitle("SCB Winter Champ 2025", main.color("&b&lSCB WINTER CHAMP (2025)"), 0.2);

        registry.register(passTitle(main, "Jolly", "&a&lJolly", Material.COOKIE, 0,
                "&7Spread some holiday cheer", "&7above your head!"));
        registry.register(passTitle(main, "Winter Warrior", "&b&lWinter Warrior", Material.IRON_SWORD, 0,
                "&7For those who brave", "&7the coldest winter."));
        registry.register(passTitle(main, "Christmas Legend", "&6&lChristmas &c&lLegend", Material.SAPLING, 1,
                "&7Awarded to those who", "&7conquered the whole Christmas Pass."));

        registry.register(trickOrTreater(main));
        registry.register(freddyFazbear(main));
        registry.register(fiestaDeLaNoche(main));
        registry.register(merry(main));
        registry.register(hoHoHo(main));
        registry.register(mrGrinch(main));
        registry.register(nameLockedTitle(main, "SCB Summer Champ 2021", Material.SAND,
                "&b&lSCB SUMMER CHAMP (2021)", "2021 Summer Champion", "CowNecromancer"));
        registry.register(nameLockedTitle(main, "SCB Summer Champ 2022", Material.SAND,
                "&b&lSCB SUMMER CHAMP (2022)", "2022 Summer Champion", "Adwyr"));
        registry.register(nameLockedTitle(main, "SCB Cash Cup Champ 2023", Material.EMERALD,
                "&a&lSCB CASH CUP CHAMP (2023)", "2023 Cash Cup Champion", "N1zman"));
        registry.register(nameLockedTitle(main, "SCB Halloween Champ 2024", Material.JACK_O_LANTERN,
                "&6&lSCB HALLOWEEN CHAMP (2024)", "2024 Halloween Champion", "Jessey2105"));
        registry.register(nameLockedTitle(main, "SCB Winter Champ 2025", Material.SNOW_BLOCK,
                "&b&lSCB WINTER CHAMP (2025)", "2025 Winter Champion", "CowNecromancer"));

        // Won from MysteryChests
        registry.register(chestTitle(main, "certified_noob", "&7&lCertified Noob", ChestRarity.COMMON, Material.WOOD_SWORD,
                "&7We all start somewhere!"));
        registry.register(chestTitle(main, "sweaty", "&6&lSweaty", ChestRarity.COMMON, Material.WATER_BUCKET,
                "&7For those who try", "&7just a little too hard."));
        registry.register(chestTitle(main, "brawler", "&c&lBrawler", ChestRarity.UNCOMMON, Material.IRON_SWORD,
                "&7Always up for a fight."));
        registry.register(chestTitle(main, "lucky", "&a&lLucky", ChestRarity.UNCOMMON, Material.EMERALD,
                "&7Fortune is on your side."));
        registry.register(chestTitle(main, "clutch_king", "&e&lClutch King", ChestRarity.RARE, Material.GOLD_INGOT,
                "&7Wins it when it matters most."));
        registry.register(chestTitle(main, "last_one_standing", "&b&lLast One Standing", ChestRarity.RARE, Material.DIAMOND_SWORD,
                "&7Outlasts everyone else."));
        registry.register(chestTitle(main, "rainbow", "&c&lR&6&la&e&li&a&ln&b&lb&9&lo&5&lw", ChestRarity.RARE,
                Material.STAINED_CLAY, "&7Every color at once."));
        registry.register(chestTitle(main, "untouchable", "&6&lUntouchable", ChestRarity.LEGENDARY, Material.DIAMOND_CHESTPLATE,
                "&7Nobody lays a finger on you."));
    }

    /**
     * A title won from MysteryChests. The id doubles as the title key, and the text shown above the
     * player's head is registered here too, so a title is defined in exactly one place.
     */
    private static Cosmetic chestTitle(final Core main, final String id, String text, ChestRarity rarity, Material icon,
                                       String... description) {
        main.getTitlePacket().registerTitle(id, main.color(text), 0.2);
        return new ChestCosmetic(main, CosmeticType.TITLE, id, ChatColor.stripColor(main.color(text)), rarity,
                new ItemStack(icon), description) {
            @Override
            public void onEquip(Player player) {
                main.getTitlePacket().setTitle(player, id);
            }

            @Override
            public void onUnequip(Player player) {
                main.getTitlePacket().clearTitle(player);
            }
        };
    }

    /**
     * A title earned from the Battle Pass. The id doubles as the title key, and the text shown above
     * the player's head is registered here too, so a pass title is defined in exactly one place.
     */
    private static Cosmetic passTitle(Core main, String id, String text, Material icon, int iconData,
                                      String... description) {
        main.getTitlePacket().registerTitle(id, main.color(text), 0.2);
        return new PassCosmetic(main, CosmeticType.TITLE, id, id, text, icon, iconData, description) {
            @Override
            public void onEquip(Player player) {
                main.getTitlePacket().setTitle(player, id);
            }

            @Override
            public void onUnequip(Player player) {
                main.getTitlePacket().clearTitle(player);
            }
        };
    }

    private static Cosmetic trickOrTreater(Core main) {
        return new Cosmetic("Trick-or-Treater", CosmeticType.TITLE, CosmeticCategory.HOLIDAY, "Trick-or-Treater",
                "Halloween 2025 Exclusive") {
            public ItemStack getIcon(Player player) {
                int found = main.getHalloweenManager() != null ? main.getHalloweenManager().getFoundCount(player.getUniqueId()) : 0;
                return withRequirementLore(ItemHelper.setDetails(new ItemStack(Material.PUMPKIN), main.color("&6&lTrick-or-Treater"),
                        main.color("&7Progress: &e" + Math.min(found, 2) + "&7/2 baskets")));
            }

            public boolean isUnlocked(Player player) {
                int found = main.getHalloweenManager() != null ? main.getHalloweenManager().getFoundCount(player.getUniqueId()) : 0;
                return found >= 2;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou need to find &e2 baskets &rto use &6&lTrick-or-Treater &rtitle.");
            }

            public void onEquip(Player player) {
                main.getTitlePacket().setTitle(player, id);
            }

            public void onUnequip(Player player) {
                main.getTitlePacket().clearTitle(player);
            }
        };
    }

    private static Cosmetic freddyFazbear(Core main) {
        return new Cosmetic("Freddy Fazbear", CosmeticType.TITLE, CosmeticCategory.HOLIDAY, "Freddy Fazbear",
                "Halloween 2025 Exclusive") {
            public ItemStack getIcon(Player player) {
                int found = main.getHalloweenManager() != null ? main.getHalloweenManager().getFoundCount(player.getUniqueId()) : 0;
                return withRequirementLore(ItemHelper.createSkullTexture(FREDDY_TEXTURE, "&6&lFreddy Fazbear",
                        main.color("&7Progress: &e" + Math.min(found, 8) + "&7/8 baskets")));
            }

            public boolean isUnlocked(Player player) {
                int found = main.getHalloweenManager() != null ? main.getHalloweenManager().getFoundCount(player.getUniqueId()) : 0;
                return found >= 8;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou need to find &e8 baskets &rto use &6&lFreddy Fazbear &rtitle.");
            }

            public void onEquip(Player player) {
                main.getTitlePacket().setTitle(player, id);
            }

            public void onUnequip(Player player) {
                main.getTitlePacket().clearTitle(player);
            }
        };
    }

    private static Cosmetic fiestaDeLaNoche(Core main) {
        return new Cosmetic("Fiesta De La Noche", CosmeticType.TITLE, CosmeticCategory.RANK, "Fiesta De La Noche",
                Rank.VIP.getTag() + "&c+ Exclusive") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.setDetails(new ItemStack(Material.FIREWORK), main.color("&b&lFIESTA DE LA NOCHE"),
                        main.color("&7Go listen to the album DiscO-Zone.")));
            }

            public boolean isUnlocked(Player player) {
                return player.hasPermission("scb.fiesta");
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou need the rank ") + Rank.VIP.getTag() + main.color("&r+ for this!");
            }

            public void onEquip(Player player) {
                main.getTitlePacket().setTitle(player, id);
            }

            public void onUnequip(Player player) {
                main.getTitlePacket().clearTitle(player);
            }
        };
    }

    private static Cosmetic merry(Core main) {
        return new Cosmetic("Merry", CosmeticType.TITLE, CosmeticCategory.HOLIDAY, "Merry",
                "Christmas 2025 Exclusive") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.setDetails(new ItemStack(Material.LONG_GRASS, 1, (byte) 2), "&c&lMerry"));
            }

            public boolean isUnlocked(Player player) {
                return main.getDataManager().getPlayerData(player).merryTitle == 1;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou must claim the &eDay 6 reward &rto use the &c&lMerry &rtitle.");
            }

            public void onEquip(Player player) {
                main.getTitlePacket().setTitle(player, id);
            }

            public void onUnequip(Player player) {
                main.getTitlePacket().clearTitle(player);
            }
        };
    }

    private static Cosmetic hoHoHo(Core main) {
        return new Cosmetic("Ho Ho Ho", CosmeticType.TITLE, CosmeticCategory.HOLIDAY, "Ho Ho Ho",
                "Christmas 2025 Exclusive") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.createSkullTexture(HOHOHO_TEXTURE, "&c&lHO &2&lHO &c&lHO"));
            }

            public boolean isUnlocked(Player player) {
                return main.getDataManager().getPlayerData(player).hohohoTitle == 1;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou must claim the &eChristmas Day reward &rto use the &c&lHO &2&lHO &c&lHO &rtitle.");
            }

            public void onEquip(Player player) {
                main.getTitlePacket().setTitle(player, id);
            }

            public void onUnequip(Player player) {
                main.getTitlePacket().clearTitle(player);
            }
        };
    }

    private static Cosmetic mrGrinch(Core main) {
        return new Cosmetic("Mr. Grinch", CosmeticType.TITLE, CosmeticCategory.HOLIDAY, "Mr. Grinch",
                "Christmas 2026 Exclusive") {
            public ItemStack getIcon(Player player) {
                int found = main.getChristmasManager() != null ? main.getChristmasManager().getFoundCount(player.getUniqueId()) : 0;
                return withRequirementLore(ItemHelper.createSkullTexture(GRINCH_TEXTURE, main.color("&2&lMR. GRINCH"), "",
                        main.color("&7Progress: &e" + Math.min(found, 3) + "&7/3 presents")));
            }

            public boolean isUnlocked(Player player) {
                int found = main.getChristmasManager() != null ? main.getChristmasManager().getFoundCount(player.getUniqueId()) : 0;
                return found >= 3;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou need to find &e3 presents &rto use &2&lMR. GRINCH &rtitle.");
            }

            public void onEquip(Player player) {
                main.getTitlePacket().setTitle(player, id);
            }

            public void onUnequip(Player player) {
                main.getTitlePacket().clearTitle(player);
            }
        };
    }

    /** Tournament-champion titles: locked to one exact player name, different icon/name. */
    private static Cosmetic nameLockedTitle(Core main, String cosmeticId, Material iconMaterial, String displayName,
                                             String championLabel, String requiredPlayerName) {
        return new Cosmetic(cosmeticId, CosmeticType.TITLE, CosmeticCategory.ACHIEVEMENT, main.color(displayName),
                "Tournament Champion Exclusive") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.setDetails(new ItemStack(iconMaterial), main.color(displayName),
                        main.color("&7Exclusive title for the winner of the"),
                        main.color("&7the " + championLabel + ".")));
            }

            public boolean isUnlocked(Player player) {
                return player.getName().equals(requiredPlayerName);
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou need to be the &b&l" + championLabel + " &rto use this title.");
            }

            public void onEquip(Player player) {
                main.getTitlePacket().setTitle(player, id);
            }

            public void onUnequip(Player player) {
                main.getTitlePacket().clearTitle(player);
            }
        };
    }
}
