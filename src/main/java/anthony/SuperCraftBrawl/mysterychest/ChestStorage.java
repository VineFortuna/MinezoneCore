package anthony.SuperCraftBrawl.mysterychest;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.cosmetics.CosmeticType;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/**
 * Everything MysteryChests remember about a player, in their own MySQL tables (same connection as
 * PlayerData), so adding a new chest cosmetic or tier never needs a new PlayerData column:
 * <ul>
 *   <li>which cosmetics they have won from chests (permanent)</li>
 *   <li>how many chests of each tier they own, i.e. the ones dropped after a game</li>
 * </ul>
 * Same approach as the Battle Pass unlocks: both are loaded lazily and synchronously the first
 * time they are asked for, because CosmeticManager checks isUnlocked() on join to re-equip cosmetics.
 * Writes go to a single background thread. Nothing here can stop the plugin from starting: if the
 * tables cannot be created the manager stays disabled and chests simply cannot be opened.
 */
public class ChestStorage implements Listener {

    private static final String TABLE = "scb_mysterychest_unlocks";
    private static final String CHESTS_TABLE = "scb_mysterychest_chests";

    private final Core main;
    private final Map<UUID, Set<String>> unlocks = new ConcurrentHashMap<>();
    /** Owned chests per tier for each online player. Only touched from the main thread. */
    private final Map<UUID, Map<ChestRarity, Integer>> chests = new ConcurrentHashMap<>();
    private final ExecutorService dbThread;
    private boolean enabled = false;

    public ChestStorage(Core main) {
        this.main = main;
        this.dbThread = Executors.newSingleThreadExecutor(new ThreadFactory() {
            @Override
            public Thread newThread(Runnable runnable) {
                Thread thread = new Thread(runnable, "MinezoneCore-MysteryChest-DB");
                thread.setDaemon(true);
                return thread;
            }
        });

        try {
            ensureTable();
            enabled = true;
        } catch (Exception e) {
            main.getLogger().severe("[MysteryChests] Could not create the MysteryChest tables, MysteryChests are disabled: " + e.getMessage());
            e.printStackTrace();
            return;
        }

        main.getServer().getPluginManager().registerEvents(this, main);
        convertOldChests();
    }

    /**
     * One-time conversion of the old PlayerData.MysteryChests counter: every old chest (online or offline
     * players, from any source) becomes a COMMON chest, then the old counter is zeroed. Runs on every
     * start, but after the first time nothing is left to convert. Both statements run in one transaction,
     * so a failure can never convert chests without zeroing them (which would give them twice next start).
     * Never throws: if it fails the old counters stay as they were and it is tried again next start.
     */
    private void convertOldChests() {
        Connection c = null;
        boolean autoCommit = true;
        try {
            c = connection();
            autoCommit = c.getAutoCommit();
            c.setAutoCommit(false);
            int converted;
            try (Statement st = c.createStatement()) {
                converted = st.executeUpdate("INSERT INTO " + CHESTS_TABLE + " (uuid, tier, amount) " +
                        "SELECT UUID, '" + ChestRarity.COMMON.name() + "', MysteryChests FROM PlayerData WHERE MysteryChests > 0 " +
                        "ON DUPLICATE KEY UPDATE amount = amount + VALUES(amount)");
                st.executeUpdate("UPDATE PlayerData SET MysteryChests = 0 WHERE MysteryChests > 0");
            }
            c.commit();

            // Players already online (e.g. after /reload) still hold the old count in memory,
            // which their next save would write back, so clear it there too.
            if (converted > 0 && main.getDataManager() != null) {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    anthony.SuperCraftBrawl.playerdata.PlayerData data = main.getDataManager().getPlayerData(online);
                    if (data != null)
                        data.mysteryChests = 0;
                }
            }
            if (converted > 0)
                main.getLogger().info("[MysteryChests] Converted the old chests of " + converted + " player(s) into COMMON chests.");
        } catch (Throwable t) {
            main.getLogger().severe("[MysteryChests] Could not convert the old chests, will try again next start: " + t);
            try {
                if (c != null)
                    c.rollback();
            } catch (SQLException ignored) {
            }
        } finally {
            try {
                if (c != null)
                    c.setAutoCommit(autoCommit);
            } catch (SQLException ignored) {
            }
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Called from onDisable so the writer thread doesn't outlive the plugin. Queued saves still finish. */
    public void shutdown() {
        dbThread.shutdown();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        // Nothing to save: every change is written as soon as it happens.
        unlocks.remove(event.getPlayer().getUniqueId());
        chests.remove(event.getPlayer().getUniqueId());
    }

    // ---------------------------------------------------------------- owned chests

    /** Main thread only. How many chests of this tier they own (0 if their data could not be loaded). */
    public int getChests(Player player, ChestRarity tier) {
        Map<ChestRarity, Integer> owned = getOwned(player);
        if (owned == null)
            return 0;
        Integer count = owned.get(tier);
        return count == null ? 0 : count;
    }

    /** Main thread only. How many chests they own in total, across all tiers. */
    public int getTotalChests(Player player) {
        int total = 0;
        for (ChestRarity tier : ChestRarity.values())
            total += getChests(player, tier);
        return total;
    }

    /** Main thread only. Adds one chest of this tier. False (nothing changed) if storage is not available. */
    public boolean giveChest(Player player, ChestRarity tier) {
        return giveChests(player, tier, 1);
    }

    /** Main thread only. Adds several chests of this tier. False (nothing changed) if storage is not available. */
    public boolean giveChests(Player player, ChestRarity tier, int amount) {
        if (!enabled || amount <= 0)
            return false;
        Map<ChestRarity, Integer> owned = getOwned(player);
        if (owned == null)
            return false;

        int count = getChests(player, tier) + amount;
        owned.put(tier, count);
        saveChests(player.getUniqueId(), tier, count);
        return true;
    }

    /** Main thread only. Spends one chest of this tier. False (nothing changed) if they have none. */
    public boolean takeChest(Player player, ChestRarity tier) {
        if (!enabled)
            return false;
        Map<ChestRarity, Integer> owned = getOwned(player);
        int count = getChests(player, tier);
        if (owned == null || count <= 0)
            return false;

        owned.put(tier, count - 1);
        saveChests(player.getUniqueId(), tier, count - 1);
        return true;
    }

    /** Null if the database could not be read: callers must not guess 0, or a save would wipe the real count. */
    private Map<ChestRarity, Integer> getOwned(Player player) {
        UUID uuid = player.getUniqueId();
        Map<ChestRarity, Integer> owned = chests.get(uuid);
        if (owned != null)
            return owned;
        if (!enabled)
            return null;

        owned = new EnumMap<>(ChestRarity.class);
        try (PreparedStatement ps = connection().prepareStatement(
                "SELECT tier, amount FROM " + CHESTS_TABLE + " WHERE uuid=?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    try {
                        owned.put(ChestRarity.valueOf(rs.getString("tier")), rs.getInt("amount"));
                    } catch (IllegalArgumentException ignored) {
                        // a tier that no longer exists - skip it
                    }
                }
            }
        } catch (SQLException e) {
            main.getLogger().warning("[MysteryChests] Failed to load owned chests for " + uuid + ": " + e.getMessage());
            return null; // not cached, so the next check tries the database again
        }

        // Only cache for players who are still online, or the entry would never be removed
        if (player.isOnline())
            chests.put(uuid, owned);
        return owned;
    }

    private void saveChests(final UUID uuid, final ChestRarity tier, final int amount) {
        dbThread.execute(new Runnable() {
            @Override
            public void run() {
                try (PreparedStatement ps = connection().prepareStatement(
                        "INSERT INTO " + CHESTS_TABLE + " (uuid, tier, amount) VALUES (?,?,?) " +
                                "ON DUPLICATE KEY UPDATE amount = VALUES(amount)")) {
                    ps.setString(1, uuid.toString());
                    ps.setString(2, tier.name());
                    ps.setInt(3, amount);
                    ps.executeUpdate();
                } catch (SQLException e) {
                    main.getLogger().warning("[MysteryChests] Failed to save " + tier + " chest count (" + amount + ") for " + uuid + ": " + e.getMessage());
                }
            }
        });
    }

    /** Main thread only. */
    public boolean hasCosmetic(Player player, CosmeticType type, String cosmeticId) {
        return enabled && getUnlocks(player).contains(key(type, cosmeticId));
    }

    /** Main thread only. Permanently unlocks a cosmetic and saves it in the background. */
    public void unlockCosmetic(Player player, CosmeticType type, String cosmeticId) {
        if (!enabled)
            return;

        final String key = key(type, cosmeticId);
        if (!getUnlocks(player).add(key))
            return;

        final UUID uuid = player.getUniqueId();
        dbThread.execute(new Runnable() {
            @Override
            public void run() {
                try (PreparedStatement ps = connection().prepareStatement(
                        "INSERT IGNORE INTO " + TABLE + " (uuid, cosmetic_key) VALUES (?,?)")) {
                    ps.setString(1, uuid.toString());
                    ps.setString(2, key);
                    ps.executeUpdate();
                } catch (SQLException e) {
                    main.getLogger().warning("[MysteryChests] Failed to save unlock " + key + " for " + uuid + ": " + e.getMessage());
                }
            }
        });
    }

    private static String key(CosmeticType type, String cosmeticId) {
        return type.name() + ":" + cosmeticId;
    }

    private Set<String> getUnlocks(Player player) {
        UUID uuid = player.getUniqueId();
        Set<String> keys = unlocks.get(uuid);
        if (keys != null)
            return keys;

        keys = ConcurrentHashMap.newKeySet();
        try (PreparedStatement ps = connection().prepareStatement(
                "SELECT cosmetic_key FROM " + TABLE + " WHERE uuid=?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    keys.add(rs.getString("cosmetic_key"));
            }
        } catch (SQLException e) {
            main.getLogger().warning("[MysteryChests] Failed to load unlocks for " + uuid + ": " + e.getMessage());
            return new HashSet<>(); // not cached, so the next check tries the database again
        }

        // Only cache for players who are still online, or the entry would never be removed
        if (player.isOnline())
            unlocks.put(uuid, keys);
        return keys;
    }

    private Connection connection() throws SQLException {
        Connection c = main.getDatabaseManager().getConnection();
        if (c == null)
            throw new SQLException("MySQL is not connected");
        return c;
    }

    private void ensureTable() throws SQLException {
        try (Statement st = connection().createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS " + TABLE + " (" +
                    "  uuid         VARCHAR(36) NOT NULL," +
                    "  cosmetic_key VARCHAR(64) NOT NULL," +
                    "  unlocked_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                    "  PRIMARY KEY (uuid, cosmetic_key)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8;");

            st.execute("CREATE TABLE IF NOT EXISTS " + CHESTS_TABLE + " (" +
                    "  uuid   VARCHAR(36) NOT NULL," +
                    "  tier   VARCHAR(16) NOT NULL," +
                    "  amount INT NOT NULL DEFAULT 0," +
                    "  PRIMARY KEY (uuid, tier)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8;");
        }
    }
}
