package anthony.SuperCraftBrawl.gui;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.Game.classes.og.gui.OGClassDisplay;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.mastery.MasteryTier;
import anthony.SuperCraftBrawl.playerdata.ClassDetails;
import anthony.SuperCraftBrawl.playerdata.PlayerData;
import anthony.util.ItemHelper;
import fr.minuskube.inv.ClickableItem;
import fr.minuskube.inv.SmartInventory;
import fr.minuskube.inv.content.InventoryContents;
import fr.minuskube.inv.content.InventoryProvider;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class FreeClassesGUI implements InventoryProvider {

	public Core main;
	public SmartInventory inv;

	public FreeClassesGUI(Core main) {
		inv = SmartInventory.builder().id("myInventory").provider(this).size(3, 9)
				.title("" + ChatColor.DARK_GRAY + ChatColor.BOLD + "Free Classes").build();
		this.main = main;

	}

	@Override
	public void init(Player player, InventoryContents contents) {
		int a = 0;
		int b = 0;
		
		PlayerData data = main.getDataManager().getPlayerData(player);

		for (ClassType type : ClassType.sortAlphabetically(main.getGameManager().filterSelectableClasses(player, ClassType.getFreeClasses(true)))) {
			ItemStack item = type.getItem();
			
			if (type == ClassType.Fisherman &&  !main.fishing.hasUnlockedFisherman(player)) {
				continue;
			}
			if (!main.getChristmasManager().hasUnlockedChristmasClass(player, type)) {
				continue;
			}

			// Lore
			List<String> lore = type.buildDescription();
			lore.add("");

				// Adds Unlocked lore text to Free but not regularly unlocked classes
			if (type == ClassType.Fisherman || type == ClassType.Elf || type == ClassType.GingerBreadMan
					|| type == ClassType.Santa || type == ClassType.Grinch) {
				lore.addAll(getUnlockedDescriptionText(player, type));
			}

			// Click Messages
			String favoriteClassString = "&e&nShift Click&r &eto add a favorite class";
			TagTeamClasses.addChooseLines(main, player, type, lore);
			lore.add(main.color(favoriteClassString));
			lore.add("");

			// Class Mastery
			ClassDetails details = data.playerClasses.get(type.getID());
			lore.addAll(MasteryTier.getRewardAndProgressBar(details));

			if (item == null) item = new ItemStack(Material.WOOD);
			contents.set(a, b,
					ClickableItem.of(
							ItemHelper.setDetails(
									TagTeamClasses.glowIfPicked(main, player, type, ItemHelper.setHideFlags(item, true)),
									OGClassDisplay.name(main, player, type),
									lore
							),
							e -> {
								if (e.isShiftClick()) {
									if (data != null) {
										if (!data.customIntegers.contains(type.getID())) {
											data.customIntegers.add(type.getID());
											player.sendMessage(
													main.color("&2&l(!) &rAdded new favorite class: " + OGClassDisplay.name(main, player, type)));
											main.getDataManager().saveData(data);
										} else {
											player.sendMessage(
													main.color("&c&l(!) &r" + OGClassDisplay.name(main, player, type) + " &ris already one of your favorites!"));
										}
									}
								} else if (e.isLeftClick() && TagTeamClasses.pick(main, player, type, 1)) {
									inv.open(player); // Tag Team: stays open to pick the 2nd class too
								} else if (e.isRightClick() && TagTeamClasses.pick(main, player, type, 2)) {
									inv.open(player);
								} else if (e.isLeftClick()) {
									main.getGameManager().playerSelectClass(player, type);
									player.sendMessage(main.color("&2&l============================================="));
									player.sendMessage(main.color("&2&l|| "));
									player.sendMessage(main.color("&2&l|| "));
									player.sendMessage(main.color("&2&l|| " + "&e&lSelected Class: " + OGClassDisplay.name(main, player, type)));
									player.sendMessage(main.color("&2&l|| " + "&e&lClass Desc: &e" + type.getClassDesc()));
									player.sendMessage(main.color("&2&l|| "));
									player.sendMessage(main.color("&2&l|| "));
									player.sendMessage(main.color("&2&l============================================="));
									inv.close(player);
								} else if (e.isRightClick()) {
									new ClassMasteryGUI(main, type, inv).inv.open(player);
								}
							}));

			b++;

			if (b > 8) {
				if (a == 0) {
					a = 1;
					b = 0;
				} else if (a == 1) {
					a = 2;
					b = 0;
				}
			}
		}
		
		contents.set(2, 8, ClickableItem.of(
				ItemHelper.setDetails(new ItemStack(Material.ARROW), String.valueOf(ChatColor.GRAY) + "Go Back"), e -> {
					new ClassesGUI(main).inv.open(player);
				}));
	}

	private List<String> getUnlockedDescriptionText(Player player, ClassType type) {
		List<String> stringList = new ArrayList<>();
		String unlocked = "&lUnlocked";
		String source = null;

		boolean isUnlocked = false;

		if (type == ClassType.Fisherman) {
			isUnlocked = main.getFishing().hasUnlockedFisherman(player);
			source = "Fishing";
		} else if (type == ClassType.Grinch) {
			isUnlocked = main.getChristmasManager().hasUnlockedChristmasClass(player, type);
			source = "Present Hunt";
		} else if (type == ClassType.Elf || type == ClassType.GingerBreadMan || type == ClassType.Santa) {
			isUnlocked = main.getChristmasManager().hasUnlockedChristmasClass(player, type);
			source = "Battle Pass";
		}

		String color = isUnlocked ? "&e" : "&c";
		String through = isUnlocked ? "Through " : " through ";

		String firstLine = color + unlocked;
		String mean = through + source;
		firstLine += isUnlocked ? "" : mean;

		stringList.add(main.color(firstLine));
		if (isUnlocked) stringList.add(main.color(color	+ mean));
		stringList.add("");

		return stringList;
	}

	@Override
	public void update(Player player, InventoryContents contents) {

	}

}
