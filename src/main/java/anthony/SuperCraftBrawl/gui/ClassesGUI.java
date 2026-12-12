package anthony.SuperCraftBrawl.gui;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.GameState;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.Game.map.OGMaps;
import anthony.SuperCraftBrawl.ranks.Rank;
import anthony.util.ItemHelper;
import anthony.SuperCraftBrawl.playerdata.ClassDetails;
import anthony.SuperCraftBrawl.playerdata.PlayerData;
import anthony.util.SoundManager;
import fr.minuskube.inv.ClickableItem;
import fr.minuskube.inv.SmartInventory;
import fr.minuskube.inv.content.InventoryContents;
import fr.minuskube.inv.content.InventoryProvider;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ClassesGUI implements InventoryProvider {

	public Core main;
	public SmartInventory inv;

	public ClassesGUI(Core main) {
		inv = SmartInventory.builder().id("myInventory").provider(this).size(3, 9)
				.title(String.valueOf(ChatColor.DARK_GRAY) + ChatColor.BOLD + "Class Selector").build();
		this.main = main;
	}

	@Override
	public void init(Player player, InventoryContents contents) {
		boolean updated = false;
		PlayerData data = main.getDataManager().getPlayerData(player);
		for (ClassType type : ClassType.values()) { // vaulted too - private games can enable them
			ClassDetails details = data.playerClasses.get(type.getID());
			if (details == null) {
				updated = true;
				details = new ClassDetails();
				data.playerClasses.put(type.getID(), details);
			}
		}
		if (updated)
			main.getDataManager().saveData(data);

		GameInstance current = main.getGameManager().GetInstanceOfPlayer(player);
		if (current != null && current.isOGMap())
			contents.set(0, 8, ClickableItem.empty(ogMapItem()));

		contents.set(1, 2,
				ClickableItem.of(ItemHelper.setDetails(new ItemStack(Material.DIAMOND),
						main.color("&eDonor Classes"), "",
						main.color("" + Rank.VIP.getTag() + " &cexclusive!")),e -> {
                            SoundManager.playClickSound(player);
							new DonorClassesGUI(main).inv.open(player);
						}));

		contents.set(1, 4,
				ClickableItem.of(ItemHelper.setDetails(new ItemStack(Material.ENCHANTED_BOOK),
						main.color("&eFree Classes"),
						ChatColor.GRAY + "All the free classes!"), e -> {
                            SoundManager.playClickSound(player);
							new FreeClassesGUI(main).inv.open(player);
						}));

        if (data != null) {
            contents.set(1, 6,
                    ClickableItem.of(ItemHelper.setDetails(new ItemStack(Material.EMERALD),
                            main.color("&eToken Classes"),
                            main.color("&7Classes unlocked with Tokens!"),
                            "",
                            main.color("&fUnlocked: &a" + main.getGameManager().numOfUnlockedTokenClasses(player)
                                    + "/" + main.getGameManager().totalNumOfTokenClasses()),
                            main.color("&fMy Tokens: &a" + fmt(data.tokens))), e -> {
                        SoundManager.playClickSound(player);
                        new TokenClassesGUI(main).inv.open(player);
                    }));

            contents.set(2, 4,
                    ClickableItem.of(ItemHelper.setDetails(new ItemStack(Material.NETHER_STAR),
                            main.color("&eLevel Classes"),
                            main.color("&7Classes unlocked with Levels"),
                            "",
                            main.color("&fUnlocked: &a" + main.getGameManager().numOfUnlockedLevelClasses(player)
                                    + "/" + main.getGameManager().totalNumOfLevelClasses()),
                            main.color("&fMy Level: &a" + data.level)), e -> {
                        SoundManager.playClickSound(player);
                        new LevelClassesGUI(main).inv.open(player);
                    }));
        }

		contents.set(0, 4,
				ClickableItem.of(ItemHelper.setDetails(new ItemStack(Material.GOLD_BLOCK),
						main.color("&eFavorite Classes"),
						main.color("&7Classes you have favorited here"), "",
						"" + ChatColor.YELLOW + ChatColor.UNDERLINE + "Left Click" + ChatColor.RESET + ChatColor.YELLOW
								+ " to choose a class",
						"" + ChatColor.YELLOW + ChatColor.UNDERLINE + "Right Click" + ChatColor.RESET + ChatColor.YELLOW
								+ " to choose random favorite class"),
						e -> {

							if (e.isLeftClick()) {
                                SoundManager.playClickSound(player);
                                new FavoriteClassesGUI(main).inv.open(player);
                            } else if (e.isRightClick()) {
								GameInstance instance = main.getGameManager().GetInstanceOfPlayer(player);

								if (instance != null && instance.state == GameState.WAITING) {
									if (!data.customIntegers.isEmpty()) {
										instance.boards.get(player).updateLine(3, main.color("&fClass: &eRandom Fav"));
										instance.favClassSelection.add(player);
                                        instance.classSelection.remove(player);
										player.sendMessage(
												main.color("&2&l(!) &rYou selected to go a random favorite class!"));
										player.setDisplayName(player.getName());
                                        player.playSound(player.getLocation(), Sound.SUCCESSFUL_HIT, 1, 1);
									} else {
										player.sendMessage(
												main.color("&c&l(!) &rYou don't have any favorite classes!"));
									}
								} else {
									new FavoriteClassesGUI(main).inv.open(player);
								}
							}
						}));
	}

	/** Explains why the menus are short on an OG map, and which classes can be played. */
	private ItemStack ogMapItem() {
		List<String> lore = new ArrayList<String>();
		lore.add(main.color("&7This is an OG map, so only the"));
		lore.add(main.color("&7original characters can be played."));
		lore.add(main.color("&7There is no Spawn Protection, no"));
		lore.add(main.color("&7Health Pots on kills, and you"));
		lore.add(main.color("&7respawn instantly."));
		lore.add("");
		for (ClassType type : OGMaps.getClasses())
			lore.add(type.getTag());
		return ItemHelper.setDetails(new ItemStack(Material.PAPER), main.color("&6&lOG Map"), lore.toArray(new String[0]));
	}

    private String fmt(long n) {
        return NumberFormat.getIntegerInstance(Locale.US).format(n);
    }

	@Override
	public void update(Player player, InventoryContents contents) {

	}
}
