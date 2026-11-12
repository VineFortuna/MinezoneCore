package anthony.SuperCraftBrawl.cosmetics;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.cosmetics.fx.GadgetShows;
import anthony.SuperCraftBrawl.cosmetics.fx.Show;
import anthony.SuperCraftBrawl.cosmetics.fx.ShowRunner;
import anthony.SuperCraftBrawl.cosmetics.fx.WorldStage;
import net.minecraft.server.v1_8_R3.EnumParticle;
import net.minecraft.server.v1_8_R3.IChatBaseComponent;
import net.minecraft.server.v1_8_R3.PacketPlayOutChat;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Right-click behavior of the lobby gadgets won from MysteryChests (see GadgetKind). They only work in
 * the lobby, share one short cooldown per player, and never touch a block or hurt anyone.
 * <p>
 * Per-player state (the cooldown, a running Disco Ball) is dropped when the player leaves, and every
 * Disco Ball is ended when the plugin shuts down.
 */
public class ChestGadgets implements Listener {

    private static final Color[] FIREWORK_COLORS = {Color.RED, Color.ORANGE, Color.YELLOW, Color.LIME, Color.AQUA,
            Color.BLUE, Color.PURPLE, Color.FUCHSIA, Color.WHITE};
    private static final FireworkEffect.Type[] FIREWORK_TYPES = {FireworkEffect.Type.BALL_LARGE, FireworkEffect.Type.STAR,
            FireworkEffect.Type.BURST};

    private final Core main;
    private final Random random = new Random();
    private final Map<UUID, Long> readyAt = new HashMap<>();
    private final Map<UUID, ShowRunner> discos = new HashMap<>();

    public ChestGadgets(Core main) {
        this.main = main;
        main.getServer().getPluginManager().registerEvents(this, main);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK)
            return;

        GadgetKind kind = GadgetKind.of(event.getItem());
        if (kind == null)
            return;

        // Never let a gadget place its block or launch a real firework
        event.setCancelled(true);

        Player player = event.getPlayer();
        if (!main.isInLobby(player) || player.getGameMode() == org.bukkit.GameMode.SPECTATOR)
            return;

        long now = System.currentTimeMillis();
        Long ready = readyAt.get(player.getUniqueId());
        if (ready != null && now < ready) {
            sendActionBar(player, "&c&l(!) &rWait &e" + String.format("%.1f", (ready - now) / 1000.0) + "s");
            return;
        }

        if (use(kind, player))
            readyAt.put(player.getUniqueId(), now + kind.cooldownTicks * 50L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        readyAt.remove(uuid);

        ShowRunner disco = discos.remove(uuid);
        if (disco != null)
            disco.end();
    }

    /** Called when the plugin shuts down: ends every Disco Ball so its floating item doesn't get saved with the world. */
    public void shutdown() {
        for (ShowRunner disco : new java.util.ArrayList<>(discos.values()))
            disco.end();
        discos.clear();
        readyAt.clear();
    }

    /** @return true if it was used (and so starts its cooldown) */
    private boolean use(GadgetKind kind, Player player) {
        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection().normalize();

        switch (kind) {
            case PARTY_POPPER:
                startShow(player, GadgetShows.partyPopper(eye, direction), 40);
                return true;
            case RAINBOW_WAND:
                startShow(player, GadgetShows.rainbowBeam(eye, direction), 20);
                return true;
            case BUBBLE_WAND:
                startShow(player, GadgetShows.bubbles(eye, direction), 120);
                return true;
            case FIREWORK_LAUNCHER:
                launchFirework(player);
                return true;
            case BLINK_STAFF:
                return blink(player, direction);
            case DISCO_BALL:
                return startDisco(player);
            default:
                return false;
        }
    }

    private ShowRunner startShow(final Player owner, Show show, int maxTicks) {
        final World world = owner.getWorld();
        ShowRunner runner = new ShowRunner(main, new WorldStage(world), show, maxTicks,
                () -> owner.isOnline() && owner.getWorld() == world);
        runner.begin();
        return runner;
    }

    private boolean startDisco(final Player owner) {
        final UUID uuid = owner.getUniqueId();
        if (discos.containsKey(uuid)) {
            sendActionBar(owner, "&c&l(!) &rYour Disco Ball is already running!");
            return false;
        }

        Location at = owner.getLocation();
        final World world = owner.getWorld();
        Show show = GadgetShows.discoBall(at.getX(), at.getY() + 3.6, at.getZ(), at.getY(), new Runnable() {
            @Override
            public void run() {
                discos.remove(uuid);
            }
        });

        // Ends if its owner leaves the lobby, and after at most 11 seconds
        ShowRunner runner = new ShowRunner(main, new WorldStage(world), show, 220,
                () -> owner.isOnline() && owner.getWorld() == world && main.isInLobby(owner));
        discos.put(uuid, runner);
        runner.begin();
        return true;
    }

    /** A rocket that flies straight up from the player and bursts high above, in a random color pattern. */
    private void launchFirework(Player player) {
        Location at = player.getLocation().add(0, 1, 0);
        Firework firework = (Firework) player.getWorld().spawnEntity(at, EntityType.FIREWORK);
        FireworkMeta meta = firework.getFireworkMeta();
        meta.setPower(2);
        meta.addEffect(FireworkEffect.builder()
                .with(FIREWORK_TYPES[random.nextInt(FIREWORK_TYPES.length)])
                .withColor(FIREWORK_COLORS[random.nextInt(FIREWORK_COLORS.length)],
                        FIREWORK_COLORS[random.nextInt(FIREWORK_COLORS.length)])
                .withFade(FIREWORK_COLORS[random.nextInt(FIREWORK_COLORS.length)])
                .trail(true)
                .flicker(true)
                .build());
        firework.setFireworkMeta(meta);
        player.getWorld().playSound(at, Sound.FIREWORK_LAUNCH, 1f, 1f);
    }

    /** Teleports the player up to six blocks the way they are looking, stopping short of any wall. */
    private boolean blink(Player player, Vector direction) {
        if (player.isInsideVehicle()) {
            sendActionBar(player, "&c&l(!) &rYou can't blink while riding!");
            return false;
        }

        Location start = player.getLocation();
        Location best = null;
        for (double distance = 0.5; distance <= 6.01; distance += 0.5) {
            Location probe = start.clone().add(direction.clone().multiply(distance));
            if (probe.getBlock().getType().isSolid() || probe.clone().add(0, 1, 0).getBlock().getType().isSolid())
                break;
            best = probe;
        }

        if (best == null) {
            player.playSound(start, Sound.NOTE_BASS, 1f, 0.5f);
            sendActionBar(player, "&c&l(!) &rSomething is in the way!");
            return false;
        }

        ParticleHelper.play(start.clone().add(0, 1, 0), EnumParticle.PORTAL, 0.3f, 0.5f, 0.3f, 0.6f, 25);
        best.setYaw(start.getYaw());
        best.setPitch(start.getPitch());
        player.teleport(best);
        player.setFallDistance(0);
        ParticleHelper.play(best.clone().add(0, 1, 0), EnumParticle.PORTAL, 0.3f, 0.5f, 0.3f, 0.6f, 25);
        start.getWorld().playSound(start, Sound.ENDERMAN_TELEPORT, 0.8f, 1.3f);
        best.getWorld().playSound(best, Sound.ENDERMAN_TELEPORT, 0.8f, 1.6f);
        return true;
    }

    private void sendActionBar(Player player, String message) {
        PacketPlayOutChat packet = new PacketPlayOutChat(
                IChatBaseComponent.ChatSerializer.a("{\"text\":\"" + main.color(message) + "\"}"), (byte) 2);
        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(packet);
    }
}
