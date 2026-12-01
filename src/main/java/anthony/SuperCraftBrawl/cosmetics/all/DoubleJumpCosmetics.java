package anthony.SuperCraftBrawl.cosmetics.all;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.cosmetics.ChestCosmetic;
import anthony.SuperCraftBrawl.cosmetics.CosmeticType;
import anthony.SuperCraftBrawl.cosmetics.CosmeticRegistry;
import anthony.SuperCraftBrawl.cosmetics.DoubleJumpAnimation;
import anthony.SuperCraftBrawl.cosmetics.ParticleHelper;
import anthony.SuperCraftBrawl.cosmetics.PassCosmetic;
import anthony.SuperCraftBrawl.cosmetics.fx.Colors;
import anthony.SuperCraftBrawl.mysterychest.ChestRarity;
import anthony.SuperCraftBrawl.cosmetics.ReindeerLeapSpiral;
import net.minecraft.server.v1_8_R3.EnumParticle;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Double jump effects. With none equipped the double jump keeps its classic snowball poof.
 * Each effect is a single short burst (no ticking), so nothing is kept between jumps. The exception is the Reindeer
 * Leap, drawn over 13 ticks by one task that stops itself.
 */
public final class DoubleJumpCosmetics {

    private DoubleJumpCosmetics() {
    }

    public static void registerAll(Core main, CosmeticRegistry registry) {
        registry.register(snowPuff(main));
        registry.register(snowflakeBurst(main));
        registry.register(reindeerLeap(main));

        // Won from MysteryChests
        registry.register(heartPop(main));
        registry.register(flameBurst(main));
        registry.register(enderWarp(main));
        registry.register(thunderStrike(main));
        registry.register(confettiPop(main));
        registry.register(bubbleBurst(main));
        registry.register(shadowStep(main));
        registry.register(rocketBoost(main));
    }

    private static ChestDoubleJump confettiPop(Core main) {
        return new ChestDoubleJump(main, "confetti_pop_jump", "Confetti Pop", ChestRarity.COMMON, Material.FIREWORK_CHARGE,
                "&7A pop of colorful confetti", "&7bursts out as you jump!") {
            public void play(Player player) {
                Location feet = player.getLocation().add(0, 0.2, 0);
                ThreadLocalRandom random = ThreadLocalRandom.current();
                for (int i = 0; i < 14; i++) {
                    int[] c = Colors.CONFETTI[random.nextInt(Colors.CONFETTI.length)];
                    ParticleHelper.dust(feet.clone().add((random.nextDouble() - 0.5) * 1.4, random.nextDouble() * 0.9,
                            (random.nextDouble() - 0.5) * 1.4), c[0], c[1], c[2]);
                }
                ParticleHelper.play(feet, EnumParticle.FIREWORKS_SPARK, 0.25f, 0.1f, 0.25f, 0.1f, 6);
            }
        };
    }

    private static ChestDoubleJump bubbleBurst(Core main) {
        return new ChestDoubleJump(main, "bubble_burst", "Bubble Burst", ChestRarity.COMMON, Material.SNOW_BALL,
                "&7A ring of bubbles pops out", "&7under your feet!") {
            public void play(Player player) {
                Location feet = player.getLocation().add(0, 0.25, 0);
                for (int i = 0; i < 12; i++) {
                    double a = i * 2 * Math.PI / 12;
                    ParticleHelper.dust(feet.clone().add(Math.cos(a) * 0.9, 0, Math.sin(a) * 0.9), 170, 235, 255);
                }
                ParticleHelper.play(feet.clone().add(0, 0.2, 0), EnumParticle.SNOWBALL, 0.4f, 0.2f, 0.4f, 0.04f, 10);
            }
        };
    }

    private static ChestDoubleJump shadowStep(Core main) {
        return new ChestDoubleJump(main, "shadow_step", "Shadow Step", ChestRarity.UNCOMMON, Material.COAL,
                "&7Dark smoke and shadows swirl", "&7around you as you leap!") {
            public void play(Player player) {
                Location feet = player.getLocation();
                ParticleHelper.play(feet.clone().add(0, 0.5, 0), EnumParticle.SMOKE_LARGE, 0.3f, 0.4f, 0.3f, 0.02f, 6);
                ParticleHelper.play(feet.clone().add(0, 0.6, 0), EnumParticle.SPELL_WITCH, 0.3f, 0.3f, 0.3f, 0f, 6);
                for (int i = 0; i < 12; i++) {
                    double a = i * 2 * Math.PI / 12;
                    ParticleHelper.dust(feet.clone().add(Math.cos(a) * 0.8, 0.3, Math.sin(a) * 0.8), 70, 20, 110);
                }
                for (int i = 0; i < 6; i++) {
                    double a = i * 2 * Math.PI / 6;
                    ParticleHelper.dust(feet.clone().add(Math.cos(a) * 0.4, 1.0, Math.sin(a) * 0.4), 50, 10, 80);
                }
            }
        };
    }

    private static ChestDoubleJump rocketBoost(Core main) {
        return new ChestDoubleJump(main, "rocket_boost", "Rocket Boost", ChestRarity.RARE, Material.FIREBALL,
                "&7Rocket flames blast out under", "&7your feet as you take off!") {
            public void play(Player player) {
                Location feet = player.getLocation();
                ParticleHelper.play(feet, EnumParticle.FLAME, 0.15f, 0.05f, 0.15f, 0.05f, 14);
                ParticleHelper.play(feet.clone().add(0, 0.3, 0), EnumParticle.FLAME, 0.1f, 0.2f, 0.1f, 0.03f, 8);
                ParticleHelper.play(feet, EnumParticle.SMOKE_LARGE, 0.2f, 0.1f, 0.2f, 0.03f, 4);
                ParticleHelper.play(feet, EnumParticle.LAVA, 0.2f, 0.05f, 0.2f, 0f, 3);
            }
        };
    }

    /** Base for double jump cosmetics won from MysteryChests: a ChestCosmetic that can also be played. */
    private abstract static class ChestDoubleJump extends ChestCosmetic implements DoubleJumpAnimation {
        ChestDoubleJump(Core main, String id, String displayName, ChestRarity rarity, Material icon, String... description) {
            super(main, CosmeticType.DOUBLE_JUMP, id, displayName, rarity, new ItemStack(icon), description);
        }
    }

    private static ChestDoubleJump heartPop(Core main) {
        return new ChestDoubleJump(main, "heart_pop", "Heart Pop", ChestRarity.COMMON, Material.RED_ROSE,
                "&7A cloud of little hearts", "&7pops out under your feet!") {
            public void play(Player player) {
                Location feet = player.getLocation().add(0, 0.2, 0);
                ParticleHelper.play(feet, EnumParticle.HEART, 0.5f, 0.15f, 0.5f, 0f, 6);
                ParticleHelper.play(feet, EnumParticle.VILLAGER_HAPPY, 0.4f, 0.1f, 0.4f, 0f, 4);
            }
        };
    }

    private static ChestDoubleJump flameBurst(Core main) {
        return new ChestDoubleJump(main, "flame_burst", "Flame Burst", ChestRarity.UNCOMMON, Material.BLAZE_POWDER,
                "&7A ring of fire blasts out", "&7as you launch off the ground!") {
            public void play(Player player) {
                Location feet = player.getLocation().add(0, 0.15, 0);

                // Ring of flames that shoots outwards
                int points = 12;
                for (int i = 0; i < points; i++) {
                    double angle = i * 2 * Math.PI / points;
                    Location point = feet.clone().add(Math.cos(angle) * 0.5, 0, Math.sin(angle) * 0.5);
                    ParticleHelper.play(point, EnumParticle.FLAME, (float) Math.cos(angle), 0f, (float) Math.sin(angle), 0.12f, 0);
                }

                ParticleHelper.play(feet, EnumParticle.LAVA, 0.3f, 0.05f, 0.3f, 0f, 4);
                ParticleHelper.play(feet, EnumParticle.SMOKE_NORMAL, 0.2f, 0.05f, 0.2f, 0.02f, 6);
            }
        };
    }

    private static ChestDoubleJump enderWarp(Core main) {
        return new ChestDoubleJump(main, "ender_warp", "Ender Warp", ChestRarity.RARE, Material.EYE_OF_ENDER,
                "&7Portal energy spirals up", "&7around you as you warp skyward!") {
            public void play(Player player) {
                Location feet = player.getLocation();

                // Two portal spirals climbing up around the jumper
                int steps = 16;
                for (int i = 0; i < steps; i++) {
                    double angle = i * 0.6;
                    double radius = 0.9 - i * 0.03;
                    for (int arm = 0; arm < 2; arm++) {
                        double a = angle + arm * Math.PI;
                        Location point = feet.clone().add(Math.cos(a) * radius, i * 0.12, Math.sin(a) * radius);
                        ParticleHelper.play(point, EnumParticle.PORTAL, 0.02f, 0.02f, 0.02f, 0.1f, 3);
                    }
                }

                ParticleHelper.play(feet.clone().add(0, 0.5, 0), EnumParticle.SPELL_WITCH, 0.4f, 0.4f, 0.4f, 0f, 8);
            }
        };
    }

    /**
     * A zigzag of lightning that climbs with the player: it starts a little to their left at the jump's
     * start, sweeps right, then left, then right again, all the way up to the top of the jump, so it
     * works for every class however high they jump. No explosion or flash, so it can't be mistaken for
     * something happening in a game.
     */
    private static ChestDoubleJump thunderStrike(final Core main) {
        return new ChestDoubleJump(main, "thunder_strike", "Thunder Strike", ChestRarity.LEGENDARY, Material.NETHER_STAR,
                "&7A zigzag of lightning climbs", "&7with you all the way up!") {
            public void play(final Player player) {
                final World world = player.getWorld();
                final Location start = player.getLocation();
                final double startY = start.getY();

                // "Left" is sideways to the way the player is facing
                double yaw = Math.toRadians(start.getYaw());
                double facingX = -Math.sin(yaw);
                double facingZ = Math.cos(yaw);
                final LightningPath path = new LightningPath(world, start.getX(), startY + BODY, start.getZ(),
                        facingZ, -facingX, new Random());

                sendDust(path.advance(start.getX(), startY + BODY, start.getZ()), false);

                // Lives only for this one jump: it ends at the top of the jump, on landing, if they leave
                // or die, and after 2 seconds no matter what.
                new BukkitRunnable() {
                    private double lastY = startY;
                    private double peakX = start.getX();
                    private double peakY = startY;
                    private double peakZ = start.getZ();
                    private int ticks = 0;
                    private int stalled = 0;

                    @Override
                    public void run() {
                        if (!player.isOnline() || player.isDead() || player.getWorld() != world || ++ticks > 40) {
                            cancel();
                            return;
                        }

                        Location loc = player.getLocation();
                        double y = loc.getY();

                        // Still going up? The first couple of ticks don't count, the launch may not have moved them yet.
                        if (y > lastY + 0.01) {
                            stalled = 0;
                            peakX = loc.getX();
                            peakY = y;
                            peakZ = loc.getZ();
                        } else if (ticks > 2) {
                            stalled++;
                        }
                        lastY = y;

                        // Two ticks without rising = the top of the jump (or a ceiling). Back on the ground = over.
                        if (stalled >= 2 || (ticks > 3 && player.isOnGround())) {
                            // Finish the zigzag with a last stroke in to the player at the top
                            sendDust(path.finish(peakX, peakY + BODY, peakZ), true);
                            cancel();
                            return;
                        }

                        sendDust(path.advance(loc.getX(), y + BODY, loc.getZ()), false);
                    }
                }.runTaskTimer(main, 1L, 1L);
            }
        };
    }

    /** How far above a player's feet the lightning is drawn (about their middle). */
    private static final double BODY = 0.9;

    /** Sends the lightning dust to nearby players, with a spark on the last point if asked. */
    private static void sendDust(List<Location> dots, boolean sparkAtEnd) {
        for (Location dot : dots)
            ParticleHelper.dust(dot, 255, 240, 90);

        if (sparkAtEnd && !dots.isEmpty())
            ParticleHelper.play(dots.get(dots.size() - 1), EnumParticle.FIREWORKS_SPARK, 0f, 0f, 0f, 0f, 1);
    }

    /**
     * The lightning of one jump, built up as the player rises. It starts a little to the player's left,
     * then each stroke sweeps across to the other side and a bit higher: left to right, right to left,
     * left to right, like a Z repeated up the jump.
     * <p>
     * Each call only returns the dust for strokes the player has climbed past since the last call, so
     * nothing is drawn twice and the total stays small. Holds nothing but a few numbers for one jump.
     * No world access, so it can be tried out on its own.
     */
    static final class LightningPath {
        /** Height climbed by each stroke. */
        private static final double STEP = 0.5;
        /** How far left/right of the player each bend swings. */
        private static final double SWEEP = 0.55;
        /** Dust is spaced at most this far apart along a stroke, close enough to read as a line. */
        private static final double SPACING = 0.3;

        private final World world;
        private final double leftX;
        private final double leftZ;
        private final Random random;
        private final double startY;
        private final List<Location> pending = new ArrayList<>();
        private Location lastBend;
        private int bends = 0;
        private double prevX;
        private double prevY;
        private double prevZ;

        /** (x, y, z) is where the jump starts, (leftX, leftZ) points to the player's left. */
        LightningPath(World world, double x, double y, double z, double leftX, double leftZ, Random random) {
            this.world = world;
            this.leftX = leftX;
            this.leftZ = leftZ;
            this.random = random;
            this.startY = y;
            this.prevX = x;
            this.prevY = y;
            this.prevZ = z;

            // The first bend is on the left
            lastBend = bend(0, x, z);
            pending.add(lastBend);
        }

        /** The player is now at (x, y, z): draws every stroke they have climbed past. */
        List<Location> advance(double x, double y, double z) {
            List<Location> dots = new ArrayList<>(pending);
            pending.clear();

            while (startY + (bends + 1) * STEP <= y) {
                bends++;
                // Where the player was when they passed this height
                double t = y > prevY ? (startY + bends * STEP - prevY) / (y - prevY) : 1.0;
                t = Math.max(0.0, Math.min(1.0, t));
                Location next = bend(bends, prevX + (x - prevX) * t, prevZ + (z - prevZ) * t);

                strokeTo(next, dots);
                lastBend = next;
            }

            prevX = x;
            prevY = y;
            prevZ = z;
            return dots;
        }

        /** The last stroke, from the latest bend in to the player at the top of the jump. The last point is the tip. */
        List<Location> finish(double x, double y, double z) {
            List<Location> dots = new ArrayList<>(pending);
            pending.clear();
            strokeTo(new Location(world, x, y, z), dots);
            return dots;
        }

        /** Even bends are on the left of the player, odd ones on the right, each a little different. */
        private Location bend(int index, double centerX, double centerZ) {
            double side = (index % 2 == 0 ? 1 : -1) * (SWEEP + (random.nextDouble() - 0.5) * 0.1);
            return new Location(world, centerX + leftX * side, startY + index * STEP, centerZ + leftZ * side);
        }

        /** Dust along the straight stroke from the last bend to {@code to}, not repeating the bend itself. */
        private void strokeTo(Location to, List<Location> dots) {
            double dx = to.getX() - lastBend.getX();
            double dy = to.getY() - lastBend.getY();
            double dz = to.getZ() - lastBend.getZ();
            int count = Math.max(1, (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) / SPACING));

            for (int i = 1; i <= count; i++) {
                double f = i / (double) count;
                dots.add(new Location(world, lastBend.getX() + dx * f, lastBend.getY() + dy * f, lastBend.getZ() + dz * f));
            }
        }
    }

    /** Base for double jump cosmetics from the Battle Pass: a PassCosmetic that can also be played. */
    private abstract static class PassDoubleJump extends PassCosmetic implements DoubleJumpAnimation {
        PassDoubleJump(Core main, String id, String displayName, Material icon, String... description) {
            super(main, CosmeticType.DOUBLE_JUMP, id, displayName, "&e" + displayName, icon, 0, description);
        }
    }

    private static PassDoubleJump snowPuff(Core main) {
        return new PassDoubleJump(main, "snow_puff", "Snow Puff", Material.SNOW_BALL,
                "&7A fluffy puff of snow", "&7bursts under your feet!") {
            public void play(Player player) {
                Location feet = player.getLocation();
                ParticleHelper.play(feet, EnumParticle.CLOUD, 0.25f, 0.05f, 0.25f, 0.02f, 12);
                ParticleHelper.play(feet, EnumParticle.SNOW_SHOVEL, 0.3f, 0.1f, 0.3f, 0.08f, 18);
            }
        };
    }

    private static PassDoubleJump snowflakeBurst(Core main) {
        return new PassDoubleJump(main, "snowflake_burst", "Snowflake Burst", Material.SNOW_BLOCK,
                "&7A ring of snowflakes and sparkles", "&7explodes out as you jump!") {
            public void play(Player player) {
                Location feet = player.getLocation().add(0, 0.2, 0);

                // Expanding ring of snowflakes
                int points = 14;
                for (int i = 0; i < points; i++) {
                    double angle = i * 2 * Math.PI / points;
                    Location point = feet.clone().add(Math.cos(angle) * 1.1, 0, Math.sin(angle) * 1.1);
                    ParticleHelper.play(point, EnumParticle.SNOW_SHOVEL, 0f, 0.05f, 0f, 0.03f, 2);
                }

                ParticleHelper.play(feet, EnumParticle.FIREWORKS_SPARK, 0.1f, 0.1f, 0.1f, 0.18f, 14);
                ParticleHelper.play(feet, EnumParticle.CLOUD, 0.2f, 0.05f, 0.2f, 0.03f, 8);
            }
        };
    }

    /**
     * Rudolph's double helix: a red strand and a gold one, half a turn apart, spiralling down from under the feet and
     * widening like an inverted funnel, with the occasional spark between them and a small gold ring at the bottom
     * (the shape is ReindeerLeapSpiral's). It is drawn a slice at a time rather than all at once, so it is the one effect
     * that isn't a single burst: one task that stops itself after 13 ticks and remembers only the spot the jump started
     * from. The funnel stays under that spot, so it never ends up above or in front of the player. No snow.
     */
    private static PassDoubleJump reindeerLeap(final Core main) {
        return new PassDoubleJump(main, "reindeer_leap", "Reindeer Leap", Material.REDSTONE,
                "&7A red and gold double helix swirls", "&7down beneath you as you leap!") {
            public void play(final Player player) {
                final Location anchor = player.getLocation();
                final Random random = new Random();

                drawReindeerLeap(anchor, 0, random); // the first slice is there at once
                new BukkitRunnable() {
                    int tick = 1;

                    @Override
                    public void run() {
                        if (tick >= ReindeerLeapSpiral.TOTAL_TICKS || !player.isOnline()) {
                            cancel();
                            return;
                        }
                        drawReindeerLeap(anchor, tick, random);
                        tick++;
                    }
                }.runTaskTimer(main, 1L, 1L);
            }
        };
    }

    /** One tick of the Reindeer Leap: a slice of the helix and maybe a spark, then the growing ring. */
    private static void drawReindeerLeap(Location anchor, int tick, Random random) {
        if (tick < ReindeerLeapSpiral.SPIRAL_TICKS) {
            for (double[] dot : ReindeerLeapSpiral.spiral(tick))
                ParticleHelper.dust(below(anchor, dot), (int) dot[3], (int) dot[4], (int) dot[5]);

            // An occasional spark between the strands. Speed 0, so it stays where it is and doesn't drift up
            if (random.nextInt(2) == 0) {
                double[] spark = ReindeerLeapSpiral.spark(tick, random.nextDouble());
                ParticleHelper.play(below(anchor, spark), EnumParticle.FIREWORKS_SPARK, 0f, 0f, 0f, 0f, 1);
            }
        } else {
            for (double[] dot : ReindeerLeapSpiral.ring(tick - ReindeerLeapSpiral.SPIRAL_TICKS))
                ParticleHelper.dust(below(anchor, dot), (int) dot[3], (int) dot[4], (int) dot[5]);
        }
    }

    /** A point of the shape (x, y, z from the feet) in the world. */
    private static Location below(Location anchor, double[] offset) {
        return new Location(anchor.getWorld(), anchor.getX() + offset[0], anchor.getY() + offset[1],
                anchor.getZ() + offset[2]);
    }
}
