package anthony.util;

import net.minecraft.server.v1_8_R3.EntityArmorStand;
import net.minecraft.server.v1_8_R3.Packet;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityDestroy;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityMetadata;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityTeleport;
import net.minecraft.server.v1_8_R3.PacketPlayOutSpawnEntityLiving;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Health shown above players' name tags (the 20 of the game, not 10 hearts), as "20" in yellow and a red heart, or in
 * red when it is {@value #LOW_HEALTH} or less. Used by Flag Wars and by the bots in Super Craft Bros games.
 * <p>
 * It is a name on an invisible armor stand that only exists in the packets sent to the chosen viewers, so it can not
 * show up anywhere else and nothing is left behind in the world. The stand is moved to the player every tick.
 * <p>
 * Each tick: {@link #beginTick()}, then {@link #show} for every player who has one right now, then {@link #endTick()},
 * which takes away the ones that were not shown this tick. {@link #clear()} takes every one away.
 */
public final class HealthBarDisplay {

	/** This much health or less shows in red. */
	private static final double LOW_HEALTH = 6.0;
	private static final String HEART = "❤";
	/**
	 * How far above the player's feet the stand is. A normal invisible stand writes its name 2.475 blocks above where
	 * it stands, and a player's own name tag is 2.3 above their feet, so this puts the health a little above the name.
	 */
	private static final double STAND_OFFSET = 0.125;
	/** The stand is only moved when it is off by more than this (the client works in 1/32 of a block anyway). */
	private static final double MOVE_THRESHOLD_SQ = 0.03 * 0.03;

	private final Map<UUID, Tracked> tracked = new HashMap<>();
	/** Who was shown since {@link #beginTick()}. */
	private final Set<UUID> shownThisTick = new HashSet<>();

	/** What one player's health stand is like, and who has been sent it. */
	private static final class Tracked {
		final EntityArmorStand stand;
		final Set<UUID> seenBy = new HashSet<>();
		String text;
		/** Nowhere yet, so the first tick always moves it to the player. */
		double lastX = -1.0E9, lastY = -1.0E9, lastZ = -1.0E9;

		Tracked(EntityArmorStand stand) {
			this.stand = stand;
		}
	}

	public void beginTick() {
		shownThisTick.clear();
	}

	/**
	 * Shows the target's health to these viewers (never to the target themselves, who can't see their own name tag, nor to
	 * anyone in another world), and takes it away from anyone who was shown it before but is not one of them anymore.
	 */
	public void show(Player target, Collection<? extends Player> viewers) {
		shownThisTick.add(target.getUniqueId());

		Tracked entry = tracked.get(target.getUniqueId());
		if (entry == null) {
			EntityArmorStand stand = new EntityArmorStand(((CraftWorld) target.getWorld()).getHandle());
			stand.setInvisible(true);
			stand.setGravity(false);
			stand.setCustomNameVisible(true);
			entry = new Tracked(stand);
			tracked.put(target.getUniqueId(), entry);
		}

		String text = textFor(target);
		boolean textChanged = !text.equals(entry.text);
		if (textChanged) {
			entry.text = text;
			entry.stand.setCustomName(text);
		}

		Location at = target.getLocation();
		double x = at.getX(), y = at.getY() + STAND_OFFSET, z = at.getZ();
		double dx = x - entry.lastX, dy = y - entry.lastY, dz = z - entry.lastZ;
		boolean moved = dx * dx + dy * dy + dz * dz > MOVE_THRESHOLD_SQ;
		if (moved) {
			entry.lastX = x;
			entry.lastY = y;
			entry.lastZ = z;
			entry.stand.setLocation(x, y, z, 0, 0);
		}

		PacketPlayOutEntityMetadata metadata = textChanged
				? new PacketPlayOutEntityMetadata(entry.stand.getId(), entry.stand.getDataWatcher(), true) : null;
		PacketPlayOutEntityTeleport teleport = moved ? new PacketPlayOutEntityTeleport(entry.stand) : null;

		Set<UUID> viewerIds = new HashSet<>();
		for (Player viewer : viewers) {
			if (viewer == target || !viewer.isOnline()) continue;
			viewerIds.add(viewer.getUniqueId());

			if (viewer.getWorld() != target.getWorld()) {
				if (entry.seenBy.remove(viewer.getUniqueId())) send(viewer, new PacketPlayOutEntityDestroy(entry.stand.getId()));
				continue;
			}

			if (entry.seenBy.add(viewer.getUniqueId())) {
				// New to this one: the stand with its name and where it is now
				send(viewer, new PacketPlayOutSpawnEntityLiving(entry.stand));
				send(viewer, new PacketPlayOutEntityMetadata(entry.stand.getId(), entry.stand.getDataWatcher(), true));
				continue;
			}
			if (metadata != null) send(viewer, metadata);
			if (teleport != null) send(viewer, teleport);
		}

		removeFromAbsentViewers(entry, viewerIds);
	}

	/** Takes away the health of everyone who was not shown since {@link #beginTick()}: died, turned invisible, left. */
	public void endTick() {
		Iterator<Map.Entry<UUID, Tracked>> it = tracked.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Tracked> entry = it.next();
			if (shownThisTick.contains(entry.getKey())) continue;
			destroy(entry.getValue());
			it.remove();
		}
	}

	/** Takes every stand away from everyone who has one. */
	public void clear() {
		for (Tracked entry : tracked.values()) destroy(entry);
		tracked.clear();
		shownThisTick.clear();
	}

	public boolean isEmpty() {
		return tracked.isEmpty();
	}

	/** 20 and a heart, in red when low. */
	private static String textFor(Player player) {
		int health = (int) Math.ceil(player.getHealth());
		ChatColor numberColor = player.getHealth() <= LOW_HEALTH ? ChatColor.RED : ChatColor.YELLOW;
		return numberColor + String.valueOf(health) + ChatColor.RED + HEART;
	}

	private void removeFromAbsentViewers(Tracked entry, Set<UUID> viewerIds) {
		Iterator<UUID> it = entry.seenBy.iterator();
		while (it.hasNext()) {
			UUID viewerId = it.next();
			if (viewerIds.contains(viewerId)) continue;
			Player viewer = Bukkit.getPlayer(viewerId);
			if (viewer != null) send(viewer, new PacketPlayOutEntityDestroy(entry.stand.getId()));
			it.remove();
		}
	}

	private void destroy(Tracked entry) {
		PacketPlayOutEntityDestroy packet = new PacketPlayOutEntityDestroy(entry.stand.getId());
		for (UUID viewerId : entry.seenBy) {
			Player viewer = Bukkit.getPlayer(viewerId);
			if (viewer != null) send(viewer, packet);
		}
		entry.seenBy.clear();
	}

	private static void send(Player viewer, Packet<?> packet) {
		((CraftPlayer) viewer).getHandle().playerConnection.sendPacket(packet);
	}
}
