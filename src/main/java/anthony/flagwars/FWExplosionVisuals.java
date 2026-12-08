package anthony.flagwars;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import net.minecraft.server.v1_8_R3.PacketPlayOutExplosion;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;

/**
 * Flag Wars only: an explosion of size 2 or more is drawn by the client as one huge white flash, which is what a Fire
 * Charge (size 3) looked like: a blinding bloom. The client works out which one to draw from the size in the
 * explosion packet and nothing else, so for players in a Flag Wars world that size is sent as just under 2 instead,
 * which draws the normal explosion puff. Which blocks break, the damage and the knockback all happen on the server and
 * are not touched, and neither is anything outside a Flag Wars world.
 */
public final class FWExplosionVisuals {

	private static final String HANDLER_NAME = "fw_explosion_visuals";
	/** The biggest size the client still draws as a normal explosion. */
	private static final float MAX_VISUAL_SIZE = 1.9f;

	private static Field sizeField;

	static {
		try {
			sizeField = PacketPlayOutExplosion.class.getDeclaredField("d");
			sizeField.setAccessible(true);
			if (sizeField.getType() != float.class) sizeField = null;
		} catch (Throwable t) {
			sizeField = null; // Then explosions just look as they always did
		}
	}

	private FWExplosionVisuals() {}

	/** Starts changing the explosions this player sees while they are in a Flag Wars world. Safe to call again. */
	public static void install(final FWGameManager manager, final Player player) {
		if (sizeField == null) return;
		try {
			Channel channel = ((CraftPlayer) player).getHandle().playerConnection.networkManager.channel;
			if (channel == null || channel.pipeline().get(HANDLER_NAME) != null) return;

			channel.pipeline().addBefore("packet_handler", HANDLER_NAME, new ChannelDuplexHandler() {
				@Override
				public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
					if (msg instanceof PacketPlayOutExplosion) {
						try {
							if (manager.getInstanceForWorld(player.getWorld()) != null
									&& sizeField.getFloat(msg) > MAX_VISUAL_SIZE) {
								sizeField.setFloat(msg, MAX_VISUAL_SIZE);
							}
						} catch (Throwable ignored) {
							// Better a big flash than a broken connection
						}
					}
					super.write(ctx, msg, promise);
				}
			});
		} catch (Throwable t) {
			t.printStackTrace();
		}
	}
}
