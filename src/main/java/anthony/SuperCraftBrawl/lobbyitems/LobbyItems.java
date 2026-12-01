package anthony.SuperCraftBrawl.lobbyitems;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.GameType;
import anthony.SuperCraftBrawl.cosmetics.Cosmetic;
import anthony.SuperCraftBrawl.cosmetics.CosmeticCategory;
import anthony.SuperCraftBrawl.cosmetics.CosmeticManager;
import anthony.util.ItemHelper;
import net.md_5.bungee.api.ChatColor;

public class LobbyItems {

	private Core core;

	public LobbyItems(Core core) {
		this.core = core;
	}

    /*
    * This function gives a player the main lobby items
    * when in lobby
     */
    public void mainLobbyItems(Player player) {
        // Slots 1 to 9 are indexes 0 to 8: Game Selector, Extras, My Profile, (4 free), Cosmetics, the fishing rod or
        // gadget, (7 and 8 free), Battle Pass
        player.getInventory().setItem(0,
                ItemHelper.setDetails(new ItemStack(Material.COMPASS), "&eGame Selector &7(Right Click)"));
        // Extras holds the Active Games and the SCB Classes (the Classes item and the Active Games item are not in the
        // hotbar anymore, see ExtrasGUI)
        player.getInventory().setItem(1, getExtrasItem());
        ItemStack stats = ItemHelper.createSkullHeadPlayer(1, player.getName());
        player.getInventory().setItem(2, ItemHelper.setDetails(stats, "&eMy Profile &7(Right Click)"));
        player.getInventory().setItem(4,
                ItemHelper.setDetails(new ItemStack(Material.CHEST), "&eCosmetics &7(Right Click)"));
        player.getInventory().setItem(8, getBattlePassItem());

        CosmeticManager cosmeticManager = core.getCosmeticManager();
        Cosmetic equippedGadget = cosmeticManager == null ? null : cosmeticManager.getEquipped(player, CosmeticCategory.GADGET);
        if (equippedGadget == null) {
            player.getInventory().setItem(5, core.getFishingRod(player));
        } else {
            equippedGadget.onEquip(player);
        }

        if (core.tournament) {
            ItemStack tournament = ItemHelper.createSkullTexture(
                    "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTM0YTU5MmE3OTM5N2E4ZGYzOTk3YzQzMDkxNjk0ZmMyZmI3NmM4ODNhNzZjY2U4OWYwMjI3ZTVjOWYxZGZlIn19fQ==");
            // Slot 4: slot 3 is My Profile now
            player.getInventory().setItem(3, ItemHelper.setDetails(tournament, "&eTournament &7(Right Click)"));
        }
        player.setAllowFlight(true);
    }

	/*
	 * This function gives a player the SCB game lobby items when
	 * they join a match
	 */
	public void gameLobbyItems(Player player) {
		if (player.getWorld() != core.getLobbyWorld()) {
			player.getInventory().clear();


			// Frenzy games take the class selector away once classes can't be changed anymore, and
			// One For All only hands it out (with its Voting Paper) once the custom game is started
			GameInstance game = core.getGameManager().GetInstanceOfPlayer(player);
			if (game == null) player.getInventory().setItem(0, getClassSelectorItem());
			else game.giveClassSelectionItems(player);
			player.getInventory().setItem(4, getProfileItem(player));
			player.getInventory().setItem(8, getLeaveGameItem());
		}
	}
	
	public static ItemStack getProfileItem(Player player) {
		return ItemHelper.setDetails(ItemHelper.createSkullHeadPlayer(1, player.getName()),
				"&eMy Profile &7(Right Click)", "", "&7Click to see your profile");
	}

	public static ItemStack getLeaveGameItem() {
		return ItemHelper.setDetails(new ItemStack(Material.BARRIER), "&eLeave Game &7(Right Click)", "",
				"&7Click to leave your game");
	}

	public static ItemStack getClassSelectorItem() {
		return ItemHelper.setDetails(new ItemStack(Material.ENCHANTED_BOOK),
				"&eClasses &7(Right Click)", "", "&7Click to choose a class");
	}

	/** The lobby's Classes item (slot 4). Right clicking it opens the Class Selector, see PlayerListener#tokenClassGUI. */
	public static ItemStack getLobbyClassesItem() {
		return ItemHelper.setDetails(new ItemStack(Material.ENCHANTED_BOOK),
				"&eClasses &7(Right Click)", "",
				"&7Browse every Super Craft Bros class,",
				"&7see which ones you have unlocked and",
				"&7pick your favorites for your games.", "",
				"&7Click to open the class selector");
	}

	/** The lobby's Extras item (slot 2, an emerald). Right clicking it opens the Extras menu, see PlayerListener#extrasItem. */
	public static ItemStack getExtrasItem() {
		return ItemHelper.setDetails(new ItemStack(Material.EMERALD),
				"&eExtras &7(Right Click)", "", "&7View active games and SCB classes here!");
	}

	/** The lobby's Battle Pass item (slot 9, enchanted paper). Right clicking it opens the Battle Pass, see PlayerListener#someGuis. */
	public static ItemStack getBattlePassItem() {
		return ItemHelper.setGlowing(ItemHelper.setDetails(new ItemStack(Material.PAPER), "&eBattle Pass &7(Right Click)"), true);
	}

	/*
	 * This function assigns Spectator items to a player
	 * spectating a game
	 */
	public void spectatorItems(Player player) {
		ItemStack spec = ItemHelper.setDetails(new ItemStack(Material.COMPASS),
				core.color("&eSpectate &7(Right Click)"), "", core.color("&7Click to spectate a player!"));
		player.getInventory().setItem(0, spec);
		ItemStack leave = ItemHelper.setDetails(new ItemStack(Material.BARRIER),
				core.color("&eLeave &7(Right Click)"), "", core.color("&7Click to leave your game"));
		player.getInventory().setItem(8, leave);
	}

}
