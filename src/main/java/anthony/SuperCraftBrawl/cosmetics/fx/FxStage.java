package anthony.SuperCraftBrawl.cosmetics.fx;

import net.minecraft.server.v1_8_R3.EnumParticle;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;

/**
 * Everything a {@link Show} can do. A show never touches the world itself: it asks the stage for a
 * particle, a sound or a floating item, and the stage draws it (and removes the floating items when
 * the show ends). That keeps shows short and simple, and means they can be run on a fake stage and
 * measured without a server.
 */
public interface FxStage {

    /** A floating item: an invisible armor stand wearing it. */
    interface Prop {
        /** Moves it so the middle of the item is at this spot. */
        void moveTo(double x, double y, double z);

        /** Turns it around (radians). */
        void spin(double angle);

        /** Changes the item it shows. */
        void setItem(ItemStack item);

        void remove();
    }

    World world();

    void dust(double x, double y, double z, int red, int green, int blue);

    void particle(EnumParticle type, double x, double y, double z, float spreadX, float spreadY, float spreadZ,
                  float speed, int count);

    /** Pieces of a block flying out, like when it breaks. */
    void blockCrack(Material block, double x, double y, double z, float spreadX, float spreadY, float spreadZ,
                    float speed, int count);

    void sound(double x, double y, double z, Sound sound, float volume, float pitch);

    /** A lightning flash and thunder, which hurts nobody and burns nothing. */
    void lightning(double x, double y, double z);

    /** A floating item. {@code big} ones are about twice the size. */
    Prop prop(ItemStack item, boolean big, double x, double y, double z);
}
