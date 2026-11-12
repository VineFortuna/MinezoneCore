package anthony.SuperCraftBrawl.rewards;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.mysterychest.ChestRarity;
import anthony.SuperCraftBrawl.mysterychest.ChestStorage;
import anthony.SuperCraftBrawl.playerdata.PlayerData;
import anthony.SuperCraftBrawl.ranks.Rank;
import org.bukkit.Sound;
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
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/**
 * The reward ranked players (VIP, PRO, LEGENDARY) can claim once a month for supporting the server.
 * "A month" is a calendar month: it can be claimed again from the 1st.
 * <p>
 * Which month each online player last claimed in is kept in its own MySQL table. Like the other
 * stores it is loaded lazily and synchronously the first time it's needed and written on a
 * background thread. If the table can't be created the rewards just stay unavailable: nothing here
 * can stop the plugin from starting.
 */
public class SupporterRewards implements Listener {

    /** What one level of reward gives each month. */
    public static final class Tier {
        /** The supporter rank this reward belongs to (staff and media get the LEGENDARY one). */
        public final Rank rank;
        public final int tokens;
        public final int exp;
        public final int rareChests;
        public final int legendaryChests;

        Tier(Rank rank, int tokens, int exp, int rareChests, int legendaryChests) {
            this.rank = rank;
            this.tokens = tokens;
            this.exp = exp;
            this.rareChests = rareChests;
            this.legendaryChests = legendaryChests;
        }
    }

    public enum Status {
        /** Not a ranked supporter, so there is nothing to claim. */
        NO_RANK,
        /** Already claimed this month. */
        CLAIMED,
        /** Can't be claimed right now (storage problem). */
        UNAVAILABLE,
        READY
    }

    private static final Tier[] TIERS = {
            new Tier(Rank.VIP, 100, 250, 2, 1),
            new Tier(Rank.PRO, 250, 500, 4, 3),
            new Tier(Rank.LEGENDARY, 500, 1000, 5, 5)
    };

    private static final String TABLE = "scb_supporter_rewards";

    private final Core core;
    /** The month ("2026-11") each online player last claimed in, or "" if never. Main thread only. */
    private final Map<UUID, String> lastClaimed = new ConcurrentHashMap<>();
    private final ExecutorService dbThread;
    private boolean enabled = false;

    public SupporterRewards(Core core) {
        this.core = core;
        this.dbThread = Executors.newSingleThreadExecutor(new ThreadFactory() {
            @Override
            public Thread newThread(Runnable runnable) {
                Thread thread = new Thread(runnable, "MinezoneCore-SupporterRewards-DB");
                thread.setDaemon(true);
                return thread;
            }
        });

        try {
            ensureTable();
            enabled = true;
        } catch (Exception e) {
            core.getLogger().severe("[SupporterRewards] Could not create the table, supporter rewards are disabled: " + e.getMessage());
            e.printStackTrace();
            return;
        }

        core.getServer().getPluginManager().registerEvents(this, core);
    }

    /** Called from onDisable so the writer thread doesn't outlive the plugin. Queued saves still finish. */
    public void shutdown() {
        dbThread.shutdown();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        lastClaimed.remove(event.getPlayer().getUniqueId());
    }

    // ---------------------------------------------------------------- what a player can claim

    /**
     * Ranks that get the LEGENDARY reward without buying it: the staff team from TRAINEE upwards (the
     * moderation ladder, leadership, QA, builders) and MEDIA. PARTNER ("not staff") and TW (tournament
     * winners) are left out on purpose.
     */
    private static final Set<Rank> LEGENDARY_PERK_RANKS = EnumSet.of(
            Rank.TRAINEE, Rank.MODERATOR, Rank.SR_MODERATOR, Rank.ADMIN, Rank.DEVELOPER, Rank.SUPERVISOR,
            Rank.OWNER, Rank.STAFF_MANAGER, Rank.DIRECTOR, Rank.HR, Rank.SUPREME,
            Rank.QA, Rank.BUILDER, Rank.MEDIA);

    /** The reward for this rank, or null if it doesn't get one. */
    public static Tier tierOf(Rank rank) {
        if (rank == null)
            return null;

        Rank rewardRank = LEGENDARY_PERK_RANKS.contains(rank) ? Rank.LEGENDARY : rank;
        for (Tier tier : TIERS) {
            if (tier.rank == rewardRank)
                return tier;
        }
        return null;
    }

    /** The reward for this player's rank, or null if they have none. */
    public Tier tierOf(Player player) {
        PlayerData data = core.getDataManager().getPlayerData(player);
        return data == null ? null : tierOf(data.getRank());
    }

    public Status status(Player player) {
        Tier tier = tierOf(player);
        if (tier == null)
            return Status.NO_RANK;

        ChestStorage chests = core.getChestStorage();
        String last = enabled ? getLastClaimed(player) : null;
        if (chests == null || !chests.isEnabled() || last == null)
            return Status.UNAVAILABLE;

        return last.equals(currentMonth()) ? Status.CLAIMED : Status.READY;
    }

    /** Milliseconds until the 1st of next month, when it can be claimed again. */
    public long millisUntilReset() {
        long next = YearMonth.now().plusMonths(1).atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        return Math.max(0L, next - System.currentTimeMillis());
    }

    // ---------------------------------------------------------------- claiming

    /** Called when a player clicks the supporter reward in the Rewards menu. */
    public void claim(Player player) {
        PlayerData data = core.getDataManager().getPlayerData(player);
        if (data == null) return;

        switch (status(player)) {
            case NO_RANK:
                player.sendMessage(core.color("&c&l(!) &rYou need the rank " + Rank.VIP.getTag() + "&r, "
                        + Rank.PRO.getTag() + " &ror " + Rank.LEGENDARY.getTag() + " &rto claim this! Get one at &e/store"));
                player.playSound(player.getLocation(), Sound.NOTE_BASS, 1f, 0.5f);
                return;
            case CLAIMED:
                player.sendMessage(core.color("&c&l(!) &rYou already claimed your supporter reward this month!"));
                player.sendMessage(core.color("&rNext reward available in: &a" + core.formatCooldown(millisUntilReset())));
                player.playSound(player.getLocation(), Sound.NOTE_BASS, 1f, 0.5f);
                return;
            case UNAVAILABLE:
                player.sendMessage(core.color("&c&l(!) &rSupporter rewards are unavailable right now, try again later."));
                return;
            default:
                break;
        }

        Tier tier = tierOf(data.getRank());
        ChestStorage chests = core.getChestStorage();

        // The chests go first: if they can't be saved, nothing else is given and the claim stays available
        if (!chests.giveChests(player, ChestRarity.RARE, tier.rareChests)
                || !chests.giveChests(player, ChestRarity.LEGENDARY, tier.legendaryChests)) {
            player.sendMessage(core.color("&c&l(!) &rSupporter rewards are unavailable right now, try again later."));
            return;
        }

        // Mark it claimed straight away, so nothing can claim it twice
        String month = currentMonth();
        lastClaimed.put(player.getUniqueId(), month);
        saveClaim(player.getUniqueId(), month);

        player.sendMessage(core.color("&8&m------------------------------"));
        player.sendMessage(core.color("&6&l★ SUPPORTER REWARD CLAIMED! ★"));
        player.sendMessage(core.color(""));
        player.sendMessage(core.color("&a+" + tier.tokens + " Tokens"));
        player.sendMessage(core.color("&a+" + tier.exp + " EXP"));
        player.sendMessage(core.color("&a+" + tier.rareChests + " " + ChestRarity.RARE.boldLabel() + " &aMysteryChest"
                + (tier.rareChests == 1 ? "" : "s")));
        player.sendMessage(core.color("&a+" + tier.legendaryChests + " " + ChestRarity.LEGENDARY.boldLabel()
                + " &aMysteryChest" + (tier.legendaryChests == 1 ? "" : "s")));
        player.sendMessage(core.color(""));
        player.sendMessage(core.color("&rThank you for supporting us! Come back next month for more!"));
        player.sendMessage(core.color("&8&m------------------------------"));
        player.playSound(player.getLocation(), Sound.LEVEL_UP, 1f, 1f);

        data.tokens += tier.tokens;
        data.exp += tier.exp;

        core.getLevelManager().checkLevelUp(player); // Check if the player should level up
        core.getScoreboardManager().lobbyBoard(player); // Resend lobby board to update
        core.getMysteryChestManager().removeAndAddMysteryStand(player); // Update mystery chest hologram
        core.getDataManager().saveData(data); // Save player data

        core.getDailyRewards().refreshRewardsBlock(player, true);
    }

    // ---------------------------------------------------------------- storage

    private static String currentMonth() {
        return YearMonth.now().toString();
    }

    /** "" if they never claimed, the month if they did, null if the database couldn't be read. */
    private String getLastClaimed(Player player) {
        UUID uuid = player.getUniqueId();
        String cached = lastClaimed.get(uuid);
        if (cached != null)
            return cached;

        String month = "";
        try (PreparedStatement ps = connection().prepareStatement(
                "SELECT claimed_month FROM " + TABLE + " WHERE uuid=?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next())
                    month = rs.getString("claimed_month");
            }
        } catch (SQLException e) {
            core.getLogger().warning("[SupporterRewards] Failed to load the claim for " + uuid + ": " + e.getMessage());
            return null; // not cached, so the next check tries the database again
        }

        // Only cache for players who are still online, or the entry would never be removed
        if (player.isOnline())
            lastClaimed.put(uuid, month);
        return month;
    }

    private void saveClaim(final UUID uuid, final String month) {
        dbThread.execute(new Runnable() {
            @Override
            public void run() {
                try (PreparedStatement ps = connection().prepareStatement(
                        "INSERT INTO " + TABLE + " (uuid, claimed_month) VALUES (?,?) " +
                                "ON DUPLICATE KEY UPDATE claimed_month = VALUES(claimed_month)")) {
                    ps.setString(1, uuid.toString());
                    ps.setString(2, month);
                    ps.executeUpdate();
                } catch (SQLException e) {
                    core.getLogger().warning("[SupporterRewards] Failed to save the claim for " + uuid + ": " + e.getMessage());
                }
            }
        });
    }

    private Connection connection() throws SQLException {
        Connection c = core.getDatabaseManager().getConnection();
        if (c == null)
            throw new SQLException("MySQL is not connected");
        return c;
    }

    private void ensureTable() throws SQLException {
        try (Statement st = connection().createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS " + TABLE + " (" +
                    "  uuid          VARCHAR(36) NOT NULL," +
                    "  claimed_month VARCHAR(7) NOT NULL," +
                    "  PRIMARY KEY (uuid)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8;");
        }
    }
}
