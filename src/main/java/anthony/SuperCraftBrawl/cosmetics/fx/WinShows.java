package anthony.SuperCraftBrawl.cosmetics.fx;

import net.minecraft.server.v1_8_R3.EnumParticle;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/**
 * The win effects that are won from MysteryChests. Each plays around the winner for a few seconds after
 * the game ends. Everything is bounded (a fixed number of ticks, and cut short if the winner leaves),
 * and every floating item and weather change is undone when it ends.
 */
public final class WinShows {

    private WinShows() {
    }

    /** What the game needs to start a win effect: the show, the longest it may run, and fireworks to go with it (or null). */
    public static final class Choice {
        public final Show show;
        public final int maxTicks;
        public final Color[] fireworks;

        Choice(Show show, int maxTicks, Color[] fireworks) {
            this.show = show;
            this.maxTicks = maxTicks;
            this.fireworks = fireworks;
        }
    }

    private static final Color[] FIRE_PALETTE = {Color.fromRGB(255, 120, 20), Color.fromRGB(255, 60, 20), Color.fromRGB(255, 220, 60)};
    private static final Color[] GOLD_PALETTE = {Color.fromRGB(255, 200, 40), Color.fromRGB(255, 255, 255), Color.fromRGB(255, 160, 20)};
    private static final Color[] RAINBOW_PALETTE = {Color.fromRGB(255, 70, 70), Color.fromRGB(255, 200, 60), Color.fromRGB(80, 220, 100),
            Color.fromRGB(80, 160, 255), Color.fromRGB(190, 100, 255)};

    /** The win effect with this cosmetic id, or null if it isn't one of these. */
    public static Choice create(String id, Player winner) {
        Location at = winner.getLocation();
        switch (id) {
            case "meteor_shower":
                return new Choice(new MeteorShower(at), 260, FIRE_PALETTE);
            case "lightning_storm":
                return new Choice(new LightningStorm(at), 240, null);
            case "aurora":
                return new Choice(new Aurora(at), 260, null);
            case "crowned_champion":
                return new Choice(new CrownedChampion(() -> winner.getLocation()), 240, GOLD_PALETTE);
            case "black_hole":
                return new Choice(new BlackHole(at), 200, null);
            case "confetti_cannons":
                return new Choice(new ConfettiCannons(at), 230, RAINBOW_PALETTE);
            default:
                return null;
        }
    }

    /** The top of the ground at this spot, looking down from startY. */
    static double groundY(World world, double x, double startY, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int y = (int) Math.min(250, Math.max(2, startY));
        while (y > 1 && !world.getBlockAt(bx, y, bz).getType().isSolid())
            y--;
        return y + 1.0;
    }

    // ---------------------------------------------------------------- Meteor Shower

    /** Flaming rocks streak down from the sky and crash around the winner in showers of sparks and rock. */
    static final class MeteorShower implements Show {
        private static final int FLIGHT = 22;

        private final double cx, cy, cz;
        private final Random random = new Random();
        private final List<Meteor> meteors = new ArrayList<>();

        private static final class Meteor {
            FxStage.Prop prop;
            double x, y, z, vx, vy, vz, tx, ty, tz;
            int age;
        }

        MeteorShower(Location at) {
            this.cx = at.getX();
            this.cy = at.getY();
            this.cz = at.getZ();
        }

        @Override
        public boolean tick(int t, FxStage s) {
            if (t % 16 == 1 && t <= 200)
                launch(s);

            for (Iterator<Meteor> it = meteors.iterator(); it.hasNext(); ) {
                Meteor m = it.next();
                m.age++;
                m.x += m.vx;
                m.y += m.vy;
                m.z += m.vz;
                m.prop.moveTo(m.x, m.y, m.z);
                m.prop.spin(m.age * 0.35);

                s.particle(EnumParticle.FLAME, m.x, m.y, m.z, 0.12f, 0.12f, 0.12f, 0.02f, 3);
                s.particle(EnumParticle.SMOKE_NORMAL, m.x, m.y + 0.2, m.z, 0.1f, 0.1f, 0.1f, 0.01f, 1);

                if (m.age >= FLIGHT) {
                    impact(m, s);
                    m.prop.remove();
                    it.remove();
                }
            }
            return t > 200 && meteors.isEmpty();
        }

        private void launch(FxStage s) {
            Meteor m = new Meteor();
            m.tx = cx + (random.nextDouble() - 0.5) * 16;
            m.tz = cz + (random.nextDouble() - 0.5) * 16;
            m.ty = groundY(s.world(), m.tx, cy + 6, m.tz) + 1.0;

            double dir = random.nextDouble() * 2 * Math.PI;
            m.x = m.tx + Math.cos(dir) * 10;
            m.y = m.ty + 26;
            m.z = m.tz + Math.sin(dir) * 10;
            m.vx = (m.tx - m.x) / FLIGHT;
            m.vy = (m.ty - m.y) / FLIGHT;
            m.vz = (m.tz - m.z) / FLIGHT;

            m.prop = s.prop(new ItemStack(Material.NETHERRACK), true, m.x, m.y, m.z);
            meteors.add(m);
            s.sound(m.x, m.y, m.z, Sound.GHAST_FIREBALL, 0.6f, 0.8f);
        }

        private void impact(Meteor m, FxStage s) {
            s.particle(EnumParticle.FLAME, m.tx, m.ty, m.tz, 0.4f, 0.3f, 0.4f, 0.12f, 25);
            s.particle(EnumParticle.LAVA, m.tx, m.ty, m.tz, 0.4f, 0.2f, 0.4f, 0f, 6);
            s.particle(EnumParticle.SMOKE_LARGE, m.tx, m.ty + 0.3, m.tz, 0.3f, 0.3f, 0.3f, 0.02f, 4);
            s.blockCrack(Material.NETHERRACK, m.tx, m.ty, m.tz, 0.3f, 0.2f, 0.3f, 0.25f, 14);
            for (int i = 0; i < 12; i++) {
                double a = i * 2 * Math.PI / 12;
                s.dust(m.tx + Math.cos(a), m.ty - 0.8, m.tz + Math.sin(a), 255, 140, 30);
            }
            s.sound(m.tx, m.ty, m.tz, Sound.EXPLODE, 0.5f, 1.4f);
            s.sound(m.tx, m.ty, m.tz, Sound.FIRE_IGNITE, 0.8f, 0.8f);
        }
    }

    // ---------------------------------------------------------------- Lightning Storm

    /** A thunderstorm: it rains, and lightning strikes all around the winner (the flashes hurt nobody and burn nothing). */
    static final class LightningStorm implements Show {
        private final double cx, cy, cz;
        private final Random random = new Random();

        LightningStorm(Location at) {
            this.cx = at.getX();
            this.cy = at.getY();
            this.cz = at.getZ();
        }

        @Override
        public boolean tick(int t, FxStage s) {
            if (t == 1) {
                s.world().setStorm(true);
                s.world().setThundering(true);
            }

            if (t % 26 == 6 && t <= 200) {
                double angle = random.nextDouble() * 2 * Math.PI;
                double distance = 3 + random.nextDouble() * 6;
                double x = cx + Math.cos(angle) * distance;
                double z = cz + Math.sin(angle) * distance;
                double y = groundY(s.world(), x, cy + 6, z);

                s.lightning(x, y, z);
                s.particle(EnumParticle.FIREWORKS_SPARK, x, y + 0.5, z, 0.3f, 0.5f, 0.3f, 0.2f, 14);
                for (int i = 0; i < 10; i++) {
                    double a = i * 2 * Math.PI / 10;
                    s.dust(x + Math.cos(a) * 1.4, y + 0.1, z + Math.sin(a) * 1.4, 255, 255, 190);
                }
            }
            return t >= 220;
        }

        @Override
        public void end(FxStage s) {
            s.world().setStorm(false);
            s.world().setThundering(false);
        }
    }

    // ---------------------------------------------------------------- Aurora

    /** Two shimmering curtains of green, cyan and purple light rippling across the sky above the winner. */
    static final class Aurora implements Show {
        private static final double[] CHIME = {1.0, 1.122, 1.335, 1.498, 1.682}; // a pentatonic scale

        private final double cx, cy, cz;
        private final Random random = new Random();

        Aurora(Location at) {
            this.cx = at.getX();
            this.cy = at.getY();
            this.cz = at.getZ();
        }

        @Override
        public boolean tick(int t, FxStage s) {
            for (int band = 0; band < 2; band++) {
                for (int i = 0; i < 4; i++) {
                    double u = random.nextDouble(); // where along the curtain
                    double x = cx + (u - 0.5) * 34 + band * 3;
                    double wave = Math.sin(u * 7.0 + t * 0.05 + band * 1.7);
                    double y = cy + 19 + band * 3 + wave * 2.5 + random.nextDouble() * 3.0;
                    double z = cz + (band == 0 ? -7 : 7) + Math.sin(u * 4.0 + t * 0.03) * 3.0 + (random.nextDouble() - 0.5) * 1.5;

                    // Green on one side, through cyan and blue, to purple on the other, drifting slowly
                    double shade = (u + 0.15 * Math.sin(t * 0.02) + 1.0) % 1.0;
                    int[] c = Colors.hsb(0.33 + 0.47 * shade, 0.75, 1.0);
                    s.dust(x, y, z, c[0], c[1], c[2]);
                }
            }

            if (t % 40 == 1)
                s.sound(cx, cy + 2, cz, Sound.NOTE_PLING, 0.5f, (float) CHIME[(t / 40) % CHIME.length]);
            return t >= 240;
        }
    }

    // ---------------------------------------------------------------- Crowned Champion

    /** A golden crown floats and turns above the winner's head, trailing gold sparkles. */
    static final class CrownedChampion implements Show {
        private final Supplier<Location> where;
        private FxStage.Prop crown;
        private double spin = 0;

        CrownedChampion(Supplier<Location> where) {
            this.where = where;
        }

        @Override
        public boolean tick(int t, FxStage s) {
            Location at = where.get();

            if (crown == null) {
                crown = s.prop(new ItemStack(Material.GOLD_HELMET), false, at.getX(), at.getY() + 2.55, at.getZ());
                s.sound(at.getX(), at.getY() + 2, at.getZ(), Sound.LEVEL_UP, 1f, 1.2f);
            }

            spin += 0.12;
            crown.moveTo(at.getX(), at.getY() + 2.55 + 0.08 * Math.sin(t * 0.15), at.getZ());
            crown.spin(spin);

            if (t % 3 == 0) {
                for (int k = 0; k < 2; k++) {
                    double a = t * 0.4 + k * Math.PI;
                    s.dust(at.getX() + Math.cos(a) * 0.55, at.getY() + 2.2 + 0.2 * Math.sin(t * 0.2 + k),
                            at.getZ() + Math.sin(a) * 0.55, 255, 200, 40);
                }
            }
            if (t % 12 == 0)
                s.particle(EnumParticle.FIREWORKS_SPARK, at.getX(), at.getY() + 2.7, at.getZ(), 0.3f, 0.2f, 0.3f, 0.03f, 3);
            return t >= 230;
        }
    }

    // ---------------------------------------------------------------- Black Hole

    /** Purple light spirals in towards a point above the winner like water down a drain, then bursts back out. Twice. */
    static final class BlackHole implements Show {
        private static final int CYCLE = 80;
        private static final int SPIRAL = 60;

        private final double cx, cy, cz;

        BlackHole(Location at) {
            this.cx = at.getX();
            this.cy = at.getY() + 1.3;
            this.cz = at.getZ();
        }

        @Override
        public boolean tick(int t, FxStage s) {
            int phase = (t - 1) % CYCLE;

            if (phase < SPIRAL) {
                double p = phase / (double) SPIRAL;
                double radius = 0.4 + 5.2 * Math.pow(1 - p, 1.4);

                for (int arm = 0; arm < 3; arm++) {
                    double angle = phase * 0.45 + arm * 2 * Math.PI / 3 + (1 - p) * 2.5;
                    double y = cy + Math.sin(phase * 0.12 + arm * 2) * 0.7 * (radius / 5.6);
                    s.dust(cx + Math.cos(angle) * radius, y, cz + Math.sin(angle) * radius, 150, 50, 255);
                }
                if (phase % 3 == 0)
                    s.particle(EnumParticle.PORTAL, cx, cy, cz, 0.3f, 0.3f, 0.3f, 0.5f, 6);
                if (phase % 4 == 0)
                    s.particle(EnumParticle.SMOKE_LARGE, cx, cy, cz, 0.15f, 0.15f, 0.15f, 0.01f, 1);
                if (phase % 12 == 0)
                    s.sound(cx, cy, cz, Sound.NOTE_BASS_DRUM, 0.8f, (float) (0.5 + 0.5 * p)); // a heartbeat that speeds up in pitch
            } else {
                int since = phase - SPIRAL;
                if (since == 0) {
                    s.sound(cx, cy, cz, Sound.FIREWORK_LARGE_BLAST, 1f, 0.6f);
                    s.sound(cx, cy, cz, Sound.ENDERMAN_TELEPORT, 0.8f, 0.5f);
                    s.particle(EnumParticle.FIREWORKS_SPARK, cx, cy, cz, 0.2f, 0.2f, 0.2f, 0.6f, 45);
                }
                if (since % 3 == 0 && since <= 12) {
                    double radius = 0.6 + since * 0.55;
                    for (int i = 0; i < 18; i++) {
                        double a = i * 2 * Math.PI / 18;
                        s.dust(cx + Math.cos(a) * radius, cy, cz + Math.sin(a) * radius, 230, 200, 255);
                    }
                }
            }
            return t >= CYCLE * 2;
        }
    }

    // ---------------------------------------------------------------- Confetti Cannons

    /** Four cannons around the winner take turns firing arcs of colorful confetti in towards them. */
    static final class ConfettiCannons implements Show {
        private final double cx, cz;
        private final double[][] cannons = new double[4][3]; // x, ground y, z
        private final Random random = new Random();
        private final List<Piece> pieces = new ArrayList<>();
        private final double groundHint;

        private static final class Piece {
            double x, y, z, vx, vy, vz;
            int[] color;
            int age;
        }

        ConfettiCannons(Location at) {
            this.cx = at.getX();
            this.cz = at.getZ();
            this.groundHint = at.getY();
            double[][] offsets = {{3.5, 3.5}, {-3.5, 3.5}, {-3.5, -3.5}, {3.5, -3.5}};
            for (int i = 0; i < 4; i++) {
                cannons[i][0] = cx + offsets[i][0];
                cannons[i][2] = cz + offsets[i][1];
            }
        }

        @Override
        public boolean tick(int t, FxStage s) {
            if (t == 1) {
                for (double[] cannon : cannons)
                    cannon[1] = groundY(s.world(), cannon[0], groundHint + 4, cannon[2]);
            }

            if (t % 6 == 1 && t <= 180)
                fire(cannons[(t / 6) % 4], s);

            for (Iterator<Piece> it = pieces.iterator(); it.hasNext(); ) {
                Piece p = it.next();
                p.age++;
                p.x += p.vx;
                p.y += p.vy;
                p.z += p.vz;
                p.vy -= 0.045;
                p.vx *= 0.97;
                p.vz *= 0.97;

                if (p.age % 3 == 0)
                    s.dust(p.x, p.y, p.z, p.color[0], p.color[1], p.color[2]);
                if (p.age > 20)
                    it.remove();
            }
            return t > 180 && pieces.isEmpty();
        }

        private void fire(double[] cannon, FxStage s) {
            double toX = cx - cannon[0];
            double toZ = cz - cannon[2];
            double length = Math.max(0.001, Math.sqrt(toX * toX + toZ * toZ));

            for (int i = 0; i < 6; i++) {
                Piece p = new Piece();
                p.x = cannon[0];
                p.y = cannon[1] + 0.4;
                p.z = cannon[2];
                double speed = 0.10 + random.nextDouble() * 0.12;
                p.vx = toX / length * speed + (random.nextDouble() - 0.5) * 0.12;
                p.vz = toZ / length * speed + (random.nextDouble() - 0.5) * 0.12;
                p.vy = 0.55 + random.nextDouble() * 0.25;
                p.color = Colors.CONFETTI[random.nextInt(Colors.CONFETTI.length)];
                pieces.add(p);
            }

            s.particle(EnumParticle.SMOKE_NORMAL, cannon[0], cannon[1] + 0.3, cannon[2], 0.1f, 0.1f, 0.1f, 0.02f, 3);
            s.sound(cannon[0], cannon[1], cannon[2], Sound.FIREWORK_BLAST, 0.5f, 1.4f);
        }
    }
}
