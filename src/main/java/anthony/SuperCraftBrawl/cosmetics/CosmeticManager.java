package anthony.SuperCraftBrawl.cosmetics;

import anthony.SuperCraftBrawl.Core;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The equip engine: keeps track of which Cosmetic is equipped per type per player,
 * enforces one-per-type mutual exclusion, persists the selection, and drives ticking cosmetics.
 */
public class CosmeticManager implements Listener {

    private final Core main;
    private final CosmeticRegistry registry;
    private final CosmeticDataDAO dao;
    private final Map<UUID, Map<CosmeticType, String>> equipped = new ConcurrentHashMap<>();
    /**
     * What a randomizer-using player got rolled for each type of cosmetic this game. Nothing here is saved:
     * it is rolled again (and differently) for every game, see {@link #rerollRandom(Player)}.
     */
    private final Map<UUID, Map<CosmeticType, String>> randomPicks = new ConcurrentHashMap<>();
    private final Random random = new Random();
    private long tickCounter = 0L;
    /** Players in test mode (/enableallcosmetics): they can use every cosmetic, owned or not. Nothing about what they own is changed. */
    private final Set<UUID> unlockAll = ConcurrentHashMap.newKeySet();

    public CosmeticManager(Core main, CosmeticRegistry registry, CosmeticDataDAO dao) {
        this.main = main;
        this.registry = registry;
        this.dao = dao;
        main.getServer().getPluginManager().registerEvents(this, main);
        startTickTask();
    }

    public CosmeticRegistry registry() {
        return registry;
    }

    /** Equips this cosmetic, unequipping whatever else was equipped in its type first. */
    public boolean equip(Player player, Cosmetic cosmetic) {
        if (cosmetic == null || !canUse(player, cosmetic)) return false;

        UUID uuid = player.getUniqueId();
        Map<CosmeticType, String> playerMap = equipped.computeIfAbsent(uuid, k -> new EnumMap<>(CosmeticType.class));

        String currentId = playerMap.get(cosmetic.type);
        if (currentId != null) {
            Cosmetic old = registry.get(cosmetic.type, currentId);
            if (old != null) old.onUnequip(player);
        }

        cosmetic.onEquip(player);
        playerMap.put(cosmetic.type, cosmetic.id);
        dao.saveEquipped(uuid, cosmetic.type, cosmetic.id);
        return true;
    }

    /** Equip if not already equipped, unequip if it is. Returns the new equipped state. */
    public boolean toggle(Player player, Cosmetic cosmetic) {
        if (cosmetic == null) return false;
        if (cosmetic.id.equals(getEquippedId(player, cosmetic.type))) {
            unequip(player, cosmetic.type);
            return false;
        }
        return equip(player, cosmetic);
    }

    public void unequip(Player player, CosmeticType type) {
        UUID uuid = player.getUniqueId();
        Map<CosmeticType, String> playerMap = equipped.get(uuid);
        if (playerMap == null) return;

        String currentId = playerMap.remove(type);
        if (currentId == null) return;

        Cosmetic current = registry.get(type, currentId);
        if (current != null) current.onUnequip(player);

        dao.deleteEquipped(uuid, type);
    }

    public String getEquippedId(Player player, CosmeticType type) {
        Map<CosmeticType, String> playerMap = equipped.get(player.getUniqueId());
        return playerMap == null ? null : playerMap.get(type);
    }

    public Cosmetic getEquipped(Player player, CosmeticType type) {
        String id = getEquippedId(player, type);
        return id == null ? null : registry.get(type, id);
    }

    // ---------------------------------------------------------------- randomizer (games only: double jumps, win and death effects)

    /** What the randomizer is saved as in place of a cosmetic's id (it takes the place of the equipped cosmetic). */
    public static final String RANDOM_ID = "random";

    /** Only the cosmetics that show up during games can be randomized. */
    public static boolean supportsRandomizer(CosmeticType type) {
        return type == CosmeticType.DOUBLE_JUMP || type == CosmeticType.WIN_EFFECT || type == CosmeticType.DEATH_EFFECT;
    }

    /** Whether this player has the randomizer on for this type, so a random cosmetic of it is used every game. */
    public boolean isRandom(Player player, CosmeticType type) {
        return RANDOM_ID.equals(getEquippedId(player, type));
    }

    /**
     * Turns the randomizer for this type on or off. Turning it on takes the place of whatever was equipped;
     * turning it off leaves that type with nothing equipped (equipping a cosmetic also turns it off).
     */
    public void setRandom(Player player, CosmeticType type, boolean on) {
        if (!supportsRandomizer(type)) return;
        UUID uuid = player.getUniqueId();

        if (!on) {
            if (isRandom(player, type)) unequip(player, type);
            return;
        }

        Map<CosmeticType, String> playerMap = equipped.computeIfAbsent(uuid, k -> new EnumMap<>(CosmeticType.class));
        String currentId = playerMap.get(type);
        if (currentId != null) {
            Cosmetic old = registry.get(type, currentId);
            if (old != null) old.onUnequip(player);
        }

        playerMap.put(type, RANDOM_ID);
        randomPicks.remove(uuid);
        dao.saveEquipped(uuid, type, RANDOM_ID);
    }

    /** The cosmetics the randomizer can give this player for a type: the ones they can use. */
    public List<Cosmetic> getRandomPool(Player player, CosmeticType type) {
        List<Cosmetic> pool = new ArrayList<>();
        for (Cosmetic cosmetic : registry.getAll(type)) {
            if (canUse(player, cosmetic)) pool.add(cosmetic);
        }
        return pool;
    }

    /**
     * The id of the cosmetic of this type to use right now: the equipped one, or, with the randomizer on, the
     * one rolled for this game. Null if there is nothing to use. Use this (not getEquippedId) whenever a cosmetic is
     * actually played, so the randomizer is respected.
     */
    public String getActiveId(Player player, CosmeticType type) {
        String id = getEquippedId(player, type);
        if (!RANDOM_ID.equals(id)) return id;

        UUID uuid = player.getUniqueId();
        Map<CosmeticType, String> picks = randomPicks.computeIfAbsent(uuid, k -> new EnumMap<>(CosmeticType.class));
        String pick = picks.get(type);
        if (pick == null) {
            List<Cosmetic> pool = getRandomPool(player, type);
            if (pool.isEmpty()) return null;
            pick = pool.get(random.nextInt(pool.size())).id;
            picks.put(type, pick);
        }
        return pick;
    }

    /** Like {@link #getActiveId}, but the cosmetic itself. */
    public Cosmetic getActive(Player player, CosmeticType type) {
        String id = getActiveId(player, type);
        return id == null ? null : registry.get(type, id);
    }

    /** Forgets what the randomizer rolled for this player, so they get something new next time (call when a game starts). */
    public void rerollRandom(Player player) {
        randomPicks.remove(player.getUniqueId());
    }

    /** Re-applies every currently-equipped cosmetic's onEquip effect without touching persistence.
     *  Call this whenever something outside the equip system wipes armor/items/inventory (e.g. a
     *  player returning to the lobby from a game), so the equipped cosmetic doesn't just vanish. */
    public void reapply(Player player) {
        Map<CosmeticType, String> playerMap = equipped.get(player.getUniqueId());
        if (playerMap == null) return;

        for (Map.Entry<CosmeticType, String> entry : playerMap.entrySet()) {
            Cosmetic cosmetic = registry.get(entry.getKey(), entry.getValue());
            if (cosmetic != null && canUse(player, cosmetic)) cosmetic.onEquip(player);
        }
    }

    // ---------------------------------------------------------------- test mode (ops only, see CosmeticTestCommand)

    /** Whether they can use this cosmetic: they own it, or they are in test mode. */
    public boolean canUse(Player player, Cosmetic cosmetic) {
        return unlockAll.contains(player.getUniqueId()) || cosmetic.isUnlocked(player);
    }

    public boolean isTesting(Player player) {
        return unlockAll.contains(player.getUniqueId());
    }

    /**
     * Whether supplies (the Paintball Gun, Melons, ...) are free for this player: they can use them with no
     * charges left and nothing is taken from their stock. That is the case while they are testing every cosmetic.
     */
    public boolean hasUnlimitedSupplies(Player player) {
        return isTesting(player);
    }

    /** Lets them use every cosmetic until they stop, leave, or the server restarts. Their real unlocks are not touched. */
    public void startTesting(Player player) {
        unlockAll.add(player.getUniqueId());
    }

    /**
     * Ends test mode and takes off every cosmetic they're wearing but don't really own, so they are back
     * to exactly what they had unlocked before.
     *
     * @return how many cosmetics were taken off (0 if they weren't in test mode)
     */
    public int stopTesting(Player player) {
        if (!unlockAll.remove(player.getUniqueId()))
            return 0;
        randomPicks.remove(player.getUniqueId()); // rolled while everything was usable, so roll again from what they own

        int taken = 0;
        for (CosmeticType type : CosmeticType.values()) {
            Cosmetic current = getEquipped(player, type);
            if (current != null && !current.isUnlocked(player)) {
                unequip(player, type);
                taken++;
            }
        }
        return taken;
    }

    // Equip gadgets after the hotbar has been populated so they can be placed in the correct slot.
    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        Map<CosmeticType, String> rows = dao.loadEquipped(uuid);
        Map<CosmeticType, String> playerMap = equipped.computeIfAbsent(uuid, k -> new EnumMap<>(CosmeticType.class));

        for (Map.Entry<CosmeticType, String> entry : rows.entrySet()) {
            if (RANDOM_ID.equals(entry.getValue()) && supportsRandomizer(entry.getKey())) {
                playerMap.put(entry.getKey(), RANDOM_ID); // the randomizer was left on: nothing to equip, it rolls per game
                continue;
            }
            Cosmetic cosmetic = registry.get(entry.getKey(), entry.getValue());
            if (cosmetic == null || !cosmetic.isUnlocked(player)) {
                continue; // skip invalid or locked equipped cosmetics
            }
            // GADGET lands in a hotbar slot the hit-glitch-fix wooden-sword fills.
            // Skip it here and let LobbyItems() re-apply it after.
            if (entry.getKey() != CosmeticType.GADGET) {
                cosmetic.onEquip(player);
            }
            playerMap.put(entry.getKey(), entry.getValue());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        stopTesting(player); // test mode never outlasts a session, and nothing unowned stays saved as equipped
        randomPicks.remove(player.getUniqueId());
        Map<CosmeticType, String> playerMap = equipped.remove(player.getUniqueId());
        if (playerMap == null) return;

        for (Map.Entry<CosmeticType, String> entry : playerMap.entrySet()) {
            Cosmetic cosmetic = registry.get(entry.getKey(), entry.getValue());
            if (cosmetic != null) cosmetic.onUnequip(player);
        }
    }

    /** Runs a repeating task that updates equipped cosmetics requiring periodic ticks. */
    private void startTickTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                tickCounter++;
                for (Cosmetic cosmetic : registry.getTicking()) {
                    if (tickCounter % cosmetic.getTickPeriod() != 0) continue;
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        if (cosmetic.id.equals(getEquippedId(player, cosmetic.type))) {
                            cosmetic.tick(player);
                        }
                    }
                }
            }
        }.runTaskTimer(main, 1L, 1L);
    }
}