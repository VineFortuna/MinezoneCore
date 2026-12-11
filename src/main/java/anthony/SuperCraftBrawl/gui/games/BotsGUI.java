package anthony.SuperCraftBrawl.gui.games;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.GameSettings;
import anthony.SuperCraftBrawl.Game.GameState;
import anthony.bots.BotDifficulty;
import anthony.bots.BotManager;
import anthony.util.ItemHelper;
import anthony.util.SoundManager;
import fr.minuskube.inv.ClickableItem;
import fr.minuskube.inv.SmartInventory;
import fr.minuskube.inv.content.InventoryContents;
import fr.minuskube.inv.content.InventoryProvider;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;

/*
 * The Bots item of a custom game's lobby: the host or co-host adds bots to the game, choosing how well each plays, and
 * takes them out again. Bots stay in the game for its next rounds, and go when the game is closed.
 * It also changes how they behave: AFK Bots (they stand still, as test dummies) and 1vALL (they only go for real
 * players), which carry over to the next rounds like the Game Modifiers.
 */
public class BotsGUI implements InventoryProvider {

    private static final int ROWS = 5;
    private static final int DIFFICULTY_ROW = 1;
    private static final int BEHAVIOR_ROW = 3;
    private static final int AFK_COLUMN = 3;
    private static final int ONE_VS_ALL_COLUMN = 5;
    private static final int INFO_COLUMN = 3;
    private static final int CLEAR_COLUMN = 5;
    private static final int SHIFT_CLICK_AMOUNT = 5;
    /** The counts are looked at again this often (a bot takes a moment to arrive). */
    private static final int REFRESH_TICKS = 10;
    /** Wool colors, from the easiest: lime, yellow, red and black. */
    private static final short[] WOOL = {5, 4, 14, 15};

    private final Core main;
    private final GameInstance game;
    public final SmartInventory inv;
    private int ticks;

    public BotsGUI(Core main, GameInstance game) {
        this.main = main;
        this.game = game;

        this.inv = SmartInventory.builder()
                .id("customGameBots")
                .provider(this)
                .size(ROWS, 9)
                .title("" + ChatColor.DARK_GRAY + ChatColor.BOLD + "Bots")
                .build();
    }

    @Override
    public void init(Player player, InventoryContents contents) {
        contents.fillBorders(ClickableItem.empty(ItemHelper.getGlassFiller()));
        draw(player, contents);
    }

    @Override
    public void update(Player player, InventoryContents contents) {
        if (game.state != GameState.WAITING || !game.canEditCustomGame(player)) {
            player.closeInventory(); // the game started, or they are not the host or co-host anymore
            return;
        }
        if (++ticks % REFRESH_TICKS == 0) draw(player, contents);
    }

    private void draw(Player player, InventoryContents contents) {
        BotDifficulty[] difficulties = BotDifficulty.values();
        for (int i = 0; i < difficulties.length; i++) {
            BotDifficulty difficulty = difficulties[i];
            contents.set(DIFFICULTY_ROW, 1 + i * 2,
                    ClickableItem.of(difficultyItem(difficulty, WOOL[i]), e -> click(player, difficulty, e)));
        }

        GameSettings settings = game.getGameSettings();
        contents.set(BEHAVIOR_ROW, AFK_COLUMN, ClickableItem.of(toggleItem(Material.ARMOR_STAND, "AFK Bots", settings.botsAfk,
                "&7Bots don't move or fight: they",
                "&7spawn and stand still, as test",
                "&7dummies"), e -> {
            settings.botsAfk = !settings.botsAfk;
            toggled(player, "AFK Bots", settings.botsAfk);
            draw(player, contents);
        }));
        contents.set(BEHAVIOR_ROW, ONE_VS_ALL_COLUMN, ClickableItem.of(toggleItem(Material.DIAMOND_SWORD, "1vALL", settings.botsOneVsAll,
                "&7Bots only go for real players,",
                "&7never for each other"), e -> {
            settings.botsOneVsAll = !settings.botsOneVsAll;
            toggled(player, "1vALL", settings.botsOneVsAll);
            draw(player, contents);
        }));

        contents.set(ROWS - 1, INFO_COLUMN, ClickableItem.empty(ItemHelper.setDetails(new ItemStack(Material.PAPER),
                main.color("&6&lBots"),
                "",
                "&fPlayers: &e" + game.players.size() + "&7/&e" + game.getMaxPlayerCount(),
                "&fBots: &e" + botCount(),
                "",
                "&7Bots stay in this game for its",
                "&7next rounds, and leave with it")));

        contents.set(ROWS - 1, CLEAR_COLUMN, ClickableItem.of(ItemHelper.setDetails(new ItemStack(Material.BARRIER),
                main.color("&c&lRemove All Bots"),
                "",
                "&eClick &7to remove every bot"), e -> {
            BotManager bots = main.getBotManager();
            int removed = bots == null ? 0 : bots.removeAllFromCustomGame(game);
            SoundManager.playClickSound(player);
            player.sendMessage(main.color(removed == 0 ? "&c&l(!) &rThere are no bots in this game."
                    : "&2&l(!) &rRemoved &e" + removed + " &r" + (removed == 1 ? "bot" : "bots") + "."));
            draw(player, contents);
        }));
    }

    private ItemStack toggleItem(Material material, String name, boolean enabled, String... description) {
        String[] lore = new String[description.length + 4];
        System.arraycopy(description, 0, lore, 0, description.length);
        lore[description.length] = "";
        lore[description.length + 1] = "&fStatus: " + (enabled ? "&aEnabled" : "&cDisabled");
        lore[description.length + 2] = "";
        lore[description.length + 3] = "&eClick &7to " + (enabled ? "disable" : "enable");

        ItemStack item = ItemHelper.setDetails(new ItemStack(material), main.color((enabled ? "&a&l" : "&c&l") + name), lore);
        ItemHelper.setHideFlags(item, true);
        return ItemHelper.setGlowing(item, enabled);
    }

    private void toggled(Player player, String name, boolean enabled) {
        SoundManager.playClickSound(player);
        player.sendMessage(main.color("&2&l(!) &r" + name + " is now " + (enabled ? "&aenabled" : "&cdisabled") + "&r."));
    }

    private ItemStack difficultyItem(BotDifficulty difficulty, short woolColor) {
        BotManager bots = main.getBotManager();
        int count = bots == null ? 0 : bots.countInCustomGame(game, difficulty);

        return ItemHelper.setDetails(new ItemStack(Material.WOOL, 1, woolColor),
                main.color(difficulty.getColor() + "&l" + difficulty.getDisplayName()),
                "&7" + difficulty.getDescription(),
                "",
                "&fMisses: &e" + difficulty.getMissPercent() + "% of swings",
                "&fHit Reach: &e" + number("%.2f", difficulty.getAverageReach()) + " blocks &7(±" + number("%.2f", difficulty.getReachSpread()) + ")",
                "&fClick Delay: &e" + difficulty.getMinSwingDelayTicks() + " to " + difficulty.getMaxSwingDelayTicks() + " ticks",
                "&fAim Reaction: &e" + difficulty.getMinReactionTicks() + " to " + difficulty.getMaxReactionTicks() + " ticks behind",
                "&fAim Error: &e±" + number("%.2f", difficulty.getSidewaysAimError()) + " sideways, ±"
                        + number("%.2f", difficulty.getVerticalAimError()) + " up/down",
                "&fTurn Speed: &e" + number("%.0f", difficulty.getMinTurnSpeed()) + " to " + number("%.0f", difficulty.getMaxTurnSpeed()) + "° per tick",
                "&fLooks Away: &e" + number("%.1f", difficulty.getLookAwayPerMille() / 10.0) + "% of ticks",
                "&fVoid Reaction: &e" + number("%.2f", difficulty.getVoidReactionSeconds()) + "s &7(average, ±"
                        + number("%.1f", difficulty.getVoidJumpSpreadTicks()) + " ticks)",
                "&fGap Jumping: &e" + difficulty.getGapJumping() + " &7(" + difficulty.getGapJumpCost() + " extra blocks)",
                "",
                "&fBots: &e" + count,
                "",
                "&eLeft Click &7to add one",
                "&eShift Click &7to add " + SHIFT_CLICK_AMOUNT,
                "&eRight Click &7to remove one");
    }

    private static String number(String format, double value) {
        return String.format(Locale.US, format, value);
    }

    private void click(Player player, BotDifficulty difficulty, InventoryClickEvent e) {
        BotManager bots = main.getBotManager();
        if (bots == null) {
            player.sendMessage(main.color("&c&l(!) &rBots are not available."));
            return;
        }
        SoundManager.playClickSound(player);

        if (e.isRightClick()) {
            if (!bots.removeFromCustomGame(game, difficulty))
                player.sendMessage(main.color("&c&l(!) &rThere is no " + difficulty.getTag() + " &rbot to remove."));
            return;
        }

        int wanted = e.isShiftClick() ? SHIFT_CLICK_AMOUNT : 1;
        int added = 0;
        for (int i = 0; i < wanted; i++) {
            String problem = bots.addToCustomGame(game, difficulty);
            if (problem != null) {
                player.sendMessage(main.color("&c&l(!) &r" + problem));
                break;
            }
            added++;
        }
        if (added > 0)
            player.sendMessage(main.color("&2&l(!) &rAdding &e" + added + " " + difficulty.getTag() + " &r"
                    + (added == 1 ? "bot" : "bots") + "."));
    }

    private int botCount() {
        BotManager bots = main.getBotManager();
        if (bots == null) return 0;

        int count = 0;
        for (BotDifficulty difficulty : BotDifficulty.values()) count += bots.countInCustomGame(game, difficulty);
        return count;
    }
}
