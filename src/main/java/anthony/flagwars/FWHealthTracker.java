package anthony.flagwars;

import net.minecraft.server.v1_8_R3.EntityArmorStand;
import net.minecraft.server.v1_8_R3.Packet;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityDestroy;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityMetadata;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityTeleport;
import net.minecraft.server.v1_8_R3.PacketPlayOutSpawnEntityLiving;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Flag Wars only: every player in the match has their health (the 20 of the game, not 10 hearts) shown above their
 * name tag, as "20" in yellow and a red heart, or in red when it is {@value #LOW_HEALTH} or less. Everyone in the match
 * sees it, spectators and players waiting to respawn included.
 * <p>
 * It is a name on an invisible armor stand that only exists in the packets sent to the people in this match, so it can
 * not show up anywhere else and nothing is left behind in the world. The stand is moved to the player every tick.
 * A player who is dead, waiting to respawn or invisible (Invisibility Potion) has none.
 */
public class FWHealthTracker {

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

	private final FWGameInstance instance;
	private final Map<UUID, Tracked> tracked = new HashMap<>();
	private BukkitTask task;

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

	public FWHealthTracker(FWGameInstance instance) {
		this.instance = instance;
	}

	public void start() {
		if (task != null) return;
		task = Bukkit.getScheduler().runTaskTimer(instance.getManager().getMain(), this::tick, 1L, 1L);
	}

	/** Takes every stand away from everyone who has one. */
	public void stop() {
		if (task != null) {
			task.cancel();
			task = null;
		}
		for (Tracked entry : tracked.values()) destroy(entry, entry.seenBy);
		tracked.clear();
	}

	private void tick() {
		if (instance.getState() != FWGameState.IN_PROGRESS) {
			if (!tracked.isEmpty()) {
				for (Tracked entry : tracked.values()) destroy(entry, entry.seenBy);
				tracked.clear();
			}
			return;
		}

		List<Player> participants = instance.onlineParticipants();
		Set<UUID> viewerIds = new HashSet<>();
		for (Player participant : participants) viewerIds.add(participant.getUniqueId());

		// Who has a health display right now
		Set<UUID> targetIds = new HashSet<>();
		for (Player target : participants) {
			if (!isShown(target)) continue;
			targetIds.add(target.getUniqueId());
			update(target, participants);
		}

		// Gone since the last tick: died, turned invisible, left
		Iterator<Map.Entry<UUID, Tracked>> it = tracked.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Tracked> entry = it.next();
			if (targetIds.contains(entry.getKey())) {
				// Still shown, but not to anybody who left the match
				removeFromAbsentViewers(entry.getValue(), viewerIds);
			} else {
				destroy(entry.getValue(), entry.getValue().seenBy);
				it.remove();
			}
		}
	}

	/** In the match, alive and visible: a player waiting to respawn is in spectator mode. */
	private boolean isShown(Player player) {
		if (!player.isOnline() || player.isDead()) return false;
		if (instance.findTeamOf(player) == null) return false; // a spectator
		if (player.getGameMode() == GameMode.SPECTATOR) return false;
		return !player.hasPotionEffect(PotionEffectType.INVISIBILITY);
	}

	private void update(Player target, List<Player> participants) {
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

		for (Player viewer : participants) {
			if (viewer == target) continue; // they can't see their own name tag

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
	}

	/** 20 and a heart, in red when low. */
	private String textFor(Player player) {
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

	private void destroy(Tracked entry, Set<UUID> viewers) {
		PacketPlayOutEntityDestroy packet = new PacketPlayOutEntityDestroy(entry.stand.getId());
		for (UUID viewerId : viewers) {
			Player viewer = Bukkit.getPlayer(viewerId);
			if (viewer != null) send(viewer, packet);
		}
		viewers.clear();
	}

	private void send(Player viewer, Packet<?> packet) {
		((CraftPlayer) viewer).getHandle().playerConnection.sendPacket(packet);
	}
}
