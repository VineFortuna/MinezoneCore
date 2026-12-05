package anthony.bots;

import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.concurrent.GenericFutureListener;
import net.minecraft.server.v1_8_R3.EnumProtocolDirection;
import net.minecraft.server.v1_8_R3.NetworkManager;
import net.minecraft.server.v1_8_R3.Packet;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityVelocity;

import java.lang.reflect.Field;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;

/**
 * The connection of a bot: there is nobody on the other end, so almost everything sent to it is dropped.
 * <p>
 * What it does keep is the pushes: when a player is hit, the server tells their client how hard they were pushed, and the
 * client moves them. That is all a player's knockback is (the server forgets it right after), so the bot has to do what
 * the client would, which is {@link #takePush()}.
 * <p>
 * It still has a channel with a "packet_handler" in its pipeline, so the code that attaches packet filters to the channel
 * of every player (tab list, NPCs) works on a bot like on anyone else.
 */
final class BotNetworkManager extends NetworkManager {

	private static final SocketAddress ADDRESS = new InetSocketAddress(InetAddress.getLoopbackAddress(), 0);
	/** The velocity in a packet is in 1/8000 of a block each tick. */
	private static final double VELOCITY_UNIT = 8000.0;

	private static final Field PACKET_ENTITY = velocityField("a");
	private static final Field PACKET_X = velocityField("b");
	private static final Field PACKET_Y = velocityField("c");
	private static final Field PACKET_Z = velocityField("d");

	private int ownerId = -1;
	private double[] push;

	BotNetworkManager() {
		super(EnumProtocolDirection.SERVERBOUND);

		EmbeddedChannel fakeChannel = new EmbeddedChannel(new ChannelDuplexHandler()); // it needs a handler to be created
		fakeChannel.pipeline().addLast("packet_handler", new ChannelDuplexHandler());
		this.channel = fakeChannel;
	}

	/** The pushes this connection keeps are the ones for this entity. */
	void setOwner(int entityId) {
		this.ownerId = entityId;
	}

	/** How the bot was pushed since this was last asked (x, y and z, in blocks each tick), or null if it was not. */
	double[] takePush() {
		double[] taken = push;
		push = null;
		return taken;
	}

	@Override
	public void handle(Packet packet) {
		if (packet instanceof PacketPlayOutEntityVelocity) rememberPush((PacketPlayOutEntityVelocity) packet);
	}

	@Override
	@SuppressWarnings({"rawtypes", "unchecked"})
	public void a(Packet packet, GenericFutureListener listener, GenericFutureListener... listeners) {
		handle(packet);
	}

	@Override
	public SocketAddress getSocketAddress() {
		return ADDRESS;
	}

	@Override
	public SocketAddress getRawAddress() {
		return ADDRESS;
	}

	private void rememberPush(PacketPlayOutEntityVelocity packet) {
		if (PACKET_ENTITY == null) return;
		try {
			if (PACKET_ENTITY.getInt(packet) != ownerId) return;
			push = new double[] {
					PACKET_X.getInt(packet) / VELOCITY_UNIT, PACKET_Y.getInt(packet) / VELOCITY_UNIT, PACKET_Z.getInt(packet) / VELOCITY_UNIT};
		} catch (IllegalAccessException e) {
			throw new IllegalStateException("Could not read a velocity packet", e);
		}
	}

	private static Field velocityField(String name) {
		try {
			Field field = PacketPlayOutEntityVelocity.class.getDeclaredField(name);
			field.setAccessible(true);
			return field;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return null;
		}
	}
}
