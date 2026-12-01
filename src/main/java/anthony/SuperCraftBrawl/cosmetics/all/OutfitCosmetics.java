package anthony.SuperCraftBrawl.cosmetics.all;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.cosmetics.ChestCosmetic;
import anthony.SuperCraftBrawl.cosmetics.Cosmetic;
import anthony.SuperCraftBrawl.cosmetics.CosmeticCategory;
import anthony.SuperCraftBrawl.cosmetics.CosmeticType;
import anthony.SuperCraftBrawl.cosmetics.CosmeticRegistry;
import anthony.SuperCraftBrawl.cosmetics.Outfit;
import anthony.SuperCraftBrawl.mysterychest.ChestRarity;
import anthony.SuperCraftBrawl.mysterychest.MysteryChestLoot;
import anthony.SuperCraftBrawl.ranks.Rank;
import anthony.util.ItemHelper;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class OutfitCosmetics {

    private static final String ELF_TEXTURE = "e3RleHR1cmVzOntTS0lOOnt1cmw6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOWQwZmJjN2E2YWQ4M2U5MjRkYjZjYTBjYTM0N2RjZjVmMmY0MzRmMzQ3NDJmODMyOTYwYTA0MDZmYmRiYjE4NyJ9fX0=";
    private static final String SANTA_TEXTURE = "e3RleHR1cmVzOntTS0lOOnt1cmw6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTExYjFiM2U3NzI4ZWQzZTI2NzMzZGZhYjljNTBhNmM3YzY4OTEzODk3MTU3ZDY4MmY4Njg3NTZkYzY2YWUifX19";
    private static final String PIRATE_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNjlhYzgwNGEyYzVhOGVhNTdlZjY5NjU3YWI2NDM0N2QxZWQzNmIzNGNhNzBhMjE4ZjZhNjNkNWI2YWEyZmU5ZiJ9fX0=";
    private static final String FREDDY_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZWRiMjdjY2I0ZjEyNjQwZjFiNThlYTYyZDkwY2RhY2U0NGMwZjJkYTlmMzkwOGUyNWViMTZiZGI1YmJiNWE2NSJ9fX0=";
    private static final String RUDOLPH_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZWJkNDZiMzhiMjFiMzQyY2FmOTE3YWQ5Y2E0MmFmYjY4Mzg4YTU1OTFiY2M5YWRlZDFlOGUzNDZlMTg4OTAifX19";
    private static final String GRINCH_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNWVkYmRjNDFiZjQ4OWNjMWU5NjhmNDA0YWFjNWYyNDEwZTllZjk1MzViYjBhYWU3ZGEyZDljYTQxYWI1ZmY4MyJ9fX0=";

    private OutfitCosmetics() {
    }

    public static void registerAll(Core main, CosmeticRegistry registry) {
        registry.register(astronaut(main));
        registry.register(santa(main));
        registry.register(pirate(main));
        registry.register(elf(main));
        registry.register(golden(main));
        registry.register(diamond(main));
        registry.register(freddy(main));
        registry.register(rudolph(main));
        registry.register(grinch(main));

        // Won from MysteryChests (the Astronaut and Santa outfits above are too)
        registry.register(ninja(main));
        registry.register(cactus(main));
        registry.register(iceKnight(main));
        registry.register(royalKing(main));
        registry.register(robot(main));
        registry.register(pirateCaptain(main));
    }

    private static Cosmetic robot(Core main) {
        return new ChestOutfit(main, "robot", "Robot Outfit", ChestRarity.UNCOMMON,
                new ItemStack(Material.IRON_BLOCK),
                "&7BEEP BOOP. All systems online.") {
            @Override
            protected Outfit build() {
                return new Outfit(getColoredName(),
                        finish(new ItemStack(Material.IRON_BLOCK), false),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_CHESTPLATE, "9A9A9A"), false),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_LEGGINGS, "7A7A7A"), false),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_BOOTS, "4A4A4A"), false));
            }
        };
    }

    private static Cosmetic pirateCaptain(Core main) {
        return new ChestOutfit(main, "pirate_captain", "Pirate Captain Outfit", ChestRarity.RARE,
                ItemHelper.createColoredArmor(Material.LEATHER_CHESTPLATE, "A01818"),
                "&7A black hat, a red coat and", "&7the whole sea to rule.") {
            @Override
            protected Outfit build() {
                return new Outfit(getColoredName(),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_HELMET, "111111"), true),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_CHESTPLATE, "A01818"), true),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_LEGGINGS, "111111"), true),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_BOOTS, "5C3A1A"), true));
            }
        };
    }

    /** Blank line, then the rarity lines every MysteryChest cosmetic shows at the bottom of its icon. */
    private static List<String> rarityLore(ChestRarity rarity) {
        List<String> lore = new ArrayList<>();
        lore.add("");
        lore.addAll(MysteryChestLoot.rarityLore(rarity));
        return lore;
    }

    /** Base for outfits won from MysteryChests. */
    private abstract static class ChestOutfit extends ChestCosmetic {
        ChestOutfit(Core main, String id, String displayName, ChestRarity rarity, ItemStack icon, String... description) {
            super(main, CosmeticType.OUTFIT, id, displayName, rarity, icon, description);
        }

        /** The worn pieces. The Outfit stamps the colored name onto each one. */
        protected abstract Outfit build();

        @Override
        public void onEquip(Player player) {
            build().equip(player);
        }

        @Override
        public void onUnequip(Player player) {
            main.getListener().resetArmor(player);
        }

        /** Marks a piece as unbreakable and, if asked, enchant-glowing. */
        protected static ItemStack finish(ItemStack piece, boolean glow) {
            if (glow)
                ItemHelper.setGlowing(piece, true);
            return ItemHelper.setUnbreakable(piece);
        }
    }

    private static Cosmetic ninja(Core main) {
        return new ChestOutfit(main, "ninja", "Ninja Outfit", ChestRarity.COMMON,
                ItemHelper.createColoredArmor(Material.LEATHER_HELMET, "1A1A1A"),
                "&7Silent, swift and dressed", "&7all in black.") {
            @Override
            protected Outfit build() {
                return new Outfit(getColoredName(),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_HELMET, "1A1A1A"), false),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_CHESTPLATE, "1A1A1A"), false),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_LEGGINGS, "1A1A1A"), false),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_BOOTS, "3A3A3A"), false));
            }
        };
    }

    private static Cosmetic cactus(Core main) {
        return new ChestOutfit(main, "cactus", "Cactus Outfit", ChestRarity.UNCOMMON,
                new ItemStack(Material.CACTUS),
                "&7Prickly on the outside,", "&7friendly on the inside.") {
            @Override
            protected Outfit build() {
                return new Outfit(getColoredName(),
                        finish(new ItemStack(Material.CACTUS), false),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_CHESTPLATE, "2E8B2E"), false),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_LEGGINGS, "2E8B2E"), false),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_BOOTS, "1F6B1F"), false));
            }
        };
    }

    private static Cosmetic iceKnight(Core main) {
        return new ChestOutfit(main, "ice_knight", "Ice Knight Outfit", ChestRarity.RARE,
                new ItemStack(Material.PACKED_ICE),
                "&7Armor forged from the", "&7coldest glacier.") {
            @Override
            protected Outfit build() {
                return new Outfit(getColoredName(),
                        finish(new ItemStack(Material.PACKED_ICE), true),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_CHESTPLATE, "7FD4FF"), true),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_LEGGINGS, "BFEFFF"), true),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_BOOTS, "FFFFFF"), true));
            }
        };
    }

    private static Cosmetic royalKing(Core main) {
        return new ChestOutfit(main, "royal_king", "Royal King Outfit", ChestRarity.LEGENDARY,
                ItemHelper.setGlowing(new ItemStack(Material.GOLD_HELMET), true),
                "&7A golden crown and royal", "&7purple robes fit for a king.") {
            @Override
            protected Outfit build() {
                return new Outfit(getColoredName(),
                        finish(new ItemStack(Material.GOLD_HELMET), true),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_CHESTPLATE, "6A0DAD"), true),
                        finish(ItemHelper.createColoredArmor(Material.LEATHER_LEGGINGS, "6A0DAD"), true),
                        finish(new ItemStack(Material.GOLD_BOOTS), true));
            }
        };
    }

    private static Cosmetic astronaut(Core main) {
        return new Cosmetic("astronaut", CosmeticType.OUTFIT, CosmeticCategory.CRATE, "Astronaut Outfit",
                MysteryChestLoot.REQUIREMENT) {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.create(Material.GLASS,
                        ChatColor.YELLOW.toString() + ChatColor.BOLD + "Astronaut Outfit", rarityLore(ChestRarity.LEGENDARY)));
            }

            @Override
            public ChestRarity getChestRarity() {
                return ChestRarity.LEGENDARY;
            }

            @Override
            public void grantFromChest(Player player) {
                main.getDataManager().getPlayerData(player).astronaut = 1;
            }

            public boolean isUnlocked(Player player) {
                return main.getDataManager().getPlayerData(player).astronaut == 1;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou have not unlocked this cosmetic!");
            }

            public void onEquip(Player player) {
                new Outfit(displayName, getIcon(player),
                        ItemHelper.createColoredArmor(Material.LEATHER_CHESTPLATE, Color.WHITE),
                        ItemHelper.createColoredArmor(Material.LEATHER_LEGGINGS, Color.WHITE),
                        ItemHelper.createColoredArmor(Material.LEATHER_BOOTS, Color.WHITE)
                ).equip(player);
            }

            public void onUnequip(Player player) {
                main.getListener().resetArmor(player);
            }
        };
    }

    private static Cosmetic santa(Core main) {
        return new Cosmetic("santa", CosmeticType.OUTFIT, CosmeticCategory.CRATE, "Santa Outfit",
                MysteryChestLoot.REQUIREMENT) {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.createSkullTexture(SANTA_TEXTURE,
                        ChatColor.RED.toString() + ChatColor.BOLD + "Santa Outfit",
                        rarityLore(ChestRarity.RARE).toArray(new String[0])));
            }

            @Override
            public ChestRarity getChestRarity() {
                return ChestRarity.RARE;
            }

            @Override
            public void grantFromChest(Player player) {
                main.getDataManager().getPlayerData(player).santaoutfit = 1;
            }

            public boolean isUnlocked(Player player) {
                return main.getDataManager().getPlayerData(player).santaoutfit == 1;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou have not unlocked this cosmetic!");
            }

            public void onEquip(Player player) {
                new Outfit(displayName, getIcon(player),
                        ItemHelper.createColoredArmor(Material.LEATHER_CHESTPLATE, Color.RED),
                        ItemHelper.createColoredArmor(Material.LEATHER_LEGGINGS, Color.RED),
                        ItemHelper.createColoredArmor(Material.LEATHER_BOOTS, Color.RED)
                ).equip(player);
            }

            public void onUnequip(Player player) {
                main.getListener().resetArmor(player);
            }
        };
    }

    private static Cosmetic pirate(Core main) {
        return new Cosmetic("pirate", CosmeticType.OUTFIT, CosmeticCategory.ACHIEVEMENT, "Pirate Outfit",
                "Fishing Reward") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.createSkullTexture(PIRATE_TEXTURE, "&3&lPirate Outfit"));
            }

            public boolean isUnlocked(Player player) {
                return main.getDataManager().getPlayerData(player).rewardLevel >= 6;
            }

            public String getUnlockMessage(Player player) {
                return "" + ChatColor.RED + ChatColor.BOLD + "(!) " + ChatColor.RESET + "You have not unlocked this cosmetic yet!";
            }

            public void onEquip(Player player) {
                new Outfit(displayName, getIcon(player),
                        ItemHelper.createColoredArmor(Material.LEATHER_CHESTPLATE, Color.GREEN),
                        ItemHelper.createColoredArmor(Material.LEATHER_LEGGINGS, Color.MAROON),
                        ItemHelper.createColoredArmor(Material.LEATHER_BOOTS, Color.BLACK)
                ).equip(player);
            }

            public void onUnequip(Player player) {
                main.getListener().resetArmor(player);
            }
        };
    }

    private static Cosmetic elf(Core main) {
        return new Cosmetic("elf", CosmeticType.OUTFIT, CosmeticCategory.HOLIDAY, "Elf Outfit",
                "Christmas 2024 Exclusive") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.createSkullTexture(ELF_TEXTURE, "&a&lElf Outfit"));
            }

            public boolean isUnlocked(Player player) {
                return main.getDataManager().getPlayerData(player).elfCosmetic == 1;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou have not unlocked this cosmetic yet!");
            }

            public void onEquip(Player player) {
                new Outfit(displayName, getIcon(player),
                        ItemHelper.createColoredArmor(Material.LEATHER_CHESTPLATE, Color.GREEN),
                        ItemHelper.createColoredArmor(Material.LEATHER_LEGGINGS, Color.RED),
                        ItemHelper.createColoredArmor(Material.LEATHER_BOOTS, Color.GREEN)
                ).equip(player);
            }

            public void onUnequip(Player player) {
                main.getListener().resetArmor(player);
            }
        };
    }

    private static Cosmetic golden(Core main) {
        return new Cosmetic("golden", CosmeticType.OUTFIT, CosmeticCategory.RANK, "Golden Outfit",
                Rank.VIP.getTag() + "&c+ Exclusive") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.create(Material.GOLD_HELMET, main.color("&6&lGolden Outfit")));
            }

        public boolean isUnlocked(Player player) {
                return player.hasPermission("scb.vip");
            }

            public String getUnlockMessage(Player player) {
                return "" + ChatColor.RED + ChatColor.BOLD + "(!) " + ChatColor.RESET + "You need the rank "
                        + Rank.VIP.getTag() + ChatColor.RESET + " to use this!";
            }

            public void onEquip(Player player) {
                new Outfit(displayName, getIcon(player),
                        ItemHelper.create(Material.GOLD_CHESTPLATE),
                        ItemHelper.create(Material.GOLD_LEGGINGS),
                        ItemHelper.create(Material.GOLD_BOOTS)
                ).equip(player);
            }

            public void onUnequip(Player player) {
                main.getListener().resetArmor(player);
            }
        };
    }

    private static Cosmetic diamond(Core main) {
        return new Cosmetic("diamond", CosmeticType.OUTFIT, CosmeticCategory.RANK, "Diamond Outfit",
                Rank.PRO.getTag() + "&c Exclusive") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.create(Material.DIAMOND_HELMET, main.color("&b&lDiamond Outfit")));
            }

            public boolean isUnlocked(Player player) {
                return player.hasPermission("scb.pro");
            }

            public String getUnlockMessage(Player player) {
            return "" + ChatColor.RED + ChatColor.BOLD + "(!) " + ChatColor.RESET + "You need the rank "
                        + Rank.PRO.getTag() + ChatColor.RESET + " to use this!";
            }

            public void onEquip(Player player) {
                new Outfit(displayName, getIcon(player),
                        ItemHelper.create(Material.DIAMOND_CHESTPLATE),
                        ItemHelper.create(Material.DIAMOND_LEGGINGS),
                        ItemHelper.create(Material.DIAMOND_BOOTS)
                ).equip(player);
            }

            public void onUnequip(Player player) {
                main.getListener().resetArmor(player);
            }
        };
    }

    private static Cosmetic freddy(Core main) {
        return new Cosmetic("freddy", CosmeticType.OUTFIT, CosmeticCategory.HOLIDAY, "Freddy Outfit",
                "Halloween 2025 Exclusive") {
            public ItemStack getIcon(Player player) {
                int basketsFound = main.getHalloweenManager() != null
                        ? main.getHalloweenManager().getFoundCount(player.getUniqueId()) : 0;
                return withRequirementLore(ItemHelper.createSkullTexture(FREDDY_TEXTURE, main.color("&4&6Freddy Outfit"), "",
                        main.color("&7Progress: &e" + Math.min(basketsFound, 6) + "&7/6 baskets")));
            }

            public boolean isUnlocked(Player player) {
                return main.getListener().getHalloweenEventProgress(player) >= 6;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou need &e6&r baskets to use this!");
            }

            public void onEquip(Player player) {
                skullAndLeatherOutfit(displayName, getIcon(player), "7F3A1A", false).equip(player);
            }

            public void onUnequip(Player player) {
                main.getListener().resetArmor(player);
            }
        };
    }

    private static Cosmetic rudolph(Core main) {
        return new Cosmetic("rudolph", CosmeticType.OUTFIT, CosmeticCategory.HOLIDAY, "Rudolph Outfit",
                "Christmas 2025 Exclusive") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.createSkullTexture(RUDOLPH_TEXTURE, main.color("&c&6Rudolph Outfit")));
            }

            public boolean isUnlocked(Player player) {
                return main.getDataManager().getPlayerData(player).rudolphOutfit == 1;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou must claim the &eDay 4 reward &rto use this!");
            }

            public void onEquip(Player player) {
                skullAndLeatherOutfit(displayName, getIcon(player), "7F3A1A", false).equip(player);
            }

            public void onUnequip(Player player) {
                main.getListener().resetArmor(player);
            }
        };
    }

    private static Cosmetic grinch(Core main) {
        return new Cosmetic("grinch", CosmeticType.OUTFIT, CosmeticCategory.HOLIDAY, "Grinch Outfit",
                "Christmas 2026 Exclusive") {
            public ItemStack getIcon(Player player) {
                int found = main.getChristmasManager() != null
                        ? main.getChristmasManager().getFoundCount(player.getUniqueId()) : 0;
                return withRequirementLore(ItemHelper.createSkullTexture(GRINCH_TEXTURE, main.color("&2&lGrinch Outfit"), "",
                        main.color("&7Progress: &e" + Math.min(found, 5) + "&7/5 presents")));
            }

            public boolean isUnlocked(Player player) {
                int found = main.getChristmasManager() != null
                        ? main.getChristmasManager().getFoundCount(player.getUniqueId()) : 0;
                return found >= 5;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou need to find &e5 presents &rto use this!");
            }

            public void onEquip(Player player) {
                skullAndLeatherOutfit(displayName, getIcon(player), "5DB77A", false).equip(player);
            }

            public void onUnequip(Player player) {
                main.getListener().resetArmor(player);
            }
        };
    }

    /** Given helmet + hex-dyed leather chest/legs/boots, all automatically sharing the given
     *  name, unbreakable, with an optional glow. */
    private static Outfit skullAndLeatherOutfit(String name, ItemStack helmet, String hex, boolean glow) {
        ItemStack chestplate = ItemHelper.createColoredArmor(Material.LEATHER_CHESTPLATE, hex);
        ItemStack leggings = ItemHelper.createColoredArmor(Material.LEATHER_LEGGINGS, hex);
        ItemStack boots = ItemHelper.createColoredArmor(Material.LEATHER_BOOTS, hex);

        if (glow) {
            ItemHelper.setGlowing(helmet, true);
            ItemHelper.setGlowing(chestplate, true);
            ItemHelper.setGlowing(leggings, true);
            ItemHelper.setGlowing(boots, true);
        }

        ItemHelper.setUnbreakable(helmet);
        ItemHelper.setUnbreakable(chestplate);
        ItemHelper.setUnbreakable(leggings);
        ItemHelper.setUnbreakable(boots);

        return new Outfit(name, helmet, chestplate, leggings, boots);
    }
}