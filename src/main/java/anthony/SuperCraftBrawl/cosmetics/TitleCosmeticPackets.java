package anthony.SuperCraftBrawl.cosmetics;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import net.minecraft.server.v1_8_R3.EntityArmorStand;
import net.minecraft.server.v1_8_R3.EntityPlayer;
import net.minecraft.server.v1_8_R3.EntitySilverfish;
import net.minecraft.server.v1_8_R3.EntitySlime;
import net.minecraft.server.v1_8_R3.Packet;
import net.minecraft.server.v1_8_R3.PacketPlayOutAttachEntity;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityDestroy;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityMetadata;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityTeleport;
import net.minecraft.server.v1_8_R3.PacketPlayOutNamedEntitySpawn;
import net.minecraft.server.v1_8_R3.PacketPlayOutRespawn;
import net.minecraft.server.v1_8_R3.PacketPlayOutSpawnEntityLiving;
import net.minecraft.server.v1_8_R3.WorldServer;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Titles: a line of text over a player's head, above their gamertag, that other players see (not the owner).
 * One active title per player, lobby world only. Nothing is spawned in the world: it is all packets.
 *
 * <p><b>How it is drawn.</b> The text is the name tag of a marker armor stand (armor stands are the only entities a 1.8
 * client draws a tag for while they are invisible). The stand rides two invisible mobs stacked on the player (a
 * silverfish, then a slime), and the player carries them, so the client moves all of it with the player and it never
 * lags or jitters. The mobs are only there for their height. On a 1.8 client a rider sits at (its own ride offset +
 * mount height * 0.75) above its mount, and a tag is drawn at (entity height + 0.5) above the entity:
 * <pre>
 *   silverfish sits on the head   1.8 * 0.75 + 0.2                 = 1.550
 *   slime (size 1) sits on it     1.550 + 0.3 * 0.75               = 1.775
 *   stand sits on the slime       1.775 + 0.51 * 0.75              = 2.158
 *   tag (marker stand, height 0)  2.158 + 0.5                      = 2.658  (the gamertag is 1.8 + 0.5 = 2.30)
 * </pre>
 * The stand is a marker so its own height (1.975 otherwise) does not count. To move the text up or down, change the
 * carriers (their heights are the only thing that sets it): a rider's position is decided by the client, so the old
 * per-title "y offset" cannot do anything any more. (A single squid, 0.95 tall, put it at 2.56, about 0.1 lower.)
 *
 * <p><b>When it is shown.</b> Never guessed from distance or timers. Each viewer's connection gets a small Netty handler
 * (the same kind as {@code GameTablistManager}) that keeps the entity ids this client has been told to spawn. When the
 * owner is spawned for a viewer the title is sent right behind it; when the owner is destroyed for a viewer (out of
 * range, hidePlayer, another world, leaving) the title is destroyed with them. So it is on exactly the screens that
 * have the player, in the same order as the packets that put them there, and nothing is left floating behind.
 */
public final class TitleCosmeticPackets implements Listener {

    // ----- Title definition -----
    public static final class TitleDef {
        public final String text;    // already colorized
        public final double yOffset; // kept so existing callers still compile; the client decides the height now
        public TitleDef(String text, double yOffset) {
            this.text = text; this.yOffset = yOffset;
        }
    }

    /** One owner's title entities. Built on the main thread, only read by the network threads. */
    private static final class Label {
        final UUID owner;
        final String key;
        final EntityPlayer ownerHandle;
        final int ownerEntityId;
        final EntitySilverfish carrier;  // invisible, sits on the owner's head
        final EntitySlime carrier2;      // invisible, sits on the silverfish
        final EntityArmorStand stand;    // the text, sits on the slime
        final int carrierId;
        final int carrier2Id;
        final int standId;

        Label(UUID owner, String key, EntityPlayer ownerHandle, EntitySilverfish carrier, EntitySlime carrier2,
              EntityArmorStand stand, int carrierId, int carrier2Id, int standId) {
            this.owner = owner;
            this.key = key;
            this.ownerHandle = ownerHandle;
            this.ownerEntityId = ownerHandle.getId();
            this.carrier = carrier;
            this.carrier2 = carrier2;
            this.stand = stand;
            this.carrierId = carrierId;
            this.carrier2Id = carrier2Id;
            this.standId = standId;
        }
    }

    /** One viewer's connection. */
    private static final class View {
        final EntityPlayer handle;
        /** Entity ids of the players this client has been told to spawn. Changed by the network thread only. */
        final Set<Integer> tracked = ConcurrentHashMap.newKeySet();

        View(EntityPlayer handle) {
            this.handle = handle;
        }
    }

    private static final String HANDLER_NAME = "scb-title-labels";
    private static final long PULSE_TICKS = 40L;

    // Far above real entity ids so ours never collide with a player or mob
    private static final AtomicInteger ENTITY_IDS = new AtomicInteger(800000);

    private static final Field SPAWN_ID_FIELD;
    private static final Field DESTROY_IDS_FIELD;

    static {
        Field spawnId = null;
        Field destroyIds = null;
        try {
            spawnId = PacketPlayOutNamedEntitySpawn.class.getDeclaredField("a");
            destroyIds = PacketPlayOutEntityDestroy.class.getDeclaredField("a");
            spawnId.setAccessible(true);
            destroyIds.setAccessible(true);
        } catch (Throwable t) {
            spawnId = null;
            destroyIds = null;
        }
        SPAWN_ID_FIELD = spawnId;
        DESTROY_IDS_FIELD = destroyIds;
    }

    private final Plugin plugin;
    private final String lobbyWorldName;
    private final boolean usable;

    // Registry of available titles
    private final Map<String, TitleDef> registry = new LinkedHashMap<>();

    // Player -> chosen title key, even while they are somewhere it is not shown (a game)
    private final Map<UUID, String> pref = new ConcurrentHashMap<>();

    // Owner -> the title they are showing now. Read by the network threads.
    private final Map<UUID, Label> labels = new ConcurrentHashMap<>();
    private final Map<Integer, Label> labelsByOwnerEntityId = new ConcurrentHashMap<>();

    private final Map<UUID, View> views = new ConcurrentHashMap<>();

    private BukkitTask pulse;

    public TitleCosmeticPackets(Plugin plugin, String lobbyWorldName) {
        this.plugin = plugin;
        this.lobbyWorldName = (lobbyWorldName == null) ? "" : lobbyWorldName;
        this.usable = SPAWN_ID_FIELD != null && DESTROY_IDS_FIELD != null;

        if (!usable) {
            plugin.getLogger().severe("[Titles] Packet fields not found, titles are off");
            return;
        }

        Bukkit.getPluginManager().registerEvents(this, plugin);

        // Already-online players, for a /reload
        for (Player player : Bukkit.getOnlinePlayers()) attach(player);

        // The client can drop a rider on its own now and then, so the link is re-sent now and then, only to the
        // screens that have the owner
        pulse = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                pulse();
            }
        }, PULSE_TICKS, PULSE_TICKS);
    }

    /** Removes every title and the connection handlers. */
    public void shutdown() {
        if (pulse != null) pulse.cancel();
        pulse = null;

        for (UUID owner : new ArrayList<>(labels.keySet())) removeLabel(owner);

        for (Player player : Bukkit.getOnlinePlayers()) detach(player);
        views.clear();
        pref.clear();
    }

    // ===== Registry API =====
    public void registerTitle(String key, String displayText, double yOffsetBlocks) {
        registry.put(key.toLowerCase(Locale.ROOT), new TitleDef(displayText, yOffsetBlocks));
    }
    public boolean hasTitle(String key) { return registry.containsKey(key.toLowerCase(Locale.ROOT)); }
    public Set<String> listKeys() { return Collections.unmodifiableSet(registry.keySet()); }
    public TitleDef getDef(String key) { return registry.get(key.toLowerCase(Locale.ROOT)); }

    // ===== Player API (one active per player) =====

    /** Set/switch the player's active title. Returns true if set OK. */
    public boolean setTitle(Player p, String key) {
        if (key == null) return false;
        key = key.toLowerCase(Locale.ROOT);
        if (!registry.containsKey(key)) return false;

        pref.put(p.getUniqueId(), key);
        if (!usable) return true;

        Label current = labels.get(p.getUniqueId());
        if (current != null && current.key.equals(key)) return true; // already shown

        rebuild(p);
        return true;
    }

    /** Toggle a specific title key for the player. Returns enabled state after toggle. */
    public boolean toggleTitle(Player p, String key) {
        key = (key == null) ? "" : key.toLowerCase(Locale.ROOT);
        String current = pref.get(p.getUniqueId());
        if (key.equalsIgnoreCase(current)) {
            clearTitle(p);
            return false;
        }
        return setTitle(p, key);
    }

    /** Clear any active title for the player. */
    public void clearTitle(Player p) {
        pref.remove(p.getUniqueId());
        removeLabel(p.getUniqueId());
    }

    public boolean isEnabled(Player p) { return labels.containsKey(p.getUniqueId()); }
    public boolean isEnabled(Player p, String key) {
        Label label = labels.get(p.getUniqueId());
        return label != null && label.key.equalsIgnoreCase(String.valueOf(key));
    }
    public String getActiveKey(Player p) { return pref.get(p.getUniqueId()); }

    // ===== Events =====

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        // Before the server tells them about anybody, so no spawn goes by unseen
        attach(e.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        removeLabel(id);
        pref.remove(id);
        views.remove(id);
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent e) {
        rebuild(e.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        removeLabel(e.getEntity().getUniqueId()); // They come back as a new entity, see onRespawn
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        final Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(plugin, new Runnable() {
            @Override
            public void run() {
                if (p.isOnline()) rebuild(p);
            }
        });
    }

    // ===== Labels =====

    private boolean isInLobby(Player p) {
        if (lobbyWorldName.isEmpty()) return true;
        World w = p.getWorld();
        return w != null && w.getName().equalsIgnoreCase(lobbyWorldName);
    }

    /** Makes the player's title match what they chose and where they are. */
    private void rebuild(Player p) {
        removeLabel(p.getUniqueId());

        String key = pref.get(p.getUniqueId());
        if (key == null || !p.isOnline() || p.isDead() || !isInLobby(p)) return;
        TitleDef def = registry.get(key);
        if (def == null) return;

        Label label = build(p, def, key);
        labels.put(p.getUniqueId(), label);
        labelsByOwnerEntityId.put(label.ownerEntityId, label);

        // Everybody whose client already has this player. The ones who get them later are handled as they spawn.
        for (View view : views.values()) {
            if (view.handle == label.ownerHandle || !view.tracked.contains(label.ownerEntityId)) continue;
            for (Packet<?> packet : spawnPackets(label)) view.handle.playerConnection.sendPacket(packet);
        }
    }

    private void removeLabel(UUID owner) {
        Label label = labels.remove(owner);
        if (label == null) return;
        labelsByOwnerEntityId.remove(label.ownerEntityId);

        // To everyone: destroying an entity a client does not have does nothing
        PacketPlayOutEntityDestroy destroy = new PacketPlayOutEntityDestroy(label.carrierId, label.carrier2Id, label.standId);
        for (View view : views.values()) view.handle.playerConnection.sendPacket(destroy);
    }

    private Label build(Player owner, TitleDef def, String key) {
        WorldServer world = ((CraftWorld) owner.getWorld()).getHandle();
        EntityPlayer ownerHandle = ((CraftPlayer) owner).getHandle();

        EntitySilverfish carrier = new EntitySilverfish(world);
        carrier.setInvisible(true);
        carrier.b(true); // silent: the client would otherwise play this mob's own sounds

        EntitySlime carrier2 = new EntitySlime(world);
        carrier2.setSize(1);
        carrier2.setInvisible(true);
        carrier2.b(true);

        EntityArmorStand stand = new EntityArmorStand(world);
        stand.setInvisible(true);
        stand.setSmall(true);
        stand.n(true); // marker: no height of its own, so the tag is drawn 0.5 above the stand
        stand.setCustomName(def.text);
        stand.setCustomNameVisible(true);

        carrier.setLocation(ownerHandle.locX, ownerHandle.locY, ownerHandle.locZ, 0f, 0f);
        carrier2.setLocation(ownerHandle.locX, ownerHandle.locY, ownerHandle.locZ, 0f, 0f);
        stand.setLocation(ownerHandle.locX, ownerHandle.locY, ownerHandle.locZ, 0f, 0f);

        return new Label(owner.getUniqueId(), key, ownerHandle, carrier, carrier2, stand,
                assignId(carrier), assignId(carrier2), assignId(stand));
    }

    private static int assignId(net.minecraft.server.v1_8_R3.Entity entity) {
        int id = ENTITY_IDS.incrementAndGet();
        try {
            Field idField = net.minecraft.server.v1_8_R3.Entity.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.setInt(entity, id);
        } catch (Throwable ignored) {}
        return id;
    }

    /** Everything a client needs to show the title on its owner, in the order it needs it. */
    private List<Packet<?>> spawnPackets(Label label) {
        List<Packet<?>> packets = new ArrayList<>(12);
        packets.add(new PacketPlayOutSpawnEntityLiving(label.carrier));
        packets.add(new PacketPlayOutEntityMetadata(label.carrierId, label.carrier.getDataWatcher(), true));
        packets.add(new PacketPlayOutSpawnEntityLiving(label.carrier2));
        packets.add(new PacketPlayOutEntityMetadata(label.carrier2Id, label.carrier2.getDataWatcher(), true));
        packets.add(new PacketPlayOutSpawnEntityLiving(label.stand));
        packets.add(new PacketPlayOutEntityMetadata(label.standId, label.stand.getDataWatcher(), true));
        // Next to the owner before they are attached, so there is no frame with the title at the spot it was made
        packets.add(teleport(label.carrierId, label.ownerHandle));
        packets.add(teleport(label.carrier2Id, label.ownerHandle));
        packets.add(teleport(label.standId, label.ownerHandle));
        attachPackets(label, packets);
        return packets;
    }

    private static void attachPackets(Label label, List<Packet<?>> into) {
        into.add(new PacketPlayOutAttachEntity(0, label.carrier, label.ownerHandle));
        into.add(new PacketPlayOutAttachEntity(0, label.carrier2, label.carrier));
        into.add(new PacketPlayOutAttachEntity(0, label.stand, label.carrier2));
    }

    private static PacketPlayOutEntityTeleport teleport(int entityId, EntityPlayer at) {
        return new PacketPlayOutEntityTeleport(
                entityId,
                (int) Math.floor(at.locX * 32.0D),
                (int) Math.floor(at.locY * 32.0D),
                (int) Math.floor(at.locZ * 32.0D),
                (byte) 0,
                (byte) 0,
                false
        );
    }

    /** Re-sends the riding link to the screens that have the owner, and drops titles that no longer belong. */
    private void pulse() {
        try {
            for (Label label : new ArrayList<>(labels.values())) {
                Player owner = Bukkit.getPlayer(label.owner);
                if (owner == null || !owner.isOnline() || !isInLobby(owner)
                        || ((CraftPlayer) owner).getHandle() != label.ownerHandle) {
                    // Gone, somewhere else, or a new entity (respawn) that the events missed
                    if (owner != null && owner.isOnline()) rebuild(owner);
                    else removeLabel(label.owner);
                    continue;
                }

                List<Packet<?>> packets = new ArrayList<>(3);
                attachPackets(label, packets);
                for (View view : views.values()) {
                    if (view.handle == label.ownerHandle || !view.tracked.contains(label.ownerEntityId)) continue;
                    for (Packet<?> packet : packets) view.handle.playerConnection.sendPacket(packet);
                }
            }
        } catch (Throwable t) {
            plugin.getLogger().warning("[Titles] " + t);
        }
    }

    // ===== The connection handler =====

    private void attach(Player player) {
        final View view = new View(((CraftPlayer) player).getHandle());
        views.put(player.getUniqueId(), view);

        try {
            Channel channel = view.handle.playerConnection.networkManager.channel;
            if (channel == null || channel.pipeline().get(HANDLER_NAME) != null) return;

            channel.pipeline().addBefore("packet_handler", HANDLER_NAME, new ChannelDuplexHandler() {
                @Override
                public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
                    Label spawned = null;
                    List<Integer> goneIds = null;

                    try {
                        if (msg instanceof PacketPlayOutNamedEntitySpawn) {
                            int id = SPAWN_ID_FIELD.getInt(msg);
                            view.tracked.add(id);
                            spawned = labelsByOwnerEntityId.get(id);
                        } else if (msg instanceof PacketPlayOutEntityDestroy) {
                            for (int id : (int[]) DESTROY_IDS_FIELD.get(msg)) {
                                view.tracked.remove(id);
                                Label label = labelsByOwnerEntityId.get(id);
                                if (label != null) {
                                    if (goneIds == null) goneIds = new ArrayList<>(6);
                                    goneIds.add(label.carrierId);
                                    goneIds.add(label.carrier2Id);
                                    goneIds.add(label.standId);
                                }
                            }
                        } else if (msg instanceof PacketPlayOutRespawn) {
                            view.tracked.clear(); // The client drops every entity when it changes world
                        }
                    } catch (Throwable ignored) {
                        // Better no title than a broken connection
                    }

                    super.write(ctx, msg, promise);

                    // Behind the packet that caused it, on this same thread, so the order is always right
                    try {
                        if (spawned != null && spawned.ownerHandle != view.handle) {
                            for (Packet<?> packet : spawnPackets(spawned)) ctx.write(packet);
                        }
                        if (goneIds != null) {
                            int[] ids = new int[goneIds.size()];
                            for (int i = 0; i < ids.length; i++) ids[i] = goneIds.get(i);
                            ctx.write(new PacketPlayOutEntityDestroy(ids));
                        }
                    } catch (Throwable ignored) {}
                }
            });
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    private void detach(Player player) {
        try {
            Channel channel = ((CraftPlayer) player).getHandle().playerConnection.networkManager.channel;
            if (channel != null && channel.pipeline().get(HANDLER_NAME) != null)
                channel.pipeline().remove(HANDLER_NAME);
        } catch (Throwable ignored) {}
    }
}
