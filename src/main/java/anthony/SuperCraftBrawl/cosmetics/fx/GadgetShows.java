package anthony.SuperCraftBrawl.cosmetics.fx;

import net.minecraft.server.v1_8_R3.EnumParticle;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * What the lobby gadgets look like when used. Each is bounded and cleans up after itself (see
 * {@link ShowRunner}); none of them touches a block or hurts anyone.
 */
public final class GadgetShows {

    private GadgetShows() {
    }

    // ---------------------------------------------------------------- Party Popper

    /** Confetti pops out in front of the player in a spray, and falls in an arc. */
    public static Show partyPopper(final Location eye, final Vector direction) {
        return new Show() {
            private final Random random = new Random();
            private final List<double[]> pieces = new ArrayList<>(); // x, y, z, vx, vy, vz, age, color

            @Override
            public boolean tick(int t, FxStage s) {
                if (t == 1) {
                    double x = eye.getX() + direction.getX() * 0.7;
                    double y = eye.getY() + direction.getY() * 0.7 - 0.2;
                    double z = eye.getZ() + direction.getZ() * 0.7;
                    for (int i = 0; i < 14; i++) {
                        double speed = 0.35 + random.nextDouble() * 0.3;
                        pieces.add(new double[]{x, y, z,
                                direction.getX() * speed + (random.nextDouble() - 0.5) * 0.45,
                                direction.getY() * speed + (random.nextDouble() - 0.5) * 0.45 + 0.05,
                                direction.getZ() * speed + (random.nextDouble() - 0.5) * 0.45,
                                0, random.nextInt(Colors.CONFETTI.length)});
                    }
                    s.sound(x, y, z, Sound.FIREWORK_BLAST, 0.8f, 1.5f);
                    s.sound(x, y, z, Sound.CHICKEN_EGG_POP, 1f, 1.2f);
                    s.particle(EnumParticle.FIREWORKS_SPARK, x, y, z, 0.1f, 0.1f, 0.1f, 0.1f, 6);
                }

                for (Iterator<double[]> it = pieces.iterator(); it.hasNext(); ) {
                    double[] p = it.next();
                    p[6]++;
                    p[0] += p[3];
                    p[1] += p[4];
                    p[2] += p[5];
                    p[4] -= 0.035;
                    p[3] *= 0.96;
                    p[5] *= 0.96;

                    if (p[6] % 3 == 0) {
                        int[] c = Colors.CONFETTI[(int) p[7]];
                        s.dust(p[0], p[1], p[2], c[0], c[1], c[2]);
                    }
                    if (p[6] > 24)
                        it.remove();
                }
                return t > 1 && pieces.isEmpty();
            }
        };
    }

    // ---------------------------------------------------------------- Rainbow Wand

    /** A streak of rainbow-colored light shoots out in the direction the player is looking, stopping at the first wall. */
    public static Show rainbowBeam(final Location eye, final Vector direction) {
        return new Show() {
            private double head = 1.0; // how far along the beam the front is
            private boolean blocked = false;

            @Override
            public boolean tick(int t, FxStage s) {
                if (t == 1)
                    s.sound(eye.getX(), eye.getY(), eye.getZ(), Sound.FIREWORK_TWINKLE, 0.7f, 1.4f);

                if (!blocked) {
                    // The front moves two blocks a tick, leaving a trail of colors behind it
                    for (int i = 0; i < 5 && !blocked; i++) {
                        double d = head + i * 0.4;
                        double x = eye.getX() + direction.getX() * d;
                        double y = eye.getY() + direction.getY() * d - 0.15;
                        double z = eye.getZ() + direction.getZ() * d;

                        if (s.world().getBlockAt((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)).getType().isSolid()) {
                            blocked = true;
                            s.particle(EnumParticle.FIREWORKS_SPARK, x - direction.getX() * 0.4, y - direction.getY() * 0.4,
                                    z - direction.getZ() * 0.4, 0.15f, 0.15f, 0.15f, 0.08f, 6);
                            break;
                        }

                        int[] c = Colors.hsb(d * 0.1 + t * 0.08, 0.9, 1.0);
                        s.dust(x, y, z, c[0], c[1], c[2]);
                    }
                    head += 2.0;
                }
                return head > 14 || blocked;
            }
        };
    }

    // ---------------------------------------------------------------- Bubble Wand

    /** Six bubbles are blown out one after another and drift away, wobbling upwards, then pop. */
    public static Show bubbles(final Location eye, final Vector direction) {
        return new Show() {
            private final Random random = new Random();
            private final List<Bubble> bubbles = new ArrayList<>();
            private int blown = 0;

            class Bubble {
                FxStage.Prop prop;
                double x, y, z, vx, vy, vz, wobble;
                int age, life;
            }

            @Override
            public boolean tick(int t, FxStage s) {
                // One bubble every two ticks
                if (blown < 6 && t % 2 == 1) {
                    Bubble b = new Bubble();
                    b.x = eye.getX() + direction.getX() * 0.8;
                    b.y = eye.getY() + direction.getY() * 0.8 - 0.2;
                    b.z = eye.getZ() + direction.getZ() * 0.8;
                    b.vx = direction.getX() * 0.10 + (random.nextDouble() - 0.5) * 0.07;
                    b.vy = direction.getY() * 0.10 + 0.025 + (random.nextDouble() - 0.5) * 0.03;
                    b.vz = direction.getZ() * 0.10 + (random.nextDouble() - 0.5) * 0.07;
                    b.wobble = random.nextDouble() * 6;
                    b.life = 40 + random.nextInt(20);
                    b.prop = s.prop(new ItemStack(Material.SNOW_BALL), false, b.x, b.y, b.z);
                    bubbles.add(b);
                    blown++;
                    s.sound(b.x, b.y, b.z, Sound.SLIME_WALK, 0.6f, 1.6f);
                }

                for (Iterator<Bubble> it = bubbles.iterator(); it.hasNext(); ) {
                    Bubble b = it.next();
                    b.age++;
                    b.x += b.vx + Math.sin(b.age * 0.25 + b.wobble) * 0.02;
                    b.y += b.vy;
                    b.z += b.vz + Math.cos(b.age * 0.25 + b.wobble) * 0.02;
                    b.prop.moveTo(b.x, b.y, b.z);

                    if (b.age >= b.life) {
                        s.particle(EnumParticle.SNOWBALL, b.x, b.y, b.z, 0.15f, 0.15f, 0.15f, 0.03f, 6);
                        s.sound(b.x, b.y, b.z, Sound.SLIME_WALK2, 0.5f, 1.8f);
                        b.prop.remove();
                        it.remove();
                    }
                }
                return blown >= 6 && bubbles.isEmpty();
            }
        };
    }

    // ---------------------------------------------------------------- Disco Ball

    /** Bright stained glass colors for the little lights: red, orange, yellow, lime, light blue, blue, purple, magenta, pink. */
    private static final short[] LIGHT_COLORS = {14, 1, 4, 5, 3, 11, 10, 2, 6};

    /**
     * A disco ball hangs in the air above where the player stood for ten seconds, and throws a party:
     * a fan of colored beams sweeps the floor, the ball flashes white and gold on every beat while four
     * little colored lights orbit it, colored spots flicker on the floor, a ring spreads out with every
     * beat, and notes float up. Halfway through it drops: the beams speed up and there is a big burst of
     * rings and confetti, then a flourish at the end.
     *
     * @param whenOver called when it ends, however it ends
     */
    public static Show discoBall(final double x, final double y, final double z, final double floorY,
                                 final Runnable whenOver) {
        return new Show() {
            private static final int DROP = 100;
            private static final int LENGTH = 200;

            private final double[] melody = {0.9, 1.12, 1.34, 1.5, 1.34, 1.12};
            private final Random random = new Random();
            private final FxStage.Prop[] lights = new FxStage.Prop[4];
            private FxStage.Prop ball;
            private double spin = 0;
            private int beats = 0;

            @Override
            public boolean tick(int t, FxStage s) {
                if (ball == null) {
                    ball = s.prop(new ItemStack(Material.SEA_LANTERN), true, x, y, z);
                    for (int k = 0; k < lights.length; k++)
                        lights[k] = s.prop(new ItemStack(Material.STAINED_GLASS, 1, LIGHT_COLORS[k]), false, x + 1.1, y, z);
                    s.sound(x, y, z, Sound.LEVEL_UP, 0.9f, 1.5f);
                    s.sound(x, y, z, Sound.FIREWORK_LARGE_BLAST, 0.8f, 1.2f);
                    s.particle(EnumParticle.FIREWORKS_SPARK, x, y, z, 0.3f, 0.3f, 0.3f, 0.3f, 20);
                }

                double speed = t >= DROP ? 1.6 : 1.0; // everything speeds up after the drop

                // The ball spins and the little lights orbit it
                spin += 0.3;
                ball.moveTo(x, y + 0.08 * Math.sin(t * 0.2), z);
                ball.spin(spin);
                for (int k = 0; k < lights.length; k++) {
                    double angle = t * 0.18 * speed + k * Math.PI / 2;
                    lights[k].moveTo(x + Math.cos(angle) * 1.1, y + 0.25 * Math.sin(t * 0.25 + k), z + Math.sin(angle) * 1.1);
                    lights[k].spin(spin);
                }

                // Every beat (twice a second): the ball flashes, the lights change color, a ring goes out
                if (t % 10 == 0) {
                    beats++;
                    ball.setItem(new ItemStack(beats % 2 == 0 ? Material.SEA_LANTERN : Material.GLOWSTONE));
                    for (FxStage.Prop light : lights)
                        light.setItem(new ItemStack(Material.STAINED_GLASS, 1, LIGHT_COLORS[random.nextInt(LIGHT_COLORS.length)]));

                    s.sound(x, y, z, Sound.NOTE_BASS_DRUM, 1f, 0.8f);
                    s.particle(EnumParticle.FIREWORKS_SPARK, x, y, z, 0.25f, 0.25f, 0.25f, 0.2f, 12);
                }
                if (t % 10 == 5)
                    s.sound(x, y, z, Sound.NOTE_STICKS, 0.8f, 1.2f);
                if (t % 20 == 10)
                    s.sound(x, y, z, Sound.NOTE_BASS_GUITAR, 0.9f, beats % 4 < 2 ? 0.6f : 0.8f);
                if (t % 20 == 0)
                    s.sound(x, y, z, Sound.NOTE_PLING, 0.8f, (float) melody[(t / 20) % melody.length]);

                // A ring of light spreads across the floor after each beat
                if (t % 10 == 1 || t % 10 == 3 || t % 10 == 5) {
                    double radius = 0.8 + (t % 10) * 0.7;
                    int[] c = Colors.hsb(beats * 0.17, 0.9, 1.0);
                    for (int i = 0; i < 12; i++) {
                        double a = i * 2 * Math.PI / 12;
                        s.dust(x + Math.cos(a) * radius, floorY + 0.1, z + Math.sin(a) * radius, c[0], c[1], c[2]);
                    }
                }

                // Four beams sweep the room: dense, so they read as solid light, with a bright spot where they land
                if (t % 3 == 0) {
                    for (int beam = 0; beam < 4; beam++) {
                        double angle = t * 0.09 * speed * (beam % 2 == 0 ? 1 : -1) + beam * Math.PI / 2;
                        double reach = 4.6 + 0.4 * Math.sin(t * 0.07 + beam);
                        double endX = x + Math.cos(angle) * reach;
                        double endZ = z + Math.sin(angle) * reach;
                        int[] c = Colors.hsb(t * 0.02 * speed + beam * 0.25, 0.9, 1.0);

                        for (int i = 1; i <= 9; i++) {
                            double f = i / 9.0;
                            s.dust(x + (endX - x) * f, y + (floorY + 0.1 - y) * f, z + (endZ - z) * f, c[0], c[1], c[2]);
                        }
                        s.particle(EnumParticle.FIREWORKS_SPARK, endX, floorY + 0.2, endZ, 0.1f, 0.05f, 0.1f, 0.02f, 1);
                    }
                }

                // Colored spots flicker all over the dance floor
                if (t % 5 == 0) {
                    for (int i = 0; i < 10; i++) {
                        double a = random.nextDouble() * 2 * Math.PI;
                        double r = Math.sqrt(random.nextDouble()) * 4.2;
                        int[] c = Colors.hsb(random.nextDouble(), 0.9, 1.0);
                        s.dust(x + Math.cos(a) * r, floorY + 0.1, z + Math.sin(a) * r, c[0], c[1], c[2]);
                    }
                }

                // Colored notes float up from the ball (a note's color is its pitch, 0 to 24)
                if (t % 4 == 0)
                    s.particle(EnumParticle.NOTE, x + (random.nextDouble() - 0.5) * 0.8, y + 0.7, z + (random.nextDouble() - 0.5) * 0.8,
                            random.nextInt(25) / 24f, 0f, 0f, 1f, 0);

                if (t == DROP)
                    drop(s);
                if (t == LENGTH) {
                    s.sound(x, y, z, Sound.FIREWORK_LARGE_BLAST, 1f, 1.1f);
                    s.sound(x, y, z, Sound.LEVEL_UP, 1f, 1.3f);
                    s.particle(EnumParticle.FIREWORKS_SPARK, x, y, z, 0.3f, 0.3f, 0.3f, 0.5f, 40);
                }
                return t >= LENGTH;
            }

            /** The beat drops: a burst of sparks, a volley of rings across the floor, and confetti. */
            private void drop(FxStage s) {
                s.sound(x, y, z, Sound.FIREWORK_LARGE_BLAST, 1f, 0.9f);
                s.sound(x, y, z, Sound.ENDERDRAGON_WINGS, 0.7f, 1.4f);
                s.particle(EnumParticle.FIREWORKS_SPARK, x, y, z, 0.3f, 0.3f, 0.3f, 0.5f, 40);

                for (int ring = 0; ring < 4; ring++) {
                    double radius = 1.0 + ring * 1.2;
                    int[] c = Colors.hsb(ring * 0.2, 0.9, 1.0);
                    for (int i = 0; i < 16; i++) {
                        double a = i * 2 * Math.PI / 16;
                        s.dust(x + Math.cos(a) * radius, floorY + 0.1, z + Math.sin(a) * radius, c[0], c[1], c[2]);
                    }
                }
                for (int i = 0; i < 16; i++) {
                    int[] c = Colors.CONFETTI[random.nextInt(Colors.CONFETTI.length)];
                    s.dust(x + (random.nextDouble() - 0.5) * 5, floorY + 0.5 + random.nextDouble() * 3, z + (random.nextDouble() - 0.5) * 5,
                            c[0], c[1], c[2]);
                }
            }

            @Override
            public void end(FxStage s) {
                if (whenOver != null)
                    whenOver.run();
            }
        };
    }
}
