package anthony.SuperCraftBrawl.mysterychest;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.gui.MysteryChestsGUI;
import anthony.SuperCraftBrawl.playerdata.PlayerData;
import net.md_5.bungee.api.ChatColor;
import net.minecraft.server.v1_8_R3.EntityArmorStand;
import net.minecraft.server.v1_8_R3.PacketPlayOutEntityDestroy;
import net.minecraft.server.v1_8_R3.PacketPlayOutSpawnEntityLiving;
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

import java.util.Random;

public class MysteryChestManager implements Listener {

    private Core main;
    public boolean chestCanOpen = false;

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
        this.main.getServer().getPluginManager().registerEvents(this, main);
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

        Location loc = new Location(lobby, 198.5, 105.2, 650.5);

        WorldServer worldServer = ((CraftWorld) lobby).getHandle();
        EntityArmorStand newStand = new EntityArmorStand(worldServer);

        newStand.setLocation(loc.getX(), loc.getY(), loc.getZ(), 0, 0);
        newStand.setCustomName(main.color(hologramLine(player)));
        newStand.setCustomNameVisible(true);
        newStand.setGravity(false);
        newStand.setInvisible(true);

        PacketPlayOutSpawnEntityLiving spawnPacket = new PacketPlayOutSpawnEntityLiving(newStand);
        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(spawnPacket);

        main.msHologram.put(player, newStand);
    }
}
