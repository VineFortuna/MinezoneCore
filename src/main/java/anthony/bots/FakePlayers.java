package anthony.bots;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.v1_8_R3.EntityPlayer;
import net.minecraft.server.v1_8_R3.MinecraftServer;
import net.minecraft.server.v1_8_R3.PacketPlayOutPlayerInfo;
import net.minecraft.server.v1_8_R3.PacketPlayOutPlayerInfo.EnumPlayerInfoAction;
import net.minecraft.server.v1_8_R3.PlayerConnection;
import net.minecraft.server.v1_8_R3.PlayerInteractManager;
import net.minecraft.server.v1_8_R3.PlayerList;
import net.minecraft.server.v1_8_R3.WorldServer;
import net.minecraft.server.v1_8_R3.WorldSettings.EnumGamemode;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_8_R3.CraftServer;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;

/**
 * Creates the players that are not a real connection, and puts them in the server and takes them out again.
 * <p>
 * A bot is a normal {@link EntityPlayer} with a connection that drops everything, so the rest of the plugin can treat it
 * as any other {@link Player}. It is registered the way the server registers someone who joined, except that no join
 * event is fired and nothing is loaded for it: the callers do the little that is needed themselves.
 * Everything that reaches into the server's internals is in here.
 */
final class FakePlayers {

	/** The server's own lookups of its players, which have no accessors. Null if this server's internals are not as expected. */
	private static final Field BY_NAME = playerListField("playersByName");
	private static final Field BY_UUID = playerListField("j");
	private static final Field STATISTICS = playerListField("o");

	private FakePlayers() {}

	/** False when the server is not the version this was written for: bots can not be created then. */
	static boolean isSupported() {
		return BY_NAME != null && BY_UUID != null && STATISTICS != null;
	}

	/** A player standing at that location who is not in the server yet. */
	static EntityPlayer create(GameProfile profile, Location at) {
		MinecraftServer server = server();
		WorldServer world = ((CraftWorld) at.getWorld()).getHandle();

		EntityPlayer player = new EntityPlayer(server, world, profile, new PlayerInteractManager(world));
		BotNetworkManager connection = new BotNetworkManager();
		connection.setOwner(player.getId());
		player.playerConnection = new PlayerConnection(server, connection, player);
		player.playerInteractManager.setGameMode(EnumGamemode.ADVENTURE); // a game mode is needed before anyone asks for it
		player.setPositionRotation(at.getX(), at.getY(), at.getZ(), at.getYaw(), at.getPitch());
		return player;
	}

	/** What the server does for a player who joins, without the join event: now it counts as online, is in the tab list and in the world. */
	@SuppressWarnings("unchecked")
	static void register(EntityPlayer player) {
		PlayerList playerList = server().getPlayerList();

		playerList.players.add(player);
		((Map<String, EntityPlayer>) get(BY_NAME, playerList)).put(player.getName(), player);
		((Map<UUID, EntityPlayer>) get(BY_UUID, playerList)).put(player.getUniqueID(), player);

		playerList.sendAll(new PacketPlayOutPlayerInfo(EnumPlayerInfoAction.ADD_PLAYER, player));
		((WorldServer) player.world).addEntity(player);
	}

	/** What the server does for a player who left: gone from the world, the tab list and every lookup. */
	@SuppressWarnings("unchecked")
	static void unregister(EntityPlayer player) {
		PlayerList playerList = server().getPlayerList();
		WorldServer world = player.u();

		world.kill(player);
		world.getPlayerChunkMap().removePlayer(player);

		playerList.players.remove(player);
		removeIfSame((Map<String, EntityPlayer>) get(BY_NAME, playerList), player.getName(), player);
		removeIfSame((Map<UUID, EntityPlayer>) get(BY_UUID, playerList), player.getUniqueID(), player);
		((Map<UUID, ?>) get(STATISTICS, playerList)).remove(player.getUniqueID());

		playerList.sendAll(new PacketPlayOutPlayerInfo(EnumPlayerInfoAction.REMOVE_PLAYER, player));
		((CraftServer) Bukkit.getServer()).getScoreboardManager().removePlayer(player.getBukkitEntity());
	}

	/** What a bot's connection has kept for it. */
	static BotNetworkManager connectionOf(EntityPlayer player) {
		return (BotNetworkManager) player.playerConnection.networkManager;
	}

	/** The Bukkit player of a bot. */
	static Player bukkitPlayer(EntityPlayer player) {
		return player.getBukkitEntity();
	}

	/** Only if it is still this player in the lookup: a real player with the same name must never lose their entry. */
	private static <K> void removeIfSame(Map<K, EntityPlayer> lookup, K key, EntityPlayer player) {
		if (lookup.get(key) == player) lookup.remove(key);
	}

	private static MinecraftServer server() {
		return ((CraftServer) Bukkit.getServer()).getServer();
	}

	private static Object get(Field field, PlayerList playerList) {
		try {
			return field.get(playerList);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException("Could not read the player list of the server", e);
		}
	}

	private static Field playerListField(String name) {
		try {
			Field field = PlayerList.class.getDeclaredField(name);
			field.setAccessible(true);
			return field;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return null;
		}
	}
}
