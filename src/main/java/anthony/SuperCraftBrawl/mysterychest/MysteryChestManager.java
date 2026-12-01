package anthony.SuperCraftBrawl.mysterychest;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.gui.MysteryChestsGUI;
import anthony.SuperCraftBrawl.playerdata.PlayerData;
import net.md_5.bungee.api.ChatColor;
import net.minecraft.server.v1_8_R3.EntityArmorStand;
import net.minecraft.server.v1_8_R3.EnumParticle;
import net.minecraft.server.v1_8_R3.Packet;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityDestroy;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityMetadata;
import net.minecraft.server.v1_8_R3.PacketPlayOutSpawnEntityLiving;
import net.minecraft.server.v1_8_R3.PacketPlayOutWorldParticles;
import net.minecraft.server.v1_8_R3.WorldServer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.Random;

public class MysteryChestManager implements Listener {

    // The two hologram lines above the chest
    private static final double HOLOGRAM_X = 198.5, HOLOGRAM_Z = 652.5;
    private static final double TITLE_Y = 106.5, COUNT_Y = 106.2;

    // The title flashes purple 3 times (pink, purple, pink, purple, pink, purple, pink), a third of a second per
    // step, then holds pink for 2 seconds and repeats. A third of a second isn't a whole number of ticks, so the
    // steps last 7, 7 and 6 ticks in turn, which averages out to exactly 333 ms.
    private static final String TITLE_PINK = "&d&lMYSTERY CHEST";
    private static final String TITLE_PURPLE = "&5&lMYSTERY CHEST";
    private static final int TITLE_STEPS_PER_SECOND = 3;
    private static final int TITLE_BLINK_STEPS = 7;
    private static final int TITLE_PAUSE_STEPS = 5; // plus the last pink blink step: 6 steps, 2 seconds
    private static final int TITLE_CYCLE_TICKS = (TITLE_BLINK_STEPS + TITLE_PAUSE_STEPS) * 20 / TITLE_STEPS_PER_SECOND;
    private static final double TITLE_VIEW_DISTANCE_SQUARED = 64 * 64;

    // The portal swirl that always plays around the chest, same numbers as:
    // /particle portal 198.5 107 652.5 0.4 0.8 0.4 0.1 10
    private static final float PORTAL_X = 198.5f, PORTAL_Y = 107f, PORTAL_Z = 652.5f;
    private static final long PORTAL_PERIOD_TICKS = 5L;
    private static final double PORTAL_VIEW_DISTANCE_SQUARED = 40 * 40;

    private Core main;
    public boolean chestCanOpen = false;
    private final PacketPlayOutWorldParticles portalPacket;
    private BukkitTask portalTask;

    // The title is one packet-only stand shared by every player (same entity id on every client), so blinking it
    // is a single prebuilt metadata packet per step and nothing is kept per player. Built the first time it's needed.
    private PacketPlayOutSpawnEntityLiving titleSpawnPacket;
    private PacketPlayOutEntityMetadata titlePinkPacket, titlePurplePacket;
    private BukkitTask titleTask;

    /**
     * Which tier a chest dropped after a game is. Most are COMMON, and each better tier is rarer.
     * Indexed like ChestRarity.values(): COMMON, UNCOMMON, RARE, LEGENDARY (adds up to 100).
     */
    private static final int[] DROP_WEIGHTS = {70, 20, 8, 2};

    /** Built the first time a chest is opened, since the cosmetics are registered after this manager is created. */
    private MysteryChestLoot loot;
    private final Random random = new Random();

    public MysteryChestManager(Core main) {
        this.main = main;
        this.portalPacket = new PacketPlayOutWorldParticles(EnumParticle.PORTAL, false,
                PORTAL_X, PORTAL_Y, PORTAL_Z, 0.4f, 0.8f, 0.4f, 0.1f, 10);
        this.main.getServer().getPluginManager().registerEvents(this, main);
        startPortalParticles();
        startTitleBlink();
    }

    /** Shows the whole hologram (blinking title and the player's own count line) to a player in the lobby. */
    public void spawnHologram(Player player) {
        PlayerData data = main.getDataManager().getPlayerData(player);
        if (data == null) return;

        World lobby = main.getLobbyWorld();
        if (lobby == null) return;

        buildTitle(lobby);
        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(titleSpawnPacket);
        spawnCountStand(player, data, lobby);
    }

    /** Redraws the count line after the player's chests changed. */
    public void removeAndAddMysteryStand(Player player) {
        PlayerData data = main.getDataManager().getPlayerData(player);
        if (data == null) return;

        World lobby = main.getLobbyWorld();
        if (lobby == null) return;

        if (player.getWorld() != lobby) return;

        EntityArmorStand oldStand = main.msHologram.get(player);

        if (oldStand != null) {
            PacketPlayOutEntityDestroy destroyPacket = new PacketPlayOutEntityDestroy(oldStand.getId());
            ((CraftPlayer) player).getHandle().playerConnection.sendPacket(destroyPacket);
        }

        spawnCountStand(player, data, lobby);
    }

    private void spawnCountStand(Player player, PlayerData data, World lobby) {
        EntityArmorStand stand = newStand(((CraftWorld) lobby).getHandle(), COUNT_Y, main.color(hologramLine(player)));
        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(new PacketPlayOutSpawnEntityLiving(stand));
        main.msHologram.put(player, stand);
    }

    private EntityArmorStand newStand(WorldServer world, double y, String name) {
        EntityArmorStand stand = new EntityArmorStand(world);

        stand.setLocation(HOLOGRAM_X, y, HOLOGRAM_Z, 0, 0);
        stand.setCustomName(name);
        stand.setCustomNameVisible(true);
        stand.setGravity(false);
        stand.setInvisible(true);
        return stand;
    }

    /**
     * Builds the shared title once. The spawn packet reads its stand live and the metadata packets read theirs when
     * they're sent, so each packet gets a stand of its own that is never changed afterwards.
     */
    private void buildTitle(World lobby) {
        if (titleSpawnPacket != null) return;

        WorldServer world = ((CraftWorld) lobby).getHandle();
        EntityArmorStand shown = newStand(world, TITLE_Y, main.color(TITLE_PINK));
        EntityArmorStand pink = newStand(world, TITLE_Y, main.color(TITLE_PINK));
        EntityArmorStand purple = newStand(world, TITLE_Y, main.color(TITLE_PURPLE));

        titlePinkPacket = new PacketPlayOutEntityMetadata(shown.getId(), pink.getDataWatcher(), true);
        titlePurplePacket = new PacketPlayOutEntityMetadata(shown.getId(), purple.getDataWatcher(), true);
        titleSpawnPacket = new PacketPlayOutSpawnEntityLiving(shown);
    }

    private void startTitleBlink() {
        titleTask = new BukkitRunnable() {
            private int tick = 0;
            private boolean purple = false;

            @Override
            public void run() {
                if (titleSpawnPacket == null) return; // nobody has been shown it yet

                // Steps 0 to 6 are pink, purple, pink, purple, pink, purple, pink, the rest is the pause (pink)
                int step = tick * TITLE_STEPS_PER_SECOND / 20;
                tick = (tick + 1) % TITLE_CYCLE_TICKS;
                boolean wantPurple = step < TITLE_BLINK_STEPS && step % 2 == 1;

                if (wantPurple == purple) return;
                purple = wantPurple;
                sendToLobbyPlayersNear(purple ? titlePurplePacket : titlePinkPacket,
                        HOLOGRAM_X, TITLE_Y, HOLOGRAM_Z, TITLE_VIEW_DISTANCE_SQUARED);
            }
        }.runTaskTimer(main, 20L, 1L);
    }

    /** Replays the portal particles around the chest for everyone in the lobby close enough to see them. */
    private void startPortalParticles() {
        portalTask = new BukkitRunnable() {
            @Override
            public void run() {
                sendToLobbyPlayersNear(portalPacket, PORTAL_X, PORTAL_Y, PORTAL_Z, PORTAL_VIEW_DISTANCE_SQUARED);
            }
        }.runTaskTimer(main, 20L, PORTAL_PERIOD_TICKS);
    }

    private void sendToLobbyPlayersNear(Packet<?> packet, double x, double y, double z, double maxDistanceSquared) {
        World lobby = main.getLobbyWorld();
        if (lobby == null) return;

        for (Player player : lobby.getPlayers()) {
            Location at = player.getLocation();
            double dx = at.getX() - x;
            double dy = at.getY() - y;
            double dz = at.getZ() - z;

            if (dx * dx + dy * dy + dz * dz <= maxDistanceSquared)
                ((CraftPlayer) player).getHandle().playerConnection.sendPacket(packet);
        }
    }

    public void shutdown() {
        if (portalTask != null) {
            portalTask.cancel();
            portalTask = null;
        }
        if (titleTask != null) {
            titleTask.cancel();
            titleTask = null;
        }
    }

    /** The second hologram line above the lobby chest, e.g. "3 to open!": how many chests they own. */
    public String hologramLine(Player player) {
        ChestStorage storage = main.getChestStorage();
        int owned = storage == null ? 0 : storage.getTotalChests(player);
        return "&a" + owned + " &rto open!";
    }

    /**
     * Gives the player one chest of a random tier and tells them. Used by everything that finds the
     * player a chest (after a game, fishing): COMMON is far more likely than the rest, and every tier
     * has a chance. The caller decides whether anything is found at all. Main thread only.
     * <p>
     * If chests can't be saved right now the player gets the price of a COMMON chest in tokens
     * instead, so a one-time reward is never lost.
     *
     * @param prefix the colored "(!)" the message starts with, e.g. "&3&l(!)"
     */
    public void giveRandomChest(Player player, String prefix) {
        ChestStorage storage = main.getChestStorage();
        ChestRarity tier = rollDropTier();

        if (storage != null && storage.isEnabled() && storage.giveChest(player, tier)) {
            player.sendMessage(main.color(prefix + " &rYou have found a " + tier.boldLabel() + " &rMysteryChest! "
                    + "&7Open it at the MysteryChest in the lobby."));
            removeAndAddMysteryStand(player); // the "N to open!" count just went up (does nothing outside the lobby)
            return;
        }

        PlayerData data = main.getDataManager().getPlayerData(player);
        if (data == null) return;
        data.tokens += ChestRarity.COMMON.cost;
        main.getDataManager().saveData(data);
        player.sendMessage(main.color(prefix + " &rMysteryChests are unavailable right now, so you received &e"
                + ChestRarity.COMMON.cost + " Tokens &rinstead."));
    }

    private ChestRarity rollDropTier() {
        int total = 0;
        for (int weight : DROP_WEIGHTS)
            total += weight;

        int roll = random.nextInt(total);
        ChestRarity[] tiers = ChestRarity.values();
        for (int i = 0; i < tiers.length; i++) {
            if (roll < DROP_WEIGHTS[i])
                return tiers[i];
            roll -= DROP_WEIGHTS[i];
        }
        return ChestRarity.COMMON;
    }

    @EventHandler
    public void mysteryChest(PlayerInteractEvent e) {
        Player player = e.getPlayer();

        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (e.getClickedBlock() == null) return;
        if (e.getClickedBlock().getType() != Material.CHEST) return;

        if (player.getWorld() == main.getLobbyWorld()) {
            e.setCancelled(true);

            if (!chestCanOpen) {
                new MysteryChestsGUI(main, e.getClickedBlock().getLocation()).inv.open(player);
            } else {
                player.sendMessage("" + ChatColor.LIGHT_PURPLE + ChatColor.BOLD + "(!) " + ChatColor.RESET
                        + "This MysteryChest is already in use!");
            }
        }
    }

    /**
     * Buys one chest of this tier with tokens and saves it to the player's chests. It is not
     * opened: they open it later by left-clicking it in the menu.
     *
     * @return false if nothing was bought (and nothing was taken)
     */
    public boolean buyChest(Player player, ChestRarity tier) {
        ChestStorage storage = main.getChestStorage();
        if (storage == null || !storage.isEnabled()) {
            player.sendMessage(main.color("&c&l(!) &rMysteryChests are unavailable right now, try again later."));
            return false;
        }

        PlayerData data = main.getDataManager().getPlayerData(player);
        if (data == null) return false;

        if (data.tokens < tier.cost) {
            player.sendMessage(main.color("&c&l(!) &rYou need &e" + tier.cost + " Tokens &rto buy a "
                    + tier.boldLabel() + " &rMysteryChest!"));
            return false;
        }

        // Save the chest first, so a storage problem can never cost them tokens for nothing
        if (!storage.giveChest(player, tier)) {
            player.sendMessage(main.color("&c&l(!) &rSomething went wrong buying that chest, you were not charged."));
            return false;
        }

        data.tokens -= tier.cost;
        main.getDataManager().saveData(data);
        main.getScoreboardManager().lobbyBoard(player);
        removeAndAddMysteryStand(player); // the "N to open!" count just went up

        player.sendMessage(main.color("&9&l(!) &rYou bought a " + tier.boldLabel() + " &rMysteryChest for &e"
                + tier.cost + " Tokens&r! &7Left-click it in the menu to open it."));
        return true;
    }

    /**
     * Opens one chest of this tier that the player owns (bought, or dropped after a game): rolls the
     * prize and gives it straight away, then plays the reveal. Because the prize is given before the
     * animation starts, nothing can be lost if the player leaves halfway through.
     *
     * @return false if nothing was opened (and nothing was taken)
     */
    public boolean openChest(Player player, Location chestBlock, ChestRarity tier) {
        ChestStorage storage = main.getChestStorage();
        if (storage == null || !storage.isEnabled()) {
            player.sendMessage(main.color("&c&l(!) &rMysteryChests are unavailable right now, try again later."));
            return false;
        }

        PlayerData data = main.getDataManager().getPlayerData(player);
        if (data == null) return false;

        if (storage.getChests(player, tier) <= 0) {
            player.sendMessage(main.color("&c&l(!) &rNo chests to open! Buy some first by right-clicking"));
            return false;
        }

        if (chestCanOpen) {
            player.sendMessage(main.color("&c&l(!) &rPlease wait, a chest is already opening."));
            return false;
        }

        if (!storage.takeChest(player, tier)) return false;

        ChestReward reward;
        try {
            reward = getLoot().open(player, data, tier);
        } catch (Throwable t) {
            // Nothing is given if the roll fails, so give the chest back
            storage.giveChest(player, tier);
            main.getLogger().warning("[MysteryChests] Rolling a " + tier + " chest for " + player.getName() + " failed: " + t);
            t.printStackTrace();
            player.sendMessage(main.color("&c&l(!) &rSomething went wrong opening that chest, you still have it."));
            return false;
        }

        chestCanOpen = true;
        main.getDataManager().saveData(data);
        main.getScoreboardManager().lobbyBoard(player);
        removeAndAddMysteryStand(player); // the "N to open!" count just went down

        if (tier.broadcastsOpening()) {
            Bukkit.broadcastMessage(main.color("&9&l(!) &e" + player.getName() + " &ris opening a "
                    + tier.boldLabel() + " &rMysteryChest!"));
        }

        // nice display location centered above the block
        Location displayLoc = new Location(player.getWorld(),
                chestBlock.getX() + 0.5, chestBlock.getY() + 1.0, chestBlock.getZ() + 0.5);
        try {
            new MysteryChestAnimation(main, player, reward, displayLoc).start();
        } catch (Throwable t) {
            // The prize is already theirs, so skip the show rather than lose it
            chestCanOpen = false;
            main.getLogger().warning("[MysteryChests] Reveal animation failed for " + player.getName() + ": " + t);
            t.printStackTrace();
            reward.announce(main, player);
        }
        return true;
    }

    private MysteryChestLoot getLoot() {
        if (loot == null)
            loot = new MysteryChestLoot(main.getCosmeticManager().registry());
        return loot;
    }

}
