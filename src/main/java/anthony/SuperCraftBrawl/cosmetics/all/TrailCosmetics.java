package anthony.SuperCraftBrawl.cosmetics.all;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.cosmetics.ChestCosmetic;
import anthony.SuperCraftBrawl.cosmetics.Cosmetic;
import anthony.SuperCraftBrawl.cosmetics.CosmeticCategory;
import anthony.SuperCraftBrawl.cosmetics.CosmeticType;
import anthony.SuperCraftBrawl.cosmetics.CosmeticRegistry;
import anthony.SuperCraftBrawl.cosmetics.ParticleHelper;
import anthony.SuperCraftBrawl.cosmetics.PassCosmetic;
import anthony.SuperCraftBrawl.cosmetics.fx.Colors;
import anthony.SuperCraftBrawl.mysterychest.ChestRarity;
import anthony.util.ItemHelper;
import net.minecraft.server.v1_8_R3.EnumParticle;
import net.minecraft.server.v1_8_R3.PacketPlayOutWorldParticles;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class TrailCosmetics {

    private static final String CANDY_CANE_TEXTURE = "e3RleHR1cmVzOntTS0lOOnt1cmw6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMWM4M2E0MmU4MmNkNmE3MGUyMTZkOWE4YzJmZjZmMWU1ZTViMjU2Y2VhM2I4Y2QyMjU0NzIzOTNhYTNlY2E1YSJ9fX0=";

    private TrailCosmetics() {
    }

    public static void registerAll(Core main, CosmeticRegistry registry) {
        registry.register(snowParticles(main));
        registry.register(candyCaneSwirl(main));
        registry.register(candyAura(main));
        registry.register(snowfall(main));
        registry.register(hollyWreath(main));

        // Won from MysteryChests
        registry.register(musicNotes(main));
        registry.register(lovestruck(main));
        registry.register(infernoRing(main));
        registry.register(enderAura(main));
        registry.register(galaxySwirl(main));
        registry.register(rainCloud(main));
        registry.register(fireflies(main));
        registry.register(rainbow(main));
    }

    /** A little rain cloud over the player's head that drizzles on them. Lobby only, like the other trails. */
    private static Cosmetic rainCloud(Core main) {
        return new ChestCosmetic(main, CosmeticType.TRAIL, "rain_cloud", "Rain Cloud", ChestRarity.COMMON,
                icon(Material.WATER_BUCKET, 0), "&7A tiny rain cloud follows you", "&7around, drizzling on your head.") {
            @Override
            public long getTickPeriod() {
                return 3L;
            }

            @Override
            public void tick(Player player) {
                if (!main.isInLobby(player)) return;

                Location head = player.getLocation().add(0, 2.6, 0);
                ParticleHelper.play(head, EnumParticle.CLOUD, 0.28f, 0.04f, 0.28f, 0f, 3);
                ParticleHelper.play(head.clone().add(0, -0.2, 0), EnumParticle.WATER_DROP, 0.18f, 0.1f, 0.18f, 0f, 2);
            }
        };
    }

    /** Four glowing fireflies drifting lazily around the player. Lobby only, like the other trails. */
    private static Cosmetic fireflies(Core main) {
        return new ChestCosmetic(main, CosmeticType.TRAIL, "fireflies", "Fireflies", ChestRarity.UNCOMMON,
                icon(Material.GLOWSTONE_DUST, 0), "&7Glowing fireflies drift lazily", "&7around you.") {
            @Override
            public long getTickPeriod() {
                return 2L;
            }

            @Override
            public void tick(Player player) {
                if (!main.isInLobby(player)) return;

                // Each one wanders on its own slow loop, worked out from how long the player has been online
                int ticks = player.getTicksLived();
                Location base = player.getLocation();
                for (int k = 0; k < 4; k++) {
                    double a = ticks * 0.05 * (1 + 0.15 * k) + k * 1.7;
                    double radius = 0.9 + 0.35 * Math.sin(ticks * 0.03 + k * 2.1);
                    double y = 0.5 + k * 0.4 + 0.3 * Math.sin(ticks * 0.09 + k * 1.3);
                    Location firefly = base.clone().add(Math.cos(a) * radius, y, Math.sin(a) * radius);
                    ParticleHelper.dust(firefly, 200, 255, 70);

                    if (k == (ticks / 14) % 4 && ticks % 14 == 0)
                        ParticleHelper.play(firefly, EnumParticle.FIREWORKS_SPARK, 0.05f, 0.05f, 0.05f, 0f, 1);
                }
            }
        };
    }

    /** A small rainbow arching over the player's head and a trail of changing colors under their feet. Lobby only. */
    private static Cosmetic rainbow(Core main) {
        return new ChestCosmetic(main, CosmeticType.TRAIL, "rainbow", "Rainbow", ChestRarity.RARE,
                icon(Material.STAINED_CLAY, 3), "&7A rainbow arches over your head", "&7and colors the ground you walk.") {
            @Override
            public long getTickPeriod() {
                return 2L;
            }

            @Override
            public void tick(Player player) {
                if (!main.isInLobby(player)) return;

                int ticks = player.getTicksLived();
                Location loc = player.getLocation();

                // Five bands, red on the outside to blue on the inside, in an arch across the way they face
                if (ticks % 6 == 0) {
                    double yaw = Math.toRadians(loc.getYaw());
                    double rightX = -Math.cos(yaw);
                    double rightZ = -Math.sin(yaw);
                    for (int band = 0; band < 5; band++) {
                        double radius = 0.85 - band * 0.1;
                        int[] c = Colors.hsb(band * 0.14, 0.9, 1.0);
                        for (int point = -1; point <= 1; point++) {
                            double angle = Math.PI / 2 + point * Math.PI / 3.2;
                            double along = Math.cos(angle) * radius;
                            double up = Math.sin(angle) * radius * 0.7;
                            ParticleHelper.dust(loc.clone().add(rightX * along, 2.1 + up, rightZ * along), c[0], c[1], c[2]);
                        }
                    }
                }

                // Where they walk: a dot that cycles through the colors
                int[] c = Colors.hsb(ticks * 0.03, 0.9, 1.0);
                ParticleHelper.dust(loc.clone().add(0, 0.15, 0), c[0], c[1], c[2]);
            }
        };
    }

    private static ItemStack icon(Material material, int data) {
        return new ItemStack(material, 1, (short) data);
    }

    /** Little music notes floating up around the player. Lobby only, like the other trails. */
    private static Cosmetic musicNotes(Core main) {
        return new ChestCosmetic(main, CosmeticType.TRAIL, "music_notes", "Music Notes", ChestRarity.COMMON,
                icon(Material.NOTE_BLOCK, 0), "&7Colorful notes drift up", "&7around you as you move.") {
            @Override
            public long getTickPeriod() {
                return 4L;
            }

            @Override
            public void tick(Player player) {
                if (!main.isInLobby(player)) return;

                // A single colored note at a time, bobbing around the shoulders
                int ticks = player.getTicksLived();
                double angle = ticks * 0.35;
                Location note = player.getLocation().add(Math.cos(angle) * 0.7, 1.7 + Math.sin(ticks * 0.2) * 0.3,
                        Math.sin(angle) * 0.7);
                ParticleHelper.play(note, EnumParticle.NOTE, 0f, 0f, 0f, 1f, 1);
            }
        };
    }

    /** Hearts floating up from above the player's head. Lobby only, like the other trails. */
    private static Cosmetic lovestruck(Core main) {
        return new ChestCosmetic(main, CosmeticType.TRAIL, "lovestruck", "Lovestruck", ChestRarity.UNCOMMON,
                icon(Material.RED_ROSE, 0), "&7Hearts float up from above", "&7your head. Aww!") {
            @Override
            public long getTickPeriod() {
                return 6L;
            }

            @Override
            public void tick(Player player) {
                if (!main.isInLobby(player)) return;

                Location above = player.getLocation().add(0, 2.2, 0);
                ParticleHelper.play(above, EnumParticle.HEART, 0.4f, 0.15f, 0.4f, 0f, 2);
            }
        };
    }

    /** A ring of fire spinning around the player's waist with the odd drip of lava. Lobby only. */
    private static Cosmetic infernoRing(Core main) {
        return new ChestCosmetic(main, CosmeticType.TRAIL, "inferno_ring", "Inferno Ring", ChestRarity.RARE,
                icon(Material.BLAZE_POWDER, 0), "&7A ring of fire spins around", "&7you, dripping hot lava.") {
            @Override
            public long getTickPeriod() {
                return 2L;
            }

            @Override
            public void tick(Player player) {
                if (!main.isInLobby(player)) return;

                int ticks = player.getTicksLived();
                double rotation = ticks * 0.2;
                Location base = player.getLocation();

                // Two flames on opposite sides of the ring
                for (int i = 0; i < 2; i++) {
                    double angle = rotation + i * Math.PI;
                    Location flame = base.clone().add(Math.cos(angle) * 0.9, 0.9, Math.sin(angle) * 0.9);
                    ParticleHelper.play(flame, EnumParticle.FLAME, 0.03f, 0.03f, 0.03f, 0.01f, 2);
                }

                if (ticks % 10 == 0)
                    ParticleHelper.play(base.clone().add(0, 2.0, 0), EnumParticle.DRIP_LAVA, 0.3f, 0f, 0.3f, 0f, 1);
            }
        };
    }

    /** Purple portal particles pulled in a spiral around the player. Lobby only, like the other trails. */
    private static Cosmetic enderAura(Core main) {
        return new ChestCosmetic(main, CosmeticType.TRAIL, "ender_aura", "Ender Aura", ChestRarity.RARE,
                icon(Material.EYE_OF_ENDER, 0), "&7The power of the End swirls", "&7around you.") {
            @Override
            public long getTickPeriod() {
                return 2L;
            }

            @Override
            public void tick(Player player) {
                if (!main.isInLobby(player)) return;

                int ticks = player.getTicksLived();
                Location base = player.getLocation();

                // A spiral that climbs from the feet to above the head and starts over
                double progress = (ticks % 40) / 40.0;
                double angle = ticks * 0.4;
                double radius = 0.9 - progress * 0.4;
                Location point = base.clone().add(Math.cos(angle) * radius, progress * 2.2, Math.sin(angle) * radius);
                ParticleHelper.play(point, EnumParticle.PORTAL, 0.05f, 0.05f, 0.05f, 0.3f, 6);
                ParticleHelper.play(base.clone().add(0, 1.0, 0), EnumParticle.PORTAL, 0.5f, 0.8f, 0.5f, 0.6f, 3);
            }
        };
    }

    /** Two interlocking spirals of purple, pink and blue stardust, the best particle effect there is. Lobby only. */
    private static Cosmetic galaxySwirl(Core main) {
        return new ChestCosmetic(main, CosmeticType.TRAIL, "galaxy_swirl", "Galaxy Swirl", ChestRarity.LEGENDARY,
                icon(Material.NETHER_STAR, 0), "&7A swirling galaxy of stardust", "&7follows you everywhere.") {
            @Override
            public long getTickPeriod() {
                return 2L;
            }

            @Override
            public void tick(Player player) {
                if (!main.isInLobby(player)) return;

                int ticks = player.getTicksLived();
                Location base = player.getLocation();

                // Two arms of the galaxy, each rising and turning, in three shades
                for (int arm = 0; arm < 2; arm++) {
                    double angle = ticks * 0.25 + arm * Math.PI;
                    double height = 0.2 + ((ticks + arm * 20) % 40) / 40.0 * 1.9;
                    Location point = base.clone().add(Math.cos(angle) * 1.0, height, Math.sin(angle) * 1.0);

                    int shade = (ticks / 2 + arm) % 3;
                    if (shade == 0)
                        ParticleHelper.dust(point, 170, 60, 255);
                    else if (shade == 1)
                        ParticleHelper.dust(point, 255, 90, 200);
                    else
                        ParticleHelper.dust(point, 70, 120, 255);
                }

                // A few twinkling stars around the whole thing
                if (ticks % 6 == 0)
                    ParticleHelper.play(base.clone().add(0, 1.1, 0), EnumParticle.FIREWORKS_SPARK, 0.7f, 0.9f, 0.7f, 0.01f, 2);
            }
        };
    }

    /** Snowflakes drifting down from above the player's head. Lobby only, like the other trails. */
    private static Cosmetic snowfall(Core main) {
        return new PassCosmetic(main, CosmeticType.TRAIL, "snowfall", "Snowfall", "&bSnowfall",
                Material.SNOW_BALL, 0, "&7Snow gently falls over you", "&7wherever you go.") {
            @Override
            public long getTickPeriod() {
                return 2L;
            }

            @Override
            public void tick(Player player) {
                if (!main.isInLobby(player)) return;

                Location above = player.getLocation().add(0, 2.6, 0);
                ParticleHelper.play(above, EnumParticle.SNOW_SHOVEL, 0.6f, 0.15f, 0.6f, 0f, 4);
                ParticleHelper.play(above, EnumParticle.CLOUD, 0.5f, 0.1f, 0.5f, 0f, 1);
            }
        };
    }

    /** A ring of holly leaves and berries slowly circling the player. Lobby only, like the other trails. */
    private static Cosmetic hollyWreath(Core main) {
        return new PassCosmetic(main, CosmeticType.TRAIL, "holly_wreath", "Holly Wreath", "&aHolly Wreath",
                Material.LEAVES, 1, "&7A wreath of holly leaves and", "&7red berries circles around you.") {
            @Override
            public long getTickPeriod() {
                return 2L;
            }

            @Override
            public void tick(Player player) {
                if (!main.isInLobby(player)) return;

                // Driven by how long the player has been online, so no per-player state is kept
                int ticks = player.getTicksLived();
                double rotation = ticks * 0.12;
                Location base = player.getLocation();

                int points = 6;
                for (int i = 0; i < points; i++) {
                    double angle = rotation + i * 2 * Math.PI / points;
                    double bob = Math.sin(ticks * 0.1 + i) * 0.1;
                    Location point = base.clone().add(Math.cos(angle) * 0.9, 1.0 + bob, Math.sin(angle) * 0.9);

                    // Two red berries for every four green leaves
                    if (i % 3 == 1)
                        ParticleHelper.dust(point, 220, 30, 30);
                    else
                        ParticleHelper.dust(point, 30, 160, 50);
                }
            }
        };
    }

    private static Cosmetic snowParticles(Core main) {
        return new Cosmetic("snow_particles", CosmeticType.TRAIL, CosmeticCategory.HOLIDAY, "Snow Particles",
                "Christmas 2025 Exclusive") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.setDetails(ItemHelper.create(Material.SNOW_BALL), "&bSnow Particles"));
            }

            public boolean isUnlocked(Player player) {
                return main.getDataManager().getPlayerData(player).snowParticles == 1;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou have not unlocked this yet!");
            }

            public void onEquip(Player player) {
            }

            public void onUnequip(Player player) {
            }

            @Override
            public long getTickPeriod() {
                return 1L;
            }

            public void tick(Player player) {
                if (!main.isInLobby(player)) return;

                Location loc = player.getLocation().add(0, 0.2, 0);
                PacketPlayOutWorldParticles packet = new PacketPlayOutWorldParticles(EnumParticle.CLOUD, false,
                        (float) loc.getX(), (float) loc.getY(), (float) loc.getZ(), 0.3f, 0.3f, 0.3f, 0f, 5);

                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    ((CraftPlayer) onlinePlayer).getHandle().playerConnection.sendPacket(packet);
                }
            }
        };
    }

    private static Cosmetic candyCaneSwirl(Core main) {
        return new Cosmetic("candy_cane_swirl", CosmeticType.TRAIL, CosmeticCategory.HOLIDAY, "Candy Cane Swirl",
                "Christmas 2024 Exclusive") {
            private double angle = 0;

            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.createSkullTexture(CANDY_CANE_TEXTURE, "&cCandy &fCane &cSwirl"));
            }

            public boolean isUnlocked(Player player) {
                return main.getDataManager().getPlayerData(player).candycaneParticles == 1;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou have not unlocked this yet!");
            }

            public void onEquip(Player player) {
            }

            public void onUnequip(Player player) {
            }

            @Override
            public long getTickPeriod() {
                return 1L;
            }

            @Override
            public void tick(Player player) {
                if (!main.isInLobby(player)) return;

                angle += Math.PI / 16;

                double radius = 1.0;
                double height = 1.0;

                double xRed = radius * Math.cos(angle);
                double zRed = radius * Math.sin(angle);

                double xWhite = radius * Math.cos(angle + Math.PI);
                double zWhite = radius * Math.sin(angle + Math.PI);

                Location baseLoc = player.getLocation();

                sendParticleToAll(EnumParticle.REDSTONE, baseLoc.getX() + xRed, baseLoc.getY() + height,
                        baseLoc.getZ() + zRed, 0.1f, 0.1f, 0.1f, 0f, 5);

                sendParticleToAll(EnumParticle.SNOW_SHOVEL, baseLoc.getX() + xWhite, baseLoc.getY() + height,
                        baseLoc.getZ() + zWhite, 0.1f, 0.1f, 0.1f, 0f, 5);
            }

            private void sendParticleToAll(EnumParticle particle, double x, double y, double z, float offsetX,
                                            float offsetY, float offsetZ, float speed, int count) {
                PacketPlayOutWorldParticles packet = new PacketPlayOutWorldParticles(particle, false,
                        (float) x, (float) y, (float) z, offsetX, offsetY, offsetZ, speed, count);

                for (Player online : Bukkit.getOnlinePlayers()) {
                    ((CraftPlayer) online).getHandle().playerConnection.sendPacket(packet);
                }
            }
        };
    }

    private static Cosmetic candyAura(Core main) {
        return new Cosmetic("candy_aura", CosmeticType.TRAIL, CosmeticCategory.HOLIDAY, "Candy Aura",
                "Halloween 2025 Exclusive") {
            public ItemStack getIcon(Player player) {
                int found = main.getHalloweenManager() != null
                        ? main.getHalloweenManager().getFoundCount(player.getUniqueId()) : 0;
                return withRequirementLore(ItemHelper.setDetails(ItemHelper.create(Material.SUGAR),
                        main.color("&dCandy Aura"), "",
                        main.color("&7Progress: &e" + Math.min(found, 4) + "&7/4 baskets")));
            }

            public boolean isUnlocked(Player player) {
                int found = main.getHalloweenManager() != null
                        ? main.getHalloweenManager().getFoundCount(player.getUniqueId()) : 0;
                return found >= 4;
            }

            public String getUnlockMessage(Player player) {
                int found = main.getHalloweenManager() != null
                        ? main.getHalloweenManager().getFoundCount(player.getUniqueId()) : 0;
                return main.color("&c&l(!) &rYou need &e4&r baskets to use this!");
            }

            public void onEquip(Player player) {
                main.getCandyAuraManager().enable(player);
            }

            public void onUnequip(Player player) {
                main.getCandyAuraManager().disable(player);
            }
        };
    }
}
