package anthony.SuperCraftBrawl.cosmetics.all;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.cosmetics.ChestCosmetic;
import anthony.SuperCraftBrawl.cosmetics.Cosmetic;
import anthony.SuperCraftBrawl.cosmetics.CosmeticCategory;
import anthony.SuperCraftBrawl.cosmetics.CosmeticType;
import anthony.SuperCraftBrawl.cosmetics.CosmeticRegistry;
import anthony.SuperCraftBrawl.cosmetics.DeathEffectAnimation;
import anthony.SuperCraftBrawl.cosmetics.ParticleHelper;
import anthony.SuperCraftBrawl.cosmetics.PassCosmetic;
import anthony.SuperCraftBrawl.cosmetics.fx.DeathShows;
import anthony.SuperCraftBrawl.cosmetics.fx.Show;
import anthony.SuperCraftBrawl.cosmetics.fx.ShowRunner;
import anthony.SuperCraftBrawl.cosmetics.fx.WorldStage;
import anthony.SuperCraftBrawl.mysterychest.ChestRarity;
import anthony.util.ItemHelper;
import net.md_5.bungee.api.ChatColor;
import net.minecraft.server.v1_8_R3.EnumParticle;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class DeathEffectCosmetics {

    private DeathEffectCosmetics() {
    }

    public static void registerAll(Core main, CosmeticRegistry registry) {
        registry.register(simple("redstone", "Redstone", Material.REDSTONE));
        registry.register(simple("gold_apple", "Golden Apple", Material.GOLDEN_APPLE));
        registry.register(simple("glowstone", "Glowstone", Material.GLOWSTONE_DUST));
        registry.register(simple("cobweb", "Cobweb", Material.WEB));
        registry.register(simple("exp_bottle", "Exp Bottle", Material.EXP_BOTTLE));
        registry.register(simple("blaze_powder", "Blaze Powder", Material.BLAZE_POWDER));
        registry.register(snowball(main));
        registry.register(pumpkinPie(main));
        registry.register(snowFlurry(main));
        registry.register(giftExplosion(main));

        // Won from MysteryChests. These play for anyone who unlocked them (no rank needed).
        registry.register(showDeath(main, "confetti_pop", "Confetti Pop", ChestRarity.COMMON, Material.FIREWORK_CHARGE,
                where -> DeathShows.confettiPop(where.getX(), where.getY(), where.getZ()),
                "&7A pop of colorful confetti", "&7where you were eliminated."));
        registry.register(showDeath(main, "smoke_bomb", "Smoke Bomb", ChestRarity.COMMON, Material.SULPHUR,
                where -> DeathShows.smokeBomb(where.getX(), where.getY(), where.getZ()),
                "&7You vanish in a puff of", "&7ninja smoke."));
        registry.register(itemRing(main, "feather", "Feather", ChestRarity.COMMON, Material.FEATHER));
        registry.register(itemRing(main, "bone", "Bone", ChestRarity.COMMON, Material.BONE));
        registry.register(itemRing(main, "slimeball", "Slimeball", ChestRarity.COMMON, Material.SLIME_BALL));
        registry.register(showDeath(main, "soul_escape", "Soul Escape", ChestRarity.UNCOMMON, Material.GHAST_TEAR,
                where -> DeathShows.soulEscape(where.getX(), where.getY(), where.getZ()),
                "&7A pale wisp winds up and", "&7away from where you fell."));
        registry.register(showDeath(main, "broken_heart", "Broken Heart", ChestRarity.UNCOMMON, Material.RED_ROSE,
                where -> DeathShows.brokenHeart(where.getX(), where.getY(), where.getZ()),
                "&7Hearts float up, then the", "&7heart breaks."));
        registry.register(itemRing(main, "emerald", "Emerald", ChestRarity.UNCOMMON, Material.EMERALD));
        registry.register(showDeath(main, "glass_shatter", "Glass Shatter", ChestRarity.RARE, Material.GLASS,
                where -> DeathShows.glassShatter(where.getX(), where.getY(), where.getZ()),
                "&7You shatter like glass,", "&7shards flying everywhere."));
        registry.register(showDeath(main, "ender_vanish", "Ender Vanish", ChestRarity.RARE, Material.ENDER_PEARL,
                where -> DeathShows.enderVanish(where.getX(), where.getY(), where.getZ()),
                "&7You teleport away in a swirl", "&7of purple portal particles."));
        registry.register(itemRing(main, "diamond", "Diamond", ChestRarity.RARE, Material.DIAMOND));
    }

    /** Base for death effects won from MysteryChests: a ChestCosmetic that can also be played. */
    private abstract static class ChestDeathEffect extends ChestCosmetic implements DeathEffectAnimation {
        ChestDeathEffect(Core main, String id, String displayName, ChestRarity rarity, Material icon, String... description) {
            super(main, CosmeticType.DEATH_EFFECT, id, displayName, rarity, new ItemStack(icon), description);
        }
    }

    /** Makes the show to play where a player fell. */
    private interface DeathShowMaker {
        Show make(Location where);
    }

    /** A death effect that draws its own animation, a short show (a second or two at most) where the player fell. */
    private static ChestDeathEffect showDeath(final Core main, String id, String name, ChestRarity rarity, Material icon,
                                              final DeathShowMaker maker, String... description) {
        return new ChestDeathEffect(main, id, name, rarity, icon, description) {
            public void play(Location where) {
                new ShowRunner(main, new WorldStage(where.getWorld()), maker.make(where), 60, () -> true).begin();
            }
        };
    }

    /**
     * The classic death effect: a ring of items hovering where the player fell. Same ring as the
     * classic ones, but won from a chest, so it plays for whoever unlocked it. Nobody can pick the
     * items up and they're gone after five seconds.
     */
    private static ChestDeathEffect itemRing(final Core main, String id, String name, ChestRarity rarity,
                                             final Material material) {
        return new ChestDeathEffect(main, id, name, rarity, material,
                "&7A ring of " + name.toLowerCase() + "s hovers", "&7where you were eliminated.") {
            public void play(Location where) {
                World world = where.getWorld();
                final List<Item> items = new ArrayList<>();
                for (int i = 0; i < 10; i++) {
                    double angle = i * Math.PI / 5;
                    Item item = world.dropItem(new Location(world, where.getX() + Math.cos(angle) * 0.5,
                            where.getY() + 1.5, where.getZ() + Math.sin(angle) * 0.5), new ItemStack(material));
                    item.setPickupDelay(Integer.MAX_VALUE);
                    items.add(item);
                }

                Bukkit.getScheduler().runTaskLater(main, new Runnable() {
                    public void run() {
                        for (Item item : items)
                            item.remove();
                    }
                }, 5 * 20L);
            }
        };
    }

    /** Base for death effects from the Battle Pass: they draw their own animation (see DeathEffectAnimation). */
    private abstract static class PassDeathEffect extends PassCosmetic implements DeathEffectAnimation {
        PassDeathEffect(Core main, String id, String displayName, Material icon, String... description) {
            super(main, CosmeticType.DEATH_EFFECT, id, displayName, "&e" + displayName, icon, 0, description);
        }
    }

    private static PassDeathEffect snowFlurry(Core main) {
        return new PassDeathEffect(main, "snow_flurry", "Snow Flurry", Material.SNOW_BLOCK,
                "&7A swirl of snowflakes rises", "&7where you were eliminated.") {
            public void play(Location where) {
                World world = where.getWorld();
                Location center = where.clone().add(0, 1, 0);
                world.playSound(center, Sound.DIG_SNOW, 1f, 1f);

                // Three bursts, each a bit higher than the last, so it looks like it's swirling upwards
                for (int pulse = 0; pulse < 3; pulse++) {
                    final Location at = center.clone().add(0, pulse * 0.5, 0);
                    Runnable burst = new Runnable() {
                        public void run() {
                            ParticleHelper.play(at, EnumParticle.SNOW_SHOVEL, 0.4f, 0.4f, 0.4f, 0.08f, 35);
                            ParticleHelper.play(at, EnumParticle.CLOUD, 0.3f, 0.3f, 0.3f, 0.04f, 8);
                        }
                    };
                    if (pulse == 0)
                        burst.run();
                    else
                        Bukkit.getScheduler().runTaskLater(main, burst, pulse * 4L);
                }
            }
        };
    }

    private static final ItemStack[] GIFTS = {
            new ItemStack(Material.WOOL, 1, (short) 14), // red
            new ItemStack(Material.WOOL, 1, (short) 13), // green
            new ItemStack(Material.WOOL, 1, (short) 0),  // white
            new ItemStack(Material.WOOL, 1, (short) 4)   // yellow
    };

    private static PassDeathEffect giftExplosion(Core main) {
        return new PassDeathEffect(main, "gift_explosion", "Gift Explosion", Material.CHEST,
                "&7Presents burst out in every", "&7direction when you're eliminated!") {
            public void play(Location where) {
                World world = where.getWorld();
                Location center = where.clone().add(0, 1, 0);
                Random random = new Random();

                world.playSound(center, Sound.FIREWORK_BLAST, 1f, 1f);
                ParticleHelper.play(center, EnumParticle.FIREWORKS_SPARK, 0.1f, 0.1f, 0.1f, 0.25f, 25);
                for (int i = 0; i < 6; i++) {
                    ParticleHelper.dust(center.clone().add(random.nextDouble() - 0.5, random.nextDouble() - 0.5,
                            random.nextDouble() - 0.5), 220, 30, 30);
                    ParticleHelper.dust(center.clone().add(random.nextDouble() - 0.5, random.nextDouble() - 0.5,
                            random.nextDouble() - 0.5), 30, 160, 50);
                }

                // Gift boxes flung outwards. Nobody can pick them up and they're gone after 1.5 seconds.
                final List<Item> presents = new ArrayList<>();
                int count = 10;
                for (int i = 0; i < count; i++) {
                    double angle = i * 2 * Math.PI / count;
                    Item present = world.dropItem(center, GIFTS[i % GIFTS.length].clone());
                    present.setPickupDelay(Integer.MAX_VALUE);
                    present.setVelocity(new Vector(Math.cos(angle) * 0.25, 0.4 + random.nextDouble() * 0.15,
                            Math.sin(angle) * 0.25));
                    presents.add(present);
                }

                Bukkit.getScheduler().runTaskLater(main, new Runnable() {
                    public void run() {
                        for (Item present : presents)
                            present.remove();
                    }
                }, 30L);
            }
        };
    }

    /** The always-unlocked death particles have same format, different icon/name. */
    private static Cosmetic simple(String id, String displayName, Material iconMaterial) {
        return new Cosmetic(id, CosmeticType.DEATH_EFFECT, displayName) {
            public ItemStack getIcon(Player player) {
                return ItemHelper.create(iconMaterial, ChatColor.YELLOW + displayName);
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

    private static Cosmetic snowball(Core main) {
        // Handed out by the December advent rewards, so it's a Holiday cosmetic (it has no requirement line)
        return new Cosmetic("snowball", CosmeticType.DEATH_EFFECT, CosmeticCategory.HOLIDAY, "Snowball", null) {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.setDetails(ItemHelper.create(Material.SNOW_BALL), ChatColor.YELLOW + "Snowball"));
            }

            public boolean isUnlocked(Player player) {
                return main.getDataManager().getPlayerData(player).snowballDeathEffect == 1;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou have not unlocked this yet!");
            }

            public void onEquip(Player player) {
            }

            public void onUnequip(Player player) {
            }
        };
    }

    private static Cosmetic pumpkinPie(Core main) {
        return new Cosmetic("pumpkin_pie", CosmeticType.DEATH_EFFECT, CosmeticCategory.HOLIDAY, "Pumpkin Pie",
                "Halloween 2025 Exclusive") {
            public ItemStack getIcon(Player player) {
                int found = main.getHalloweenManager() != null ? main.getHalloweenManager().getFoundCount(player.getUniqueId()) : 0;
                return withRequirementLore(ItemHelper.setDetails(ItemHelper.create(Material.PUMPKIN_PIE), main.color("&6Pumpkin Pie"), "",
                        main.color("&7Progress: &e" + Math.min(found, 7) + "&7/7 baskets")));
            }

            public boolean isUnlocked(Player player) {
                return main.getListener().getHalloweenEventProgress(player) >= 7;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou need &e7&r baskets to unlock this!");
            }

            public void onEquip(Player player) {
            }

            public void onUnequip(Player player) {
            }
        };
    }
}
