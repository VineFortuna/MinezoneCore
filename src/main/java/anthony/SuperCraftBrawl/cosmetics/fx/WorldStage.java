package anthony.SuperCraftBrawl.cosmetics.fx;

import anthony.SuperCraftBrawl.cosmetics.ParticleHelper;
import net.minecraft.server.v1_8_R3.EnumParticle;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.EulerAngle;

import java.util.ArrayList;
import java.util.List;

/** The real stage: draws into a world, and keeps track of every floating item so {@link #close()} removes them all. */
public final class WorldStage implements FxStage {

    /** How far above its feet the middle of the item an armor stand wears is: small stands and normal ones. */
    private static final double SMALL_CENTER = 0.875;
    private static final double BIG_CENTER = 1.75;

    private final World world;
    private final List<StandProp> props = new ArrayList<>();

    public WorldStage(World world) {
        this.world = world;
    }

    @Override
    public World world() {
        return world;
    }

    @Override
    public void dust(double x, double y, double z, int red, int green, int blue) {
        ParticleHelper.dust(new Location(world, x, y, z), red, green, blue);
    }

    @Override
    public void particle(EnumParticle type, double x, double y, double z, float spreadX, float spreadY,
                         float spreadZ, float speed, int count) {
        ParticleHelper.play(new Location(world, x, y, z), type, spreadX, spreadY, spreadZ, speed, count);
    }

    @Override
    public void blockCrack(Material block, double x, double y, double z, float spreadX, float spreadY,
                           float spreadZ, float speed, int count) {
        ParticleHelper.blockCrack(new Location(world, x, y, z), block, spreadX, spreadY, spreadZ, speed, count);
    }

    @Override
    public void sound(double x, double y, double z, Sound sound, float volume, float pitch) {
        world.playSound(new Location(world, x, y, z), sound, volume, pitch);
    }

    @Override
    public void lightning(double x, double y, double z) {
        world.strikeLightningEffect(new Location(world, x, y, z));
    }

    @Override
    public Prop prop(ItemStack item, boolean big, double x, double y, double z) {
        StandProp prop = new StandProp(item, big, x, y, z);
        props.add(prop);
        return prop;
    }

    /** Removes every floating item that is still there. Safe to call more than once. */
    public void close() {
        for (StandProp prop : new ArrayList<>(props))
            prop.remove();
        props.clear();
    }

    private final class StandProp implements Prop {
        private final ArmorStand stand;
        private final double center;

        StandProp(ItemStack item, boolean big, double x, double y, double z) {
            this.center = big ? BIG_CENTER : SMALL_CENTER;
            this.stand = world.spawn(new Location(world, x, y - center, z), ArmorStand.class);
            stand.setVisible(false);
            stand.setGravity(false);
            stand.setSmall(!big);
            stand.setBasePlate(false);
            try { stand.setMarker(true); } catch (Throwable ignored) {}
            stand.setHelmet(item);
        }

        @Override
        public void moveTo(double x, double y, double z) {
            if (!stand.isDead())
                stand.teleport(new Location(world, x, y - center, z));
        }

        @Override
        public void spin(double angle) {
            if (!stand.isDead())
                stand.setHeadPose(new EulerAngle(0, angle, 0));
        }

        @Override
        public void setItem(ItemStack item) {
            if (!stand.isDead())
                stand.setHelmet(item);
        }

        @Override
        public void remove() {
            if (!stand.isDead())
                stand.remove();
            props.remove(this);
        }
    }
}
