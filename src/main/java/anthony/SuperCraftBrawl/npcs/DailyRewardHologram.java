package anthony.SuperCraftBrawl.npcs;

import anthony.SuperCraftBrawl.Core;
import net.minecraft.server.v1_8_R3.EntityArmorStand;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityDestroy;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityMetadata;
import net.minecraft.server.v1_8_R3.PacketPlayOutSpawnEntityLiving;
import net.minecraft.server.v1_8_R3.WorldServer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The two lines of text above the REWARDS NPC. They are made here, with packets, and not with the NPC library's
 * own text, because the second line is different for every player: how many rewards they can claim right now
 * ("2 to claim!"), the same text the REWARDS floating block had. Each player has their own two invisible armor stands
 * (nobody else sees them, the server does not know them), and the second line is checked every 0.4 seconds and sent
 * again as soon as it is different. So it also changes the moment the reward is claimed, and a player never gets a
 * stale line back from a re-show of the NPC.
 *
 * A player gets the stands when they come within {@link #SHOW_RANGE} blocks of the NPC in the lobby, and they are taken
 * away again after {@link #HIDE_RANGE}, when they leave the lobby world, respawn (the client forgets every entity then)
 * or quit. One small object per player who is near, removed at all of those, so nothing is kept.
 */
final class DailyRewardHologram implements Listener {

    private static final String TITLE = "&e&lMAX THE MAILMAN";
    /** Same spacing the NPC library uses for its lines, so it looks like the other NPCs. */
    private static final double LINE_GAP = 0.3;
    /** Height of the first line's stand above the NPC's feet: the library puts a 2 line text there too. */
    private static final double FIRST_LINE_Y = 2.1;
    private static final double SHOW_RANGE = 32;
    private static final double HIDE_RANGE = 48;

    private static final class View {
        final EntityArmorStand title;
        final EntityArmorStand subtitle;
        String subtitleText;

        View(EntityArmorStand title, EntityArmorStand subtitle, String subtitleText) {
            this.title = title;
            this.subtitle = subtitle;
            this.subtitleText = subtitleText;
        }
    }

    private final Core main;
    private final Location base;
    private final Map<UUID, View> views = new HashMap<UUID, View>();
    private BukkitTask task;
    /** Flips every 0.4 seconds: the colors of "Daily Reward Available!" swap with it. */
    private boolean flip = false;

    DailyRewardHologram(Core main, Location npcLocation) {
        this.main = main;
        this.base = npcLocation.clone();
        Bukkit.getPluginManager().registerEvents(this, main);
        this.task = Bukkit.getScheduler().runTaskTimer(main, new Runnable() {
            @Override
            public void run() {
                tick();
            }
        }, 8L, 8L);
    }

    void shutdown() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (Map.Entry<UUID, View> entry : views.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null) destroy(player, entry.getValue());
        }
        views.clear();
    }

    /** Called when the reward was claimed: this player's second line is brought up to date right away. */
    void refresh(Player player) {
        View view = views.get(player.getUniqueId());
        if (view != null) updateSubtitle(player, view);
    }

    private void tick() {
        flip = !flip;
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            View view = views.get(id);
            boolean sameWorld = player.getWorld().equals(base.getWorld());
            double distance = sameWorld ? player.getLocation().distance(base) : Double.MAX_VALUE;

            if (view == null) {
                if (distance <= SHOW_RANGE) spawn(player);
            } else if (distance > HIDE_RANGE) {
                destroy(player, view);
                views.remove(id);
            } else {
                updateSubtitle(player, view);
            }
        }
    }

    private String subtitleFor(Player player) {
        // Not there yet in the first moments of a start
        if (main.getDailyRewards() == null || main.getDataManager() == null) return null;
        String text = main.getDailyRewards().getSubtitle(player, flip);
        return text == null ? null : main.color(text);
    }

    private EntityArmorStand stand(WorldServer world, double y, String text) {
        EntityArmorStand stand = new EntityArmorStand(world);
        stand.setInvisible(true);
        stand.setSmall(true);
        stand.n(true); // marker: no height of its own, so the tag is drawn 0.5 above the stand
        stand.setCustomName(text);
        stand.setCustomNameVisible(true);
        stand.setLocation(base.getX(), y, base.getZ(), 0f, 0f);
        return stand;
    }

    private void spawn(Player player) {
        try {
            WorldServer world = ((CraftWorld) base.getWorld()).getHandle();
            String subtitle = subtitleFor(player);
            if (subtitle == null) return;
            View view = new View(
                    stand(world, base.getY() + FIRST_LINE_Y, main.color(TITLE)),
                    stand(world, base.getY() + FIRST_LINE_Y - LINE_GAP, subtitle),
                    subtitle);

            net.minecraft.server.v1_8_R3.PlayerConnection connection = ((CraftPlayer) player).getHandle().playerConnection;
            connection.sendPacket(new PacketPlayOutSpawnEntityLiving(view.title));
            connection.sendPacket(new PacketPlayOutSpawnEntityLiving(view.subtitle));
            views.put(player.getUniqueId(), view);
        } catch (Throwable t) {
            main.getLogger().warning("[DailyRewardNPC] Could not show the text to " + player.getName() + ": " + t);
        }
    }

    private void updateSubtitle(Player player, View view) {
        String subtitle = subtitleFor(player);
        if (subtitle == null || subtitle.equals(view.subtitleText)) return;
        try {
            view.subtitleText = subtitle;
            view.subtitle.setCustomName(subtitle);
            ((CraftPlayer) player).getHandle().playerConnection
                    .sendPacket(new PacketPlayOutEntityMetadata(view.subtitle.getId(), view.subtitle.getDataWatcher(), true));
        } catch (Throwable t) {
            main.getLogger().warning("[DailyRewardNPC] Could not update the text for " + player.getName() + ": " + t);
        }
    }

    private void destroy(Player player, View view) {
        try {
            ((CraftPlayer) player).getHandle().playerConnection
                    .sendPacket(new PacketPlayOutEntityDestroy(view.title.getId(), view.subtitle.getId()));
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- the client forgets its entities in these cases

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        views.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        views.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        views.remove(event.getPlayer().getUniqueId());
    }
}
