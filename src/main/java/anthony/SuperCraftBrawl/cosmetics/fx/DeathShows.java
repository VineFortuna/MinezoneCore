package anthony.SuperCraftBrawl.cosmetics.fx;

import net.minecraft.server.v1_8_R3.EnumParticle;
import org.bukkit.Material;
import org.bukkit.Sound;

import java.util.Random;

/**
 * Death effects that draw their own animation where a player was eliminated. They are particles and
 * sounds only (no fireworks and nothing that looks like an explosion), so in the middle of a fight they
 * read as "someone fell" and never as an attack.
 */
public final class DeathShows {

    private DeathShows() {
    }

    /** A pale wisp winds up and away from where the player fell. */
    public static Show soulEscape(final double x, final double y, final double z) {
        return new Show() {
            @Override
            public boolean tick(int t, FxStage s) {
                if (t == 1)
                    s.sound(x, y + 1, z, Sound.GHAST_MOAN, 0.35f, 1.7f);

                double radius = 0.1 + 0.45 * (1.0 - Math.min(1.0, t / 40.0));
                double height = y + 0.9 + t * 0.07;
                for (int k = 0; k < 2; k++) {
                    double a = t * 0.5 + k * Math.PI;
                    s.dust(x + Math.cos(a) * radius, height, z + Math.sin(a) * radius, k == 0 ? 235 : 190, k == 0 ? 235 : 190, k == 0 ? 255 : 230);
                }
                if (t % 3 == 0)
                    s.particle(EnumParticle.CLOUD, x, height, z, 0.1f, 0.1f, 0.1f, 0.01f, 1);
                return t >= 32;
            }
        };
    }

    /** A ninja smoke bomb: a puff of smoke and a fizz. */
    public static Show smokeBomb(final double x, final double y, final double z) {
        return new Show() {
            @Override
            public boolean tick(int t, FxStage s) {
                if (t == 1) {
                    s.sound(x, y + 1, z, Sound.FIZZ, 1f, 0.8f);
                    s.particle(EnumParticle.SMOKE_LARGE, x, y + 1, z, 0.5f, 0.5f, 0.5f, 0.02f, 14);
                    s.particle(EnumParticle.CLOUD, x, y + 1, z, 0.4f, 0.4f, 0.4f, 0.03f, 12);
                }
                if (t == 3)
                    s.particle(EnumParticle.SMOKE_LARGE, x, y + 1.3, z, 0.4f, 0.4f, 0.4f, 0.02f, 8);
                return t >= 4;
            }
        };
    }

    /** Hearts float up, then the heart breaks into red shards. */
    public static Show brokenHeart(final double x, final double y, final double z) {
        return new Show() {
            @Override
            public boolean tick(int t, FxStage s) {
                if (t == 1)
                    s.particle(EnumParticle.HEART, x, y + 1.6, z, 0.3f, 0.1f, 0.3f, 0f, 3);
                if (t == 8) {
                    s.sound(x, y + 1.5, z, Sound.GLASS, 0.8f, 1.5f);
                    s.blockCrack(Material.REDSTONE_BLOCK, x, y + 1.6, z, 0.25f, 0.2f, 0.25f, 0.15f, 16);
                }
                return t >= 10;
            }
        };
    }

    /** Glass shards fly out with the sound of glass breaking. */
    public static Show glassShatter(final double x, final double y, final double z) {
        return new Show() {
            @Override
            public boolean tick(int t, FxStage s) {
                if (t == 1) {
                    s.sound(x, y + 1, z, Sound.GLASS, 1f, 1f);
                    s.blockCrack(Material.GLASS, x, y + 1, z, 0.3f, 0.5f, 0.3f, 0.25f, 35);
                }
                if (t == 2)
                    s.blockCrack(Material.ICE, x, y + 1, z, 0.3f, 0.4f, 0.3f, 0.2f, 15);
                return t >= 3;
            }
        };
    }

    /** A pop of confetti where the player fell. */
    public static Show confettiPop(final double x, final double y, final double z) {
        return new Show() {
            private final Random random = new Random();

            @Override
            public boolean tick(int t, FxStage s) {
                if (t == 1) {
                    s.sound(x, y + 1, z, Sound.CHICKEN_EGG_POP, 1f, 1.4f);
                    for (int i = 0; i < 18; i++) {
                        int[] c = Colors.CONFETTI[random.nextInt(Colors.CONFETTI.length)];
                        s.dust(x + (random.nextDouble() - 0.5) * 1.6, y + 0.6 + random.nextDouble() * 1.2,
                                z + (random.nextDouble() - 0.5) * 1.6, c[0], c[1], c[2]);
                    }
                    s.particle(EnumParticle.FIREWORKS_SPARK, x, y + 1.2, z, 0.2f, 0.2f, 0.2f, 0.12f, 8);
                }
                return t >= 2;
            }
        };
    }

    /** The player vanishes in a swirl of purple portal particles, like an enderman teleporting. */
    public static Show enderVanish(final double x, final double y, final double z) {
        return new Show() {
            @Override
            public boolean tick(int t, FxStage s) {
                if (t == 1) {
                    s.sound(x, y + 1, z, Sound.ENDERMAN_TELEPORT, 1f, 1.2f);
                    s.particle(EnumParticle.PORTAL, x, y + 1, z, 0.4f, 0.8f, 0.4f, 1.0f, 50);
                }
                if (t == 4)
                    s.particle(EnumParticle.PORTAL, x, y + 1, z, 0.3f, 0.6f, 0.3f, 0.6f, 20);
                return t >= 5;
            }
        };
    }
}
