package anthony.SuperCraftBrawl.cosmetics;

import anthony.SuperCraftBrawl.Core;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Testing commands for ops:
 * <pre>
 *   /enableallcosmetics - use every cosmetic, owned or not (supplies too: no charges needed, none used up)
 *   /resetcosmetics     - back to exactly the cosmetics you really own
 * </pre>
 * Test mode only lets the player equip and use anything, and use supplies (Paintball Gun, Melons) without any
 * charges and without using any up: nothing they really own is added, removed or saved. It ends with /resetcosmetics, when they leave, or when the server restarts, and ending it takes
 * off anything they're wearing but don't own.
 */
public class CosmeticTestCommand implements CommandExecutor {

    private final Core main;

    public CosmeticTestCommand(Core main) {
        this.main = main;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can use this.");
            return true;
        }

        Player player = (Player) sender;
        if (!player.isOp()) {
            player.sendMessage(main.color("&c&l(!) &rYou do not have permission for that!"));
            return true;
        }

        CosmeticManager manager = main.getCosmeticManager();
        if (manager == null) {
            player.sendMessage(main.color("&c&l(!) &rCosmetics are not available right now."));
            return true;
        }

        if (cmd.getName().equalsIgnoreCase("enableallcosmetics")) {
            if (manager.isTesting(player)) {
                player.sendMessage(main.color("&c&l(!) &rYou already have every cosmetic! Use &e/resetcosmetics &rto go back."));
                return true;
            }

            manager.startTesting(player);
            player.sendMessage(main.color("&9&l(!) &rEvery cosmetic is unlocked for testing, and supplies are unlimited. What you really own is not changed."));
            player.sendMessage(main.color("&7Use &e/resetcosmetics &7to go back."));
            return true;
        }

        // /resetcosmetics
        if (!manager.isTesting(player)) {
            player.sendMessage(main.color("&c&l(!) &rYou aren't testing: you only have the cosmetics you own."));
            return true;
        }

        int taken = manager.stopTesting(player);
        player.sendMessage(main.color("&9&l(!) &rBack to the cosmetics you really own."
                + (taken > 0 ? " &7(" + taken + " you didn't own " + (taken == 1 ? "was" : "were") + " taken off)" : "")));
        return true;
    }
}
