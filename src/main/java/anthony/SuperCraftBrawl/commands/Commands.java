package anthony.SuperCraftBrawl.commands;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.cosmetics.Cosmetic;
import anthony.SuperCraftBrawl.cosmetics.CosmeticCategory;
import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.GameLootDrops;
import anthony.SuperCraftBrawl.Game.GameSettings;
import anthony.SuperCraftBrawl.Game.GameState;
import anthony.SuperCraftBrawl.Game.GameType;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.Game.classes.all.EnchantTableClass;
import anthony.SuperCraftBrawl.Game.map.Maps;
import anthony.SuperCraftBrawl.Game.map.OGMaps;
import anthony.SuperCraftBrawl.friends.FriendProfile;
import anthony.SuperCraftBrawl.party.Party;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import anthony.SuperCraftBrawl.gui.ActiveGamesGUI;
import anthony.SuperCraftBrawl.gui.GameSelectorGUI;
import anthony.SuperCraftBrawl.gui.GameStatsGUI;
import anthony.SuperCraftBrawl.gui.cosmetics.CosmeticsGUI;
import anthony.SuperCraftBrawl.gui.fishing.FishingGUI;
import anthony.SuperCraftBrawl.playerdata.ClassDetails;
import anthony.SuperCraftBrawl.playerdata.PlayerData;
import anthony.SuperCraftBrawl.practice.Game;
import anthony.SuperCraftBrawl.practice.SCBPractice;
import anthony.SuperCraftBrawl.ranks.Rank;
import anthony.flagwars.FWGameMode;
import anthony.util.ItemHelper;
import anthony.util.SoundManager;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.minecraft.server.v1_8_R3.*;
import org.apache.commons.lang.WordUtils;

import org.bukkit.*;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scoreboard.Score;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map.Entry;
import java.util.Random;
import anthony.SuperCraftBrawl.friends.FriendsManager;
import anthony.SuperCraftBrawl.gui.FriendRequestsGUI;
import anthony.SuperCraftBrawl.gui.FriendsGUI;
import org.bukkit.util.StringUtil;

import java.util.UUID;
import java.util.stream.Collectors;


public class Commands implements CommandExecutor, TabCompleter {

	private final Core main;
	public List<Player> players;

	public Commands(Core main) {
		this.main = main;
	}

	@SuppressWarnings("unused")
	@Override
	public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (cmd.getName().equalsIgnoreCase("token")) {
            tokenCommand(sender, args);
            return true;
        }

        if (cmd.getName().equalsIgnoreCase("setrank")) {
            setrankCommand(args, sender);
            return true;
        }

        if (cmd.getName().equalsIgnoreCase("list")) {
            listCommand(args, sender);
            return true;
        }

		if (sender instanceof Player) {
			Player player = (Player) sender;

			switch (cmd.getName().toLowerCase()) {
			case "purchases":
				purchaseCommand(args, player);
				break;

			case "fishing":
				fishingCommand(args, player);
				break;

			case "cosmetics":
				cosmeticsCommand(args, player);
				break;

			case "startgame":
				startGameCommand(player);
				break;

			case "frenzy":
				setFrenzyCommand(player);
				break;

			case "server":
				serverCommand(player);
				break;

			case "fly":
				flyCommand(player);
				break;

			case "items":
				itemsCommand(args, player);
				break;

			case "setlives":
				setLivesCommand(args, player);
				break;

			case "gamestats":
				gameStatsCommand(args, player);
				break;

			case "socials":
				socialsCommand(player);
				break;

			case "maps":
				mapsCommand(args, player);
				break;

			case "join":
				joinCommand(args, player);
				break;

			case "spectate":
				spectateCommand(args, player);
				break;

			case "class":
				classCommand(args, player);
				break;

			case "leave":
				this.leaveGame(player);
				break;

			case "joingame":
				if (args.length < 1) player.sendMessage(main.color("&c&l(!) &rUsage: /joingame <game>"));
				else main.getGameManager().joinGameByWorld(player, String.join(" ", args)); // world names can have spaces
				break;

			case "customgame": // creates a custom game, taking your party with you if you're in one
				main.getGameManager().createCustomGame(player);
				break;

			case "joincustomgame":
				if (args.length < 1) player.sendMessage(main.color("&c&l(!) &rUsage: /joincustomgame <host>"));
				else main.getGameManager().joinCustomGame(player, args[0]);
				break;

			case "players":
				playersCommand(player);
				break;

                case "sh":
                    staffhelpCommand(args, player);
                    break;

                case "shr":
                    staffhelpReplyCommand(args, player);
                    break;

			case "duel":
				duelCommand(args, player);
				break;

			case "color":
				colorCommand(args, player);
				break;

			case "lactate":
				lactateCommand(player);
				break;

			case "sound":
				soundCommand(args, player);
				break;

			case "soundnms":
				soundNMSCommand(args, player);
				break;

			case "heal":
				healCommand(player, args);
				break;

			case "enchanttable":
				enchantTableCommand(player, args);
				break;

			case "enchanttableversion":
				enchantTableVersionCommand(player, args);
				break;

			case "forceclass":
				forceClassCommand(player, args);
				break;

            case "friends":
                friendsCommand(args, player);
                break;

            case "party":
                partyCommand(args, player);
                break;

            case "partychat":
                partyChatCommand(args, player);
                break;

            case "partychatmute":
                if (main.getPartyManager() == null) {
                    player.sendMessage(main.color("&c&l(!) &rParty system is not loaded."));
                } else {
                    main.getPartyManager().togglePartyChatMute(player);
                }
                break;

			case "practice":
				new SCBPractice(player, Game.BowPractice, main);
				break;

			case "candyaura":
				candyAuraCommand(args, player);
				break;
			}
		} else
			sender.sendMessage("Hey! You can't use this in the terminal!");
		return true;
	}

    private void staffhelpReplyCommand(String[] args, Player player) {
        if (player.hasPermission("scb.staffhelpreply")) {
            if (args.length == 0) {
                player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing: &e/shr <player> <message>"));
            } else if (args.length == 1) {
                player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing: &e/shr <player> <message>"));
            } else {
                Player target = Bukkit.getServer().getPlayerExact(args[0]);
                main.getStaffHelpManager().staffhelpReply = "";

                if (target != null) {
                    for (int i = 1; i < args.length; i++) {
                        main.getStaffHelpManager().staffhelpReply += args[i] + " ";
                    }
                    player.sendMessage(
                            "" + ChatColor.YELLOW + ChatColor.BOLD + "StaffHelp REPLY> " + ChatColor.RESET
                                    + main.getRankManager().getRank(player).getTagWithSpace() + ChatColor.RESET
                                    + player.getName() + ": " + ChatColor.LIGHT_PURPLE + main.getStaffHelpManager().staffhelpReply);
                    target.sendMessage(
                            "" + ChatColor.YELLOW + ChatColor.BOLD + "StaffHelp REPLY> " + ChatColor.RESET
                                    + main.getRankManager().getRank(player).getTagWithSpace() + ChatColor.RESET
                                    + player.getName() + ": " + ChatColor.LIGHT_PURPLE + main.getStaffHelpManager().staffhelpReply);
                } else {
                    player.sendMessage("" + ChatColor.DARK_RED + ChatColor.BOLD + "(!) " + ChatColor.RESET
                            + "Please specify a player!");
                }
            }
        } else {
            player.sendMessage("" + ChatColor.DARK_RED + ChatColor.BOLD + "(!) " + ChatColor.RESET
                    + "You need the rank " + ChatColor.GOLD + ChatColor.BOLD + "TRAINEE " + ChatColor.RESET
                    + "to use this command");
        }
    }

    private void staffhelpCommand(String[] args, Player player) {
        if (args.length == 0)
            player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing: &e/sh <message>"));
        else {
            main.getStaffHelpManager().staffhelp = "";

            for (int i = 0; i < args.length; i++) {
                main.getStaffHelpManager().staffhelp += args[i] + " ";
            }

            player.sendMessage(main.color("&e&lStaffHelp>&r " +
                    main.getRankManager().getRank(player).getTagWithSpace() + ChatColor.RESET + player.getName() +
                    ": &d" + main.getStaffHelpManager().staffhelp));
            player.sendMessage(main.color("&e&l(!) &rIf any staff are online, you will receieve a reply shortly"));

            for (Player onlinePlayers : Bukkit.getOnlinePlayers()) {
                if (onlinePlayers.hasPermission("scb.staffhelp")) {
                    onlinePlayers.sendMessage("" + ChatColor.YELLOW + ChatColor.BOLD + "StaffHelp> "
                            + ChatColor.RESET + main.getRankManager().getRank(player).getTagWithSpace()
                            + ChatColor.RESET + player.getName() + ": " + ChatColor.LIGHT_PURPLE + main.getStaffHelpManager().staffhelp);
                }
            }
        }
    }

    private void listCommand(String[] args, CommandSender sender) {
        String players = "";
        int count = 0;
        int totalPlayers = Bukkit.getOnlinePlayers().size();
        sender.sendMessage(main.color("&r&l(!) &rThere are &a" + totalPlayers + " &rplayers online:"));

        for (Player onlinePlayers : Bukkit.getOnlinePlayers()) {
            count++;
            players += "" + ChatColor.YELLOW + onlinePlayers.getName() + "";

            if (count < totalPlayers) {
                players += "" + ChatColor.RESET + ", ";
            }
        }
        sender.sendMessage(players);
    }

    private void setrankCommand(String[] args, CommandSender sender) {
        if (sender.hasPermission("scb.setrank")) {
            if (args.length > 1) {
                Rank rank = Rank.getRankFromName(args[1]);
                Player target = Bukkit.getServer().getPlayerExact(args[0]);

                if (target != null) {
                    main.getRankManager().setRank(target, rank);
                    String temp = "" + main.getRankManager().getRank(target);
                    String temp2 = temp.toUpperCase();

                    sender.sendMessage(main.color("&r&l(!) &a" + target.getName() +
                            "'s &rrank was set to " + main.getRankManager().getRank(target).getTag()));
                    target.sendMessage(main.color("&r&l(!) &rYour rank was set to " +
                            main.getRankManager().getRank(target).getTag()));
                } else {
                    boolean success;
                    try {
                        success = main.dataManager.setOfflinePlayerRank(args[0], rank);
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                    if (success) {
                        String temp = rank.name();
                        String temp2 = temp.toUpperCase();
                        sender.sendMessage(main.color("&r&l(!) &a" + args[0] +
                                "'s &rrank was set to &a" + temp2));
                    } else {
                        sender.sendMessage(main.color("&c&l(!) &rFailed to update player rank"));
                    }
                }
            } else {
                sender.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET + "Incorrect usage! Try doing: "
                        + ChatColor.GREEN + "/setrank <player> <rank>");
            }
        } else {
            sender.sendMessage(main.color("&c&l(!) &rYou need the rank &c&lADMIN&r to use this!"));
        }
    }

    private void partyChatCommand(String[] args, Player player) {
        if (main.getPartyManager() == null) {
            player.sendMessage(main.color("&c&l(!) &rParty system is not loaded."));
            return;
        }

        main.getPartyManager().togglePartyChat(player);
    }

    private void partyCommand(String[] args, Player player) {
        if (main.getPartyManager() == null) {
            player.sendMessage(main.color("&c&l(!) &rParty system is not loaded."));
            return;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendPartyHelp(player);
            return;
        }

        String sub = args[0].toLowerCase();

        if (sub.equals("invite") || sub.equals("add")) {
            if (args.length < 2) {
                player.sendMessage(main.color("&c&l(!) &rIncorrect Usage! Try doing: &e/party invite <player>"));
                return;
            }

            Player target = Bukkit.getPlayer(args[1]);
            main.getPartyManager().invite(player, target);
            return;
        }

        if (sub.equals("accept") || sub.equals("join")) {
            if (args.length < 2) {
                player.sendMessage(main.color("&c&l(!) &rIncorrect Usage! Try doing: &e/party accept <player>"));
                return;
            }

            Player inviter = Bukkit.getPlayer(args[1]);
            main.getPartyManager().accept(player, inviter);
            return;
        }

        if (sub.equals("reject") || sub.equals("deny")) {
            if (args.length < 2) {
                player.sendMessage(main.color("&c&l(!) &rIncorrect Usage! Try doing: &e/party reject <player>"));
                return;
            }

            Player inviter = Bukkit.getPlayer(args[1]);
            main.getPartyManager().reject(player, inviter);
            return;
        }

        if (sub.equals("leave")) {
            main.getPartyManager().leave(player);
            return;
        }

        if (sub.equals("disband")) {
            main.getPartyManager().disband(player, true);
            return;
        }

        if (sub.equals("kick") || sub.equals("remove")) {
            if (args.length < 2) {
                player.sendMessage(main.color("&c&l(!) &rIncorrect Usage! Try doing: &e/party kick <player>"));
                return;
            }

            Player target = Bukkit.getPlayer(args[1]);
            main.getPartyManager().kick(player, target);
            return;
        }

        if (sub.equals("promote") || sub.equals("leader") || sub.equals("makeleader")) {
            if (args.length < 2) {
                player.sendMessage(main.color("&c&l(!) &rIncorrect Usage! Try doing: &e/party promote <player>"));
                return;
            }

            Player target = Bukkit.getPlayer(args[1]);
            main.getPartyManager().promote(player, target);
            return;
        }

        if (sub.equals("list") || sub.equals("info")) {
            main.getPartyManager().list(player);
            return;
        }

        // /party <player> is a shortcut for /party invite <player>
        if (args.length == 1) {
            Player target = Bukkit.getPlayer(args[0]);
            if (target != null) {
                main.getPartyManager().invite(player, target);
                return;
            }
        }

        sendPartyHelp(player);
    }

    public void sendPartyHelp(Player player) {
        player.sendMessage(main.color("&8&m------------------------------------"));
        player.sendMessage(main.color("&6&lPARTY COMMANDS"));
        player.sendMessage(main.color("&e/party [invite] <player>&7: &rInvite a player"));
        player.sendMessage(main.color("&e/party accept <player>&7: &rAccept an invite"));
        player.sendMessage(main.color("&e/party reject <player>&7: &rReject an invite"));
        player.sendMessage(main.color("&e/party leave&7: &rLeave your party"));
        player.sendMessage(main.color("&e/party list&7: &rView members"));
        player.sendMessage(main.color("&e/party kick <player>&7: &rKick a member"));
        player.sendMessage(main.color("&e/party promote <player>&7: &rMake someone leader"));
        player.sendMessage(main.color("&e/party disband&7: &rDisband the party"));
        player.sendMessage(main.color("&e/partychat&7: &rToggle party chat"));
        player.sendMessage(main.color("&e/partychatmute&7: &rDisable party messages"));
        player.sendMessage(main.color("&8&m------------------------------------"));
    }

    private void friendsCommand(String[] args, Player player) {
        if (args.length == 0) {
            new FriendsGUI(main).inv.open(player);
            return;
        }

        String sub = args[0].toLowerCase();

        if (sub.equals("help")) {
            sendFriendsHelp(player);
            return;
        }

        if (sub.equals("requests")) {
            new FriendRequestsGUI(main).inv.open(player);
            return;
        }

        if (sub.equals("list")) {
            sendFriendsList(player);
            return;
        }

        if (args.length < 2) {
            sendFriendsHelp(player);
            return;
        }

        if (args.length < 2) {
            sendFriendsHelp(player);
            return;
        }

        String targetName = args[1];

        if (sub.equals("add")) {
            FriendsManager.FriendResult result = main.getFriendsManager().sendRequest(player, targetName);

            switch (result) {
                case REQUEST_SENT:
                    player.sendMessage(main.color("&a&l(!) &rFriend request sent to &e" + targetName + "&r!"));
                    break;

                case REQUEST_ACCEPTED:
                    player.sendMessage(main.color("&a&l(!) &rYou are now friends with &e" + targetName + "&r!"));
                    break;

                case PLAYER_NOT_FOUND:
                    player.sendMessage(main.color("&c&l(!) &rThat player could not be found."));
                    break;

                case CANNOT_ADD_SELF:
                    player.sendMessage(main.color("&c&l(!) &rYou cannot add yourself as a friend."));
                    break;

                case ALREADY_FRIENDS:
                    player.sendMessage(main.color("&c&l(!) &rYou are already friends with that player."));
                    break;

                case REQUEST_ALREADY_SENT:
                    player.sendMessage(main.color("&c&l(!) &rYou already sent that player a friend request."));
                    break;

                default:
                    player.sendMessage(main.color("&c&l(!) &rSomething went wrong while sending that friend request."));
                    break;
            }

            return;
        }

        if (sub.equals("accept")) {
            UUID senderUuid = main.getFriendsManager().findPlayerUuidByName(targetName);

            if (senderUuid == null) {
                player.sendMessage(main.color("&c&l(!) &rThat player could not be found."));
                return;
            }

            FriendsManager.FriendResult result = main.getFriendsManager().acceptRequest(player.getUniqueId(), senderUuid);

            if (result == FriendsManager.FriendResult.REQUEST_ACCEPTED) {
                player.sendMessage(main.color("&a&l(!) &rYou are now friends with &e" + targetName + "&r!"));
            } else if (result == FriendsManager.FriendResult.NO_REQUEST) {
                player.sendMessage(main.color("&c&l(!) &rYou do not have a friend request from that player."));
            } else {
                player.sendMessage(main.color("&c&l(!) &rSomething went wrong while accepting that friend request."));
            }

            return;
        }

        if (sub.equals("reject") || sub.equals("deny")) {
            UUID senderUuid = main.getFriendsManager().findPlayerUuidByName(targetName);

            if (senderUuid == null) {
                player.sendMessage(main.color("&c&l(!) &rThat player could not be found."));
                return;
            }

            FriendsManager.FriendResult result = main.getFriendsManager().rejectRequest(player.getUniqueId(), senderUuid);

            if (result == FriendsManager.FriendResult.REQUEST_REJECTED) {
                player.sendMessage(main.color("&c&l(!) &rRejected &e" + targetName + "'s &rfriend request."));
            } else if (result == FriendsManager.FriendResult.NO_REQUEST) {
                player.sendMessage(main.color("&c&l(!) &rYou do not have a friend request from that player."));
            } else {
                player.sendMessage(main.color("&c&l(!) &rSomething went wrong while rejecting that friend request."));
            }

            return;
        }

        if (sub.equals("remove") || sub.equals("delete")) {
            UUID friendUuid = main.getFriendsManager().findPlayerUuidByName(targetName);

            if (friendUuid == null) {
                player.sendMessage(main.color("&c&l(!) &rThat player could not be found."));
                return;
            }

            FriendsManager.FriendResult result = main.getFriendsManager().removeFriend(player.getUniqueId(), friendUuid);

            if (result == FriendsManager.FriendResult.FRIEND_REMOVED) {
                player.sendMessage(main.color("&a&l(!) &rRemoved &e" + targetName + " &rfrom your friends list."));
            } else if (result == FriendsManager.FriendResult.NOT_FRIENDS) {
                player.sendMessage(main.color("&c&l(!) &rYou are not friends with that player."));
            } else {
                player.sendMessage(main.color("&c&l(!) &rSomething went wrong while removing that friend."));
            }

            return;
        }

        sendFriendsHelp(player);
    }

    private void sendFriendsList(Player player) {
        List<FriendProfile> friends = main.getFriendsManager().getFriends(player.getUniqueId());

        friends.sort((first, second) -> {
            if (first.isOnline() && !second.isOnline()) {
                return -1;
            }

            if (!first.isOnline() && second.isOnline()) {
                return 1;
            }

            return first.getName().compareToIgnoreCase(second.getName());
        });

        player.sendMessage(main.color("&8&m--------------------------------"));
        player.sendMessage(main.color("&a&lFriends List &7(" + friends.size() + ")"));

        if (friends.isEmpty()) {
            player.sendMessage(main.color("&7You do not have any friends yet."));
            player.sendMessage(main.color("&7Add someone with &e/friends add <player>&7."));
            player.sendMessage(main.color("&8&m--------------------------------"));
            return;
        }

        StringBuilder list = new StringBuilder();

        for (int i = 0; i < friends.size(); i++) {
            FriendProfile friend = friends.get(i);

            if (i > 0) {
                list.append(main.color("&7, "));
            }

            if (friend.isOnline()) {
                list.append(main.color("&a")).append(friend.getName());
            } else {
                list.append(main.color("&7")).append(friend.getName());
            }
        }

        player.sendMessage(list.toString());
        player.sendMessage(main.color("&8&m--------------------------------"));
    }

    public void sendFriendsHelp(Player player) {
        player.sendMessage(main.color("&6&lFRIENDS COMMANDS"));
        player.sendMessage(main.color("&e/friends&7: &rOpen your friends list"));
        player.sendMessage(main.color("&e/friends list&7: &rList your friends"));
        player.sendMessage(main.color("&e/friends add <player>&7: &rSend a request"));
        player.sendMessage(main.color("&e/friends accept <player>&7: &rAccept a request"));
        player.sendMessage(main.color("&e/friends reject <player>&7: &rReject a request"));
        player.sendMessage(main.color("&e/friends remove <player>&7: &rRemove a friend"));
        player.sendMessage(main.color("&e/friends requests&7: &rView requests"));
    }

	private void candyAuraCommand(String[] args, Player player) {
		// Optional permission – remove this block if you want everyone to use it
		if (!player.hasPermission("cosmetic.candyaura")) {
			player.sendMessage(main.color("&c&l(!) &rYou don't have access to &dCandy Aura&r."));
			return;
		}

		Cosmetic candyAura = main.getCosmeticManager().registry().get(CosmeticCategory.TRAIL, "candy_aura");
		if (!candyAura.isUnlocked(player)) {
			player.sendMessage(candyAura.getUnlockMessage(player));
			return;
		}

		String mode = (args.length == 0) ? "toggle" : args[0].toLowerCase();
		switch (mode) {
		case "on":
			main.getCosmeticManager().equip(player, candyAura);
			player.sendMessage(main.color("&dCandy Aura &aenabled&d. Sweet!"));
			break;
		case "off":
			if (candyAura.id.equals(main.getCosmeticManager().getEquippedId(player, CosmeticCategory.TRAIL))) {
				main.getCosmeticManager().unequip(player, CosmeticCategory.TRAIL);
			}
			player.sendMessage(main.color("&dCandy Aura &cdisabled&d."));
			break;
		case "toggle":
		default:
			boolean nowEnabled = main.getCosmeticManager().toggle(player, candyAura);
			player.sendMessage(main.color(nowEnabled
					? "&dCandy Aura &aenabled&d. Sweet!"
					: "&dCandy Aura &cdisabled&d."));
			break;
		}
	}

    private void tokenCommand(CommandSender sender, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;

            if (!player.hasPermission("scb.giveTokens")) {
                player.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET + "You need the rank "
                        + ChatColor.RED + ChatColor.BOLD + "ADMIN " + ChatColor.RESET + "to use this command!");
                return;
            }
        }

        if (args.length != 3 || !args[0].equalsIgnoreCase("add")) {
            sender.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET
                    + "Incorrect usage! Try doing: " + ChatColor.GREEN + "/token add <player> <amount>");
            return;
        }

        String targetName = args[1];
        int num;

        try {
            num = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            sender.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET + "Please enter a number!");
            return;
        }

        if (num <= 0) {
            sender.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET + "Please enter a positive number!");
            return;
        }

        Player target = Bukkit.getServer().getPlayerExact(targetName);

        if (target != null) {
            PlayerData data = main.getDataManager().getPlayerData(target);

            if (data == null) {
                sender.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET
                        + "Could not load that player's data.");
                return;
            }

            data.tokens += num;

            sender.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET + "You gave "
                    + ChatColor.GREEN + target.getName() + ChatColor.RESET + " " + num + " Tokens!");

            target.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET
                    + "You were given " + num + " Tokens!");

            if (main.getGameManager().GetInstanceOfPlayer(target) == null) {
                main.getScoreboardManager().lobbyBoard(target);
            }

            main.getDataManager().saveData(data);
            return;
        }

        final int amount = num;

        Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
            try {
                boolean updated = main.getDataManager().addTokensToOfflinePlayer(targetName, amount);

                Bukkit.getScheduler().runTask(main, () -> {
                    if (updated) {
                        sender.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET + "You gave "
                                + ChatColor.GREEN + targetName + ChatColor.RESET + " " + amount
                                + " Tokens while they were offline!");
                    } else {
                        sender.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET
                                + "That player has never joined the server!");
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();

                Bukkit.getScheduler().runTask(main, () -> {
                    sender.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET
                            + "Could not give tokens to that player.");
                });
            }
        });
    }

	private void serverCommand(Player player) {
		player.sendMessage(main.color("&b&l(!) &rYou are currently connected to &2SCB-1"));
	}

	private void socialsCommand(Player player) {
        player.sendMessage(main.color("&r&m-------&e[Social Media]&r&m-------"));
        player.sendMessage("");
        player.sendMessage(main.color("&rDiscord: &ahttps://discord.gg/FSZpmY9FZB"));
        player.sendMessage(main.color("&rWebsite: &ahttps://www.minezone.club"));
        player.sendMessage(main.color("&rStore: &ahttps://www.minezone.club/store"));
        player.sendMessage(main.color("&rYouTube: &ahttps://www.youtube.com/@minezone6480"));
        player.sendMessage(main.color("&rTwitter: &ahttps://twitter.com/MinezoneMC"));
        player.sendMessage(main.color("&rTikTok: &ahttps://www.tiktok.com/@minezonemc"));
        player.sendMessage("");
        player.sendMessage(main.color("&r&m----------------------------"));
	}

	private void forceClassCommand(Player player, String[] args) {
		if (!player.hasPermission("scb.forceclass")) {
			player.sendMessage(main.color("&c&l(!) &rYou do not have permission for that!"));
			return;
		}

		Player targetPlayer;

		if (args.length == 1) {
			// /fc className - apply to self
			targetPlayer = player;
		} else if (args.length == 2) {
			// /fc className player - apply to specified player
			targetPlayer = Bukkit.getPlayer(args[1]);

			if (targetPlayer == null) {
				player.sendMessage(main.color("&c&l(!) &rPlayer not found!"));
				return;
			}
		} else {
			player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing /fc <className> [player]"));
			return;
		}

		GameInstance game = main.getGameManager().GetInstanceOfPlayer(targetPlayer);

		if (game == null) {
			player.sendMessage(main.color("&c&l(!) &r" + (targetPlayer == player ? "You are" : targetPlayer.getName() + " is") + " not in a game!"));
			return;
		}

		ClassType[] classes = ClassType.values();
		ClassType selectedClass = Arrays.stream(classes)
				.filter(clazz -> clazz.toString().equalsIgnoreCase(args[0]))
				.findFirst()
				.orElse(null);

		if (selectedClass == null) {
			player.sendMessage(main.color("&c&l(!) &rClass not found"));
			return;
		}

		if (!selectedClass.isPlayable()) {
			player.sendMessage(main.color("&c&l(!) &r" + selectedClass.getTag() + " &ris a holiday class and isn't active right now"));
			return;
		}

		BaseClass oldBaseClass = game.classes.get(targetPlayer);

		if (oldBaseClass == null) {
			player.sendMessage(main.color("&c&l(!) &r" + (targetPlayer == player ? "You don't" : targetPlayer.getName() + " doesn't") + " have a current class!"));
			return;
		}

		// Store old class in oldClasses map
		game.oldClasses.put(targetPlayer, oldBaseClass);

		// Reset old score if it exists
		if (oldBaseClass.score != null) {
			try {
				oldBaseClass.score.getScoreboard().resetScores(oldBaseClass.score.getEntry());
			} catch (Exception e) {
				e.printStackTrace();
			}
		}

		// Create new class instance
		BaseClass newBaseClass = selectedClass.GetClassInstance(game, targetPlayer);

		// Transfer all stats from old class
		newBaseClass.lives = oldBaseClass.lives;
		newBaseClass.tokens = oldBaseClass.tokens;
		newBaseClass.totalTokens = oldBaseClass.totalTokens;
		newBaseClass.totalExp = oldBaseClass.totalExp;
		newBaseClass.totalBattlePassXp = oldBaseClass.totalBattlePassXp;
		newBaseClass.totalKills = oldBaseClass.totalKills;
        newBaseClass.totalDeaths = oldBaseClass.totalDeaths;
		newBaseClass.bountyTarget = oldBaseClass.bountyTarget;

		// Create new scoreboard entry
		String scoreEntry = game.truncateString("" + selectedClass.getTag() + " " + ChatColor.WHITE + targetPlayer.getName(), 40);
		Score newScore = game.livesObjective.getScore(scoreEntry);
		newBaseClass.score = newScore;
		newScore.setScore(newBaseClass.lives);

		// Update class mappings
		game.classes.put(targetPlayer, newBaseClass);
		game.allClasses.put(targetPlayer, newBaseClass);

		// Update scoreboard
		game.sendScoreboardUpdate(targetPlayer);

		// Update display name
		if (targetPlayer.hasPermission("scb.chat"))
			targetPlayer.setDisplayName("" + targetPlayer.getName() + " " + selectedClass.getTag());
		else targetPlayer.setDisplayName("" + targetPlayer.getName() + " " + selectedClass.getTag() + ChatColor.GRAY);

		// Clear inventory and load new class
		for (PotionEffect type : targetPlayer.getActivePotionEffects()) targetPlayer.removePotionEffect(type.getType());
		targetPlayer.getInventory().clear();
		newBaseClass.loadPlayer();

		String message = "&a&l(!) &r&e" + targetPlayer.getName() + "&r's class was set to " + selectedClass.getTag();
		newBaseClass.tellAll(main.color(message));
	}

	private void healCommand(Player player, String[] args) {
        GameInstance game = main.getGameManager().GetInstanceOfPlayer(player);

        if (args.length > 1) {
            player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing: &e/heal &ror &e/heal <player>"));
            return;
        }

        if (game == null) {
            player.sendMessage(main.color("&c&l(!) &rYou are not in a game"));
            return;
        }

        if (!player.hasPermission("scb.heal")) {
			player.sendMessage(main.color("&c&l(!) &rYou do not have permission for that!"));
			return;
		}

		Player targetPlayer;

		if (args.length == 0) {
			targetPlayer = player;
		} else {
			targetPlayer = Bukkit.getPlayer(args[0]);

			if (targetPlayer == null) {
				player.sendMessage(main.color("&c&l(!) &rPlayer not found!"));
				return;
			}
		}

		// Fully heal the player to their maximum health
		double maxHealth = targetPlayer.getMaxHealth();
		targetPlayer.setHealth(maxHealth);

        game.TellAll("&a&l(!) &r&e" + targetPlayer.getName() + " &rwas healed");
        targetPlayer.playSound(player.getLocation(), Sound.SUCCESSFUL_HIT, 1, 1);
        if (!targetPlayer.equals(player)) player.playSound(player.getLocation(), Sound.SUCCESSFUL_HIT, 1, 1);
	}

	private void soundCommand(String[] args, Player player) {
		if (!player.hasPermission("scb.sound")) {
			player.sendMessage(main.color("&c&l(!) &rYou do not have permission for that!"));
			return;
		}

		if (args.length < 1) {
			// Display all sounds in a clickable list
			displaySoundList(player);
			return;
		}

		Location location = player.getLocation();

		try {
			Sound sound = Sound.valueOf(args[0].toUpperCase()); // Get the Sound enum value
			float volume = 1.0f; // Default volume
			float pitch = 1.0f; // Default pitch

			// Parse pitch if provided
			if (args.length >= 2) {
				pitch = Float.parseFloat(args[1]);
			}

			// Parse volume if provided
			if (args.length >= 3) {
				volume = Float.parseFloat(args[2]);
			}

			// Play the sound to everyone in the world
			player.getWorld().playSound(location, sound, volume, pitch);
			player.sendMessage(ChatColor.GREEN + "Played sound: " + sound.name() + " with pitch " + pitch
					+ " and volume " + volume);
		} catch (IllegalArgumentException e) {
			player.sendMessage(ChatColor.RED + "Invalid sound name.");
		}
	}

	private void displaySoundList(Player player) {
		player.sendMessage(ChatColor.GOLD + "=== Click a Sound to Play It ===");

		for (Sound sound : Sound.values()) {
			// Create a clickable TextComponent for each sound
			TextComponent soundMessage = new TextComponent(ChatColor.AQUA + "- " + sound.name());
			soundMessage.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/sound " + sound.name()));

			// Send the clickable message to the player
			player.spigot().sendMessage(soundMessage);
		}

		player.sendMessage(ChatColor.GOLD + "=== End of Sound List ===");
	}

	private void lactateCommand(Player player) {
		if (player.hasPermission("scb.lactate")) {
			Location loc = player.getLocation();
			loc.setY(loc.getY() + 0.7);
			player.sendMessage(main.color("&r&l(!) &rYou have &r&lLACTATED!"));
			player.getWorld().playSound(loc, Sound.COW_HURT, 1, 1);
			sendParticle(player, loc, EnumParticle.SNOWBALL, 300, 0.8f, 0.0f, -0.3f, 0.0f);
		} else {
			player.sendMessage(main.color("&c&l(!) &rYou need the rank &5&lSUPREME &rto use this command!"));
		}
	}
	
	public static void sendParticle(Player player, Location location, EnumParticle particle, int amount, float speed,
			float offsetX, float offsetY, float offsetZ) {
		PacketPlayOutWorldParticles particles = new PacketPlayOutWorldParticles(particle, true, (float) location.getX(),
				(float) location.getY(), (float) location.getZ(), offsetX, offsetY, offsetZ, speed, amount);

		for (Player players : Bukkit.getOnlinePlayers())
			((CraftPlayer) players).getHandle().playerConnection.sendPacket(particles);
	}

	private void soundNMSCommand(String[] args, Player player) {
		if (!player.hasPermission("scb.soundnms")) {
			player.sendMessage(main.color("&c&l(!) &rYou do not have permission for that!"));
			return;
		}

		// Handle list command
		if (args.length > 0 && args[0].equalsIgnoreCase("list")) {
			List<String> allSounds = getAllNMSSounds();
			int page = args.length > 1 ? tryParseInt(args[1], 1) : 1;
			displayPaginatedSoundList(player, allSounds, page);
			return;
		}

		// Handle sound playing
		if (args.length < 1) {
			player.sendMessage(ChatColor.RED + "Usage: /soundnms (sn) <name> [pitch] [volume]");
			player.sendMessage(ChatColor.GRAY + "Or /soundnms (sn) list [page] to see all sounds");
			return;
		}

		try {
			float volume = 10.0f;
			float pitch = 1.0f;

			if (args.length >= 2)
				pitch = Float.parseFloat(args[1]);
			if (args.length >= 3)
				volume = Float.parseFloat(args[2]);

			// Play sound using NMS
			String soundName = args[0].toLowerCase();
			SoundManager.playNMSSoundToAll(player, soundName, volume, pitch);

			player.sendMessage(
					ChatColor.GREEN + "Played sound: " + soundName + " (Pitch: " + pitch + ", Volume: " + volume + ")");

		} catch (NumberFormatException e) {
			player.sendMessage(ChatColor.RED + "Invalid number format for pitch/volume");
		} catch (Exception e) {
			player.sendMessage(ChatColor.RED + "Error playing sound: " + e.getMessage());
			if (player.hasPermission("scb.sound.debug")) {
				player.sendMessage(ChatColor.GRAY + "Technical: " + e);
			}
		}
	}

	private void displayPaginatedSoundList(Player player, List<String> sounds, int page) {
		if (sounds.isEmpty()) {
			player.sendMessage(ChatColor.RED + "No sounds found in registry!");
			return;
		}

		int perPage = 25;
		int totalPages = (int) Math.ceil((double) sounds.size() / perPage);
		page = Math.max(1, Math.min(page, totalPages));

		player.sendMessage(ChatColor.GOLD + "=== Available Sounds (Page " + page + "/" + totalPages + ") ===");

		int start = (page - 1) * perPage;
		int end = Math.min(start + perPage, sounds.size());

		for (int i = start; i < end; i++) {
			// Create a clickable TextComponent for each sound
			TextComponent soundMessage = new TextComponent(ChatColor.YELLOW + "- " + sounds.get(i));
			soundMessage.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/soundnms " + sounds.get(i)));

			// Send the clickable message to the player
			player.spigot().sendMessage(soundMessage);
		}

		player.sendMessage(ChatColor.GOLD + "=====================");
		player.sendMessage(ChatColor.GRAY + "Use /soundnms list <page> to see more sounds");
	}

	public List<String> getAllNMSSounds() {
		return Arrays.asList(
				// Ambient sounds
				"ambient.cave.cave", "ambient.weather.rain", "ambient.weather.thunder",

				// Player/entity hurt sounds
				"game.player.hurt.fall.big", "game.neutral.hurt.fall.big", "game.hostile.hurt.fall.big",
				"game.player.hurt.fall.small", "game.neutral.hurt.fall.small", "game.hostile.hurt.fall.small",
				"game.player.hurt", "game.neutral.hurt", "game.hostile.hurt", "game.player.die", "game.neutral.die",
				"game.hostile.die",

				// Dig/break sounds
				"dig.cloth", "dig.glass", "game.potion.smash", "dig.grass", "dig.gravel", "dig.sand", "dig.snow",
				"dig.stone", "dig.wood",

				// Fire sounds
				"fire.fire", "fire.ignite", "item.fireCharge.use",

				// Firework sounds
				"fireworks.blast", "fireworks.blast_far", "fireworks.largeBlast", "fireworks.largeBlast_far",
				"fireworks.launch", "fireworks.twinkle", "fireworks.twinkle_far",

				// Swim sounds
				"game.player.swim.splash", "game.neutral.swim.splash", "game.hostile.swim.splash", "game.player.swim",
				"game.neutral.swim", "game.hostile.swim",

				// Liquid sounds
				"liquid.lava", "liquid.lavapop", "liquid.water",

				// Minecart sounds
				"minecart.base", "minecart.inside",

				// Note block sounds
				"note.bass", "note.bassattack", "note.bd", "note.harp", "note.hat", "note.pling", "note.snare",

				// Portal sounds
				"portal.portal", "portal.travel", "portal.trigger",

				// Random sounds
				"random.anvil_break", "random.anvil_land", "random.anvil_use", "random.bow", "random.bowhit",
				"random.break", "random.burp", "random.chestclosed", "random.chestopen", "gui.button.press",
				"random.click", "random.door_open", "random.door_close", "random.drink", "random.eat", "random.explode",
				"random.fizz", "game.tnt.primed", "creeper.primed", "random.levelup", "random.orb", "random.pop",
				"random.splash", "random.successful_hit", "random.wood_click",

				// Step sounds
				"step.cloth", "step.grass", "step.gravel", "step.ladder", "step.sand", "step.snow", "step.stone",
				"step.wood",

				// Piston sounds
				"tile.piston.in", "tile.piston.out",

				// Mob sounds
				"mob.bat.death", "mob.bat.hurt", "mob.bat.idle", "mob.bat.loop", "mob.bat.takeoff", "mob.blaze.breathe",
				"mob.blaze.death", "mob.blaze.hit", "mob.cat.hiss", "mob.cat.hitt", "mob.cat.meow", "mob.cat.purr",
				"mob.cat.purreow", "mob.chicken.hurt", "mob.chicken.plop", "mob.chicken.say", "mob.chicken.step",
				"mob.cow.hurt", "mob.cow.say", "mob.cow.step", "mob.creeper.death", "mob.creeper.say",
				"mob.enderdragon.end", "mob.enderdragon.growl", "mob.enderdragon.hit", "mob.enderdragon.wings",
				"mob.endermen.death", "mob.endermen.hit", "mob.endermen.idle", "mob.endermen.portal",
				"mob.endermen.scream", "mob.endermen.stare", "mob.ghast.affectionate_scream", "mob.ghast.charge",
				"mob.ghast.death", "mob.ghast.fireball", "mob.ghast.moan", "mob.ghast.scream", "mob.guardian.hit",
				"mob.guardian.idle", "mob.guardian.death", "mob.guardian.elder.hit", "mob.guardian.elder.idle",
				"mob.guardian.elder.death", "mob.guardian.land.hit", "mob.guardian.land.idle",
				"mob.guardian.land.death", "mob.guardian.curse", "mob.guardian.attack", "mob.guardian.flop",
				"mob.horse.angry", "mob.horse.armor", "mob.horse.breathe", "mob.horse.death", "mob.horse.donkey.angry",
				"mob.horse.donkey.death", "mob.horse.donkey.hit", "mob.horse.donkey.idle", "mob.horse.gallop",
				"mob.horse.hit", "mob.horse.idle", "mob.horse.jump", "mob.horse.land", "mob.horse.leather",
				"mob.horse.skeleton.death", "mob.horse.skeleton.hit", "mob.horse.skeleton.idle", "mob.horse.soft",
				"mob.horse.wood", "mob.horse.zombie.death", "mob.horse.zombie.hit", "mob.horse.zombie.idle",
				"mob.irongolem.death", "mob.irongolem.hit", "mob.irongolem.throw", "mob.irongolem.walk",
				"mob.magmacube.big", "mob.magmacube.jump", "mob.magmacube.small", "mob.pig.death", "mob.pig.say",
				"mob.pig.step", "mob.rabbit.hurt", "mob.rabbit.idle", "mob.rabbit.hop", "mob.rabbit.death",
				"mob.sheep.say", "mob.sheep.shear", "mob.sheep.step", "mob.silverfish.hit", "mob.silverfish.kill",
				"mob.silverfish.say", "mob.silverfish.step", "mob.skeleton.death", "mob.skeleton.hurt",
				"mob.skeleton.say", "mob.skeleton.step", "mob.slime.attack", "mob.slime.big", "mob.slime.small",
				"mob.spider.death", "mob.spider.say", "mob.spider.step", "mob.villager.death", "mob.villager.haggle",
				"mob.villager.hit", "mob.villager.idle", "mob.villager.no", "mob.villager.yes", "mob.wither.death",
				"mob.wither.hurt", "mob.wither.idle", "mob.wither.shoot", "mob.wither.spawn", "mob.wolf.bark",
				"mob.wolf.death", "mob.wolf.growl", "mob.wolf.howl", "mob.wolf.hurt", "mob.wolf.panting",
				"mob.wolf.shake", "mob.wolf.step", "mob.wolf.whine", "mob.zombie.death", "mob.zombie.hurt",
				"mob.zombie.infect", "mob.zombie.metal", "mob.zombie.remedy", "mob.zombie.say", "mob.zombie.step",
				"mob.zombie.unfect", "mob.zombie.wood", "mob.zombie.woodbreak", "mob.zombiepig.zpig",
				"mob.zombiepig.zpigangry", "mob.zombiepig.zpigdeath", "mob.zombiepig.zpighurt",

				// Music/record sounds
				"records.11", "records.13", "records.blocks", "records.cat", "records.chirp", "records.far",
				"records.mall", "records.mellohi", "records.stal", "records.strad", "records.wait", "records.ward",
				"music.menu", "music.game", "music.game.creative", "music.game.end", "music.game.end.dragon",
				"music.game.end.credits", "music.game.nether");
	}

	public void colorCommand(String[] args, Player player) {
		List<ChatColor> colors = Arrays.asList(ChatColor.WHITE, ChatColor.YELLOW, ChatColor.GOLD, ChatColor.GREEN,
				ChatColor.DARK_GREEN, ChatColor.AQUA, ChatColor.DARK_AQUA, ChatColor.BLUE, ChatColor.DARK_BLUE,
				ChatColor.LIGHT_PURPLE, ChatColor.DARK_PURPLE, ChatColor.RED, ChatColor.DARK_RED, ChatColor.GRAY,
				ChatColor.DARK_GRAY, ChatColor.BLACK, ChatColor.RESET);

		PlayerData data = main.getDataManager().getPlayerData(player);

		if (player.hasPermission("scb.color")) {
			if (data != null) {
				try {
					if (args.length == 0 || !colors.contains(ChatColor.valueOf(args[0].toUpperCase()))) {
						colorMessage(player, colors);
					} else if (args[0].equalsIgnoreCase("reset")) {
						player.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET + "Changed your display name to "
								+ ChatColor.RESET + player.getName());
						data.color = "";
					} else {
						player.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET + "Changed your display name to "
								+ ChatColor.valueOf(args[0].toUpperCase()) + player.getName());
						data.color = args[0].toUpperCase();
					}
				} catch (IllegalArgumentException e) {
					colorMessage(player, colors);
				}
			}
		} else {
			player.sendMessage(
					"" + ChatColor.DARK_RED + ChatColor.BOLD + "(!) " + ChatColor.RESET + "You need the rank "
							+ ChatColor.BLUE + ChatColor.BOLD + "PRO " + ChatColor.RESET + "to use this command");
		}
	}

	private void colorMessage(Player player, List<ChatColor> colors) {
		player.sendMessage(main.color("&f&l----------------------------------------"));
		player.sendMessage(main.color("&r&l(!) &rClick on a color below to select it:"));
		TextComponent[] colorText = new TextComponent[colors.size() - 1];
		int i = 0;
		for (ChatColor color : colors) {
			if (color != ChatColor.RESET) {
				TextComponent message = new TextComponent(WordUtils.capitalizeFully(color.name().replace('_', ' ')));
				if (i < colorText.length)
					message.addExtra(ChatColor.GRAY + ", ");
				message.setColor(color.asBungee());
				message.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/color " + color.name()));
				colorText[i] = message;
				i++;
			}
		}
		player.spigot().sendMessage(colorText);
		TextComponent message = new TextComponent("Click here to reset color");
		message.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/color RESET"));
		player.spigot().sendMessage(message);
		player.sendMessage(main.color("&f&l----------------------------------------"));
	}

	private void purchaseCommand(String[] args, Player player) {
		if (!player.hasPermission("scb.purchases")) {
			player.sendMessage(main.color("&c&l(!) &rYou do not have permission for that!"));
			return;
		}

		if (args.length == 0) {
            player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing: &e/purchases buy&r/&eget <className>"));
            return;
		}

		switch (args[0].toLowerCase()) {
		case "get":
			purchaseGetCommand(player, args);
			break;
		case "buy":
			if (args.length == 1) {
				player.sendMessage("Not enough arguments");
				return;
			}

			purchaseBuyCommand(args, player);
			break;
		}
	}

    private void purchaseGetCommand(Player player, String[] args) {
        PlayerData data = main.getDataManager().getPlayerData(player);

        // Filter by class name if argument provided
        ClassType filter = null;
        if (args.length > 1) {
            for (ClassType type : ClassType.values()) {
                if (type.name().equalsIgnoreCase(args[1])) {
                    filter = type;
                    break;
                }
            }
            if (filter == null) {
                player.sendMessage(main.color("&cUnknown class: &e" + args[1]));
                return;
            }
        }

        player.sendMessage(main.color("&6&l=========== Your Class Data ==========="));

        if (data.playerClasses.isEmpty()) {
            player.sendMessage(main.color("&cYou have no class data."));
            player.sendMessage(main.color("&6&l=================================="));
            return;
        }

        boolean found = false;
        for (Entry<Integer, ClassDetails> entry : data.playerClasses.entrySet()) {
            int classId = entry.getKey();
            ClassDetails details = entry.getValue();

            ClassType classType = ClassType.getById(classId);

            // Skip if filtering and this isn't the target class
            if (filter != null && classType != filter) continue;
            found = true;

            String className = classType != null ? classType.getTag() : "Unknown";
            player.sendMessage(main.color("&e&l" + className + " &7(#" + classId + ")"));

            String winRate = String.format("%.1f",
                    details.gamesPlayed == 0
                            ? 0
                            : (details.gamesWon * 100.0f / details.gamesPlayed)
            );

            player.sendMessage(main.color(
                            "&f  Games Played: &e" + details.gamesPlayed +
                            "&f  Games Won: &e" + details.gamesWon +
                            "&f  Win Rate: &e" + winRate + "%"
            ));

            StringBuilder rewards = new StringBuilder("&f  Rewards: ");
            boolean[] rewardFlags = {details.reward1, details.reward2, details.reward3, details.reward4, details.reward5};
            for (int i = 0; i < rewardFlags.length; i++) {
                rewards.append(boolColor(rewardFlags[i])).append("[R").append(i + 1).append("]  ");
            }
            player.sendMessage(main.color(rewards.toString()));

            player.sendMessage(main.color("&8  ───────────────────────────"));
        }

        if (!found) {
            player.sendMessage(main.color("&fNo data found for class: " + filter.getTag()));
        }

        player.sendMessage(main.color("&6&l======================================="));
    }

    private String boolColor(boolean value) {
        return value ? "&a" : "&c";
    }

	private void purchaseBuyCommand(String[] args, Player player) {
		int classID = Integer.parseInt(args[1]);
		PlayerData playerData = main.getDataManager().getPlayerData(player);
		ClassDetails details = playerData.playerClasses.get(classID);

		if (details == null) {
			details = new ClassDetails();
			playerData.playerClasses.put(classID, details);
		}
		details.setPurchased();
		player.sendMessage("Class Purchased!");
	}

	private void startGameCommand(Player player) {
		if (!player.hasPermission("scb.startGame")) {
			player.sendMessage(main.color("&c&l(!) &rYou do not have permission for that!"));
			return;
		}

		GameInstance game = main.getGameManager().GetInstanceOfPlayer(player);

		if (game != null) {
			if (game.state != GameState.WAITING) {
				if (game.state == GameState.STARTED)
					player.sendMessage(main.color("&c&l(!) &rGame is already in progress!"));
				else if (game.state == GameState.ENDED)
					player.sendMessage(main.color("&c&l(!) &rGame has already ended!"));
				return;
			}

			if (game.players.size() == 0) {
				player.sendMessage(main.color("&c&l(!) &rNot enough players to start!"));
				return;
			}

			game.getGameSettings().forceStartGame(true);
			return;
		}

		anthony.flagwars.FWGameInstance fwGame = main.getFwGameManager().getInstanceOfPlayer(player);

		if (fwGame == null) {
			player.sendMessage(main.color("&c&l(!) &rYou are not in a game!"));
			return;
		}

		if (fwGame.getState() == anthony.flagwars.FWGameState.IN_PROGRESS) {
			player.sendMessage(main.color("&c&l(!) &rGame is already in progress!"));
			return;
		}
		if (fwGame.getState() == anthony.flagwars.FWGameState.ENDING) {
			player.sendMessage(main.color("&c&l(!) &rGame has already ended!"));
			return;
		}

		if (fwGame.countPlayers() == 0) {
			player.sendMessage(main.color("&c&l(!) &rNot enough players to start!"));
			return;
		}

		fwGame.forceStartGame();
	}

	private void setFrenzyCommand(Player player) {
		if (!player.hasPermission("scb.frenzy")) {
			player.sendMessage(main.color("&c&l(!) &rYou do not have permission for that!"));
			return;
		}

		GameInstance game = main.getGameManager().GetInstanceOfPlayer(player);

		if (game == null) {
			player.sendMessage(main.color("&c&l(!) &rYou are not in a game!"));
			return;
		}

		if (game.state != GameState.WAITING) {
			if (game.state == GameState.STARTED)
				player.sendMessage(main.color("&c&l(!) &rGame is already in progress!"));
			else if (game.state == GameState.ENDED)
				player.sendMessage(main.color("&c&l(!) &rGame has already ended!"));
			return;
		}

		game.getGameSettings().changeGameType();
		// Frenzy gives random classes: no class selector. Switching back to Classic gives it back
		if (game.gameType == GameType.FRENZY) game.removeClassSelectors();
		else game.restoreClassSelectors();
	}

	private void flyCommand(Player player) {
		GameInstance game = main.getGameManager().GetInstanceOfPlayer(player);
		PlayerData flyData = main.getDataManager().getPlayerData(player);

		if (game != null) {
			player.sendMessage(main.color("&c&l(!) &rYou cannot use this in game!"));
			return;
		}

		if (main.getParkour().players.containsKey(player)) {
			player.sendMessage(main.color("&c&l(!) &rYou cannot use this now!"));
			return;
		}

		if (!player.hasPermission("scb.fly")) {
			player.sendMessage(main.color("&c&l(!) &rYou need the rank &9&lPRO &rto use this command!"));
			return;
		}

		if (flyData != null) {
			resetDoubleJump(player);
			if (flyData.fly == 0) {
				player.sendMessage(main.color("&e&l(!) &rYou have enabled flight!"));
				flyData.fly = 1;
			} else {
				player.sendMessage(main.color("&e&l(!) &rYou have disabled flight!"));
				flyData.fly = 0;
			}
			main.getDataManager().saveData(flyData); // Save even when server restarts
		}
	}

	private void itemsCommand(String[] args, Player player) {
		GameInstance game = main.getGameManager().GetInstanceOfPlayer(player);

		if (args.length > 2) {
			player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing: &e/items &ror &e/items <item>"));
			return;
		}

		if (game == null) {
			player.sendMessage(main.color("&c&l(!) &rYou are not in a game"));
			return;
		}

		if (!player.hasPermission("scb.items")) {
			player.sendMessage(main.color("&c&l(!) &rYou do not have permission for that!"));
			return;
		}

        Player targetPlayer;
        if (args.length <= 1) {
            targetPlayer = player;
        } else {
            targetPlayer = Bukkit.getPlayer(args[1]);
            if (targetPlayer == null) {
                player.sendMessage(main.color("&c&l(!) &rPlayer not found!"));
                return;
            }
        }

        if (args.length == 0) {
            for (GameLootDrops loot : GameLootDrops.values()) {
                targetPlayer.getInventory().addItem(loot.getItem());
            }
            game.TellAll(getItemCommandMessage(targetPlayer, null));
            return;
        }

        String itemString = args[0];
        for (GameLootDrops lootDrops : GameLootDrops.values()) {
            if (lootDrops.toString().equalsIgnoreCase(itemString)) {
                targetPlayer.getInventory().addItem(lootDrops.getItem());
                game.TellAll(getItemCommandMessage(targetPlayer, lootDrops.getItem().getItemMeta().getDisplayName()));
                return;
            }
        }

        player.sendMessage(main.color("&c&l(!) &rItem not found!"));
	}

    private String getItemCommandMessage(Player targetPlayer, String itemName) {
        String prefix = "&a&l(!) &r&e" + targetPlayer.getName() + " &r";
        if (itemName == null)
            return prefix + "received all item drops";
        return prefix + "received " + itemName;
    }

    private void setLivesCommand(String[] args, Player player) {
		if (args.length < 2) {
			player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing: &e/setlives <player> <num>"));
			return;
		}

		int num;

		try {
			num = Integer.parseInt(args[1]);
		} catch (NumberFormatException ex) {
			player.sendMessage(main.color("&r&l(!) &rPlease specify number of lives"));
			return;
		}

		if (num <= 0) {
			player.sendMessage(main.color("&c&l(!) &rNumber of lives must be greater than zero!"));
			return;
		}

		Player target = Bukkit.getServer().getPlayerExact(args[0]);

		if (target == null) {
			player.sendMessage(main.color("&c&l(!) &rPlease specify a player!"));
			return;
		}

		GameInstance game = main.getGameManager().GetInstanceOfPlayer(target);

		if (game == null) {
			player.sendMessage(main.color("&c&l(!) &rThis player is not in a game!"));
			return;
		}

		if (game.state != GameState.STARTED) {
			player.sendMessage(main.color("&c&l(!) &rGame must be started to use!"));
			return;
		}

		BaseClass baseClass = game.classes.get(target);

		if (baseClass == null) {
			player.sendMessage(main.color("&c&l(!) &rTarget player doesn't have a class assigned."));
			return;
		}

		if (!player.hasPermission("scb.setlives")) {
			player.sendMessage(main.color("&c&l(!) &rYou do not have permission for that!"));
			return;
		}

		baseClass.lives = num;
		player.sendMessage(main.color("&2&l(!) &rYou set &e" + target.getName() + "&r's lives to &e" + num));
		baseClass.score.setScore(baseClass.lives);
	}

	private void gameStatsCommand(String[] args, Player player) {
		GameInstance currentGame = main.getGameManager().GetInstanceOfPlayer(player);

		// Player is in a game
		if (currentGame != null && currentGame.state == GameState.STARTED) {
			player.sendMessage(main.color("&c&l(!) &rYou cannot use this in a game!"));
			return;
		}

		anthony.SuperCraftBrawl.Game.MatchStats i = main.gameStats.get(player);
		// No stats available
		if (i == null) {
			player.sendMessage(main.color("&c&l(!) &rThis game's stats have expired or are unavailable."));
			return;
		}

		// Game in progress
		if (!i.hasEnded()) {
			player.sendMessage(main.color("&c&l(!) &rThis game is still in progress. No stats available."));
			return;
		}

		// Open stats
		try {
			new GameStatsGUI(main, i).inv.open(player);
		} catch (NullPointerException ex) {
			player.sendMessage(main.color("&c&l(!) &rThis game's stats cannot be viewed. Did a player leave early?"));
		}
	}

	private void mapsCommand(String[] args, Player player) {
		if (args.length != 0) {
			player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing: &e/maps"));
			return;
		}

		new GameSelectorGUI(main).inv.open(player);

//		// Send the message to the player
//		player.sendMessage(ChatColorHelper.color(createMapsString()));
	}

	private void fishingCommand(String[] args, Player player) {
		if (args.length != 0) {
			player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing: &e/fishing"));
			return;
		}

		new FishingGUI(main, null).inv.open(player);
	}

	private void cosmeticsCommand(String[] args, Player player) {
		if (args.length != 0) {
			player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing: &e/cosmetics"));
			return;
		}

		new CosmeticsGUI(main).inv.open(player);
	}

	private String createMapsString() {
		StringBuilder stringBuilder = new StringBuilder();
		String HEADERCOLOR = "&e&l";

		List<Maps> classicCuratedMaps = Maps.filterMaps(GameType.CLASSIC, Maps.Category.CURATED, null, null);
		List<Maps> duelCuratedMaps = Maps.filterMaps(GameType.DUEL, Maps.Category.CURATED, null, null);
		List<Maps> curatedMaps = new ArrayList<>(classicCuratedMaps);
		curatedMaps.addAll(duelCuratedMaps);

		List<Maps> classicCasualMaps = Maps.filterMaps(GameType.CLASSIC, Maps.Category.CASUAL, null, null);
		List<Maps> duelCasualMaps = Maps.filterMaps(GameType.DUEL, Maps.Category.CASUAL, null, null);
		List<Maps> casualMaps = new ArrayList<>(classicCasualMaps);
		casualMaps.addAll(duelCasualMaps);

		List<Maps> classicVaultedMaps = Maps.filterMaps(GameType.CLASSIC, Maps.Category.VAULTED, null, null);
		List<Maps> duelVaultedMaps = Maps.filterMaps(GameType.DUEL, Maps.Category.VAULTED, null, null);
		List<Maps> vaultedMaps = new ArrayList<>(classicVaultedMaps);
		vaultedMaps.addAll(duelVaultedMaps);

		stringBuilder.append("&f&l----------------------------------------");
		stringBuilder.append(HEADERCOLOR).append("\nCURATED MAPS: (").append(curatedMaps.size()).append(")\n");

		// Get Classic maps for Curated category
		appendMaps(GameType.CLASSIC, Maps.Category.CURATED, stringBuilder);

		// Get Duels maps for Curated category
		appendMaps(GameType.DUEL, Maps.Category.CURATED, stringBuilder);

		// Now for Casual Maps section
		stringBuilder.append(HEADERCOLOR).append(" \nCASUAL MAPS: (").append(casualMaps.size()).append(")\n");

		// Get Classic maps for Casual category
		appendMaps(GameType.CLASSIC, Maps.Category.CASUAL, stringBuilder);

		// Get Duels maps for Casual category
		appendMaps(GameType.DUEL, Maps.Category.CASUAL, stringBuilder);

		// Now for Vaulted Maps section
		stringBuilder.append(HEADERCOLOR).append(" \nVAULTED MAPS: (").append(vaultedMaps.size()).append(")\n");

		// Get Classic maps for Vaulted category
		appendMaps(GameType.CLASSIC, Maps.Category.VAULTED, stringBuilder);

		// Get Duels maps for Vaulted category
		appendMaps(GameType.DUEL, Maps.Category.VAULTED, stringBuilder);

		stringBuilder.append("&f&l----------------------------------------");

		return stringBuilder.toString();
	}

	private void appendMaps(GameType gameMode, Maps.Category category, StringBuilder stringBuilder) {
		List<Maps> maps = Maps.filterMaps(gameMode, category, null, null);
		Maps.sortMaps(maps, Maps.Sorter.ALPHABETICAL);

		appendColorAndComma(stringBuilder, maps, gameMode);
	}

	private void appendColorAndComma(StringBuilder stringBuilder, List<Maps> mapsList, GameType gameMode) {
		String color = "";

		if (gameMode == GameType.CLASSIC) {
			color = "&a";
		} else if (gameMode == GameType.DUEL)
			color = "&b";

		for (int i = 0; i < mapsList.size(); i++) {
			stringBuilder.append(color).append(mapsList.get(i).getName());

			if (i < mapsList.size() - 1) {
				stringBuilder.append("&7, ");
			}
		}
		stringBuilder.append("\n"); // Newline after each map group
	}

	private void duelCommand(String[] args, Player player) {
		if (args.length == 0) {
			player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing: &e/duel <player>"));
			return;
		}

		Player targetPlayer = Bukkit.getPlayer(args[0]);

		if (targetPlayer != null) {
			if (targetPlayer != player) {

			} else
				player.sendMessage(main.color("&c&l(!) &rSilly you! You can't duel yourself!"));
		} else
			player.sendMessage(main.color("&c&l(!) &rThe specified player is not online!"));
	}

	private void joinCommand(String[] args, Player player) {
		if (args.length == 0) {
			player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing: &e/join <map>"));
			return;
		}

		if (args[0].equalsIgnoreCase("flagwars") || args[0].equalsIgnoreCase("fw")) {
			joinFlagWars(args, player);
			return;
		}

		String mapName = args[0];
		GameInstance gameSpectator = main.getGameManager().GetInstanceOfSpectator(player);

		if (gameSpectator != null || main.getFwGameManager().getInstanceOfSpectator(player) != null) {
			player.sendMessage(main.color("&c&l(!) &rYou are currently spectating a game!"));
			return;
		}

		Maps map = null;

		for (Maps maps : Maps.values()) {
			if (maps.toString().equalsIgnoreCase(mapName)) {
				map = maps;
				break;
			}
		}

		if (map == null) {
			player.sendMessage(main.color("&c&l(!) &rThis map does not exist! Use &e/maps &rto see all maps"));
			return;
		}

		// The "game is starting" link works from another game's lobby too
		if (!main.getGameManager().leaveLobbyToJoin(player, null, map)) return;

		main.getGameManager().JoinMap(player, map);
	}

	/** /join flagwars [solo|duo] [map], in either order - solo and any map by default. */
	private void joinFlagWars(String[] args, Player player) {
		FWGameMode mode = FWGameMode.SOLO;
		anthony.flagwars.map.FWMapConfig map = null;
		for (int i = 1; i < args.length; i++) {
			if (args[i].equalsIgnoreCase("duo") || args[i].equalsIgnoreCase("duos")) {
				mode = FWGameMode.DUO;
			} else if (args[i].equalsIgnoreCase("solo") || args[i].equalsIgnoreCase("solos")) {
				mode = FWGameMode.SOLO;
			} else {
				map = main.getFwGameManager().getPlayableMap(args[i]);
				if (map == null) {
					player.sendMessage(main.color("&c&l(!) &rThere's no Flag Wars map called &e" + args[i]
							+ "&r. Try: &e/join flagwars <map>"));
					return;
				}
			}
		}

		main.getFwGameManager().joinGame(player, mode, map);
	}

	private void spectateCommand(String[] args, Player player) {
		if (args.length != 0) {
			player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing: &e/spectate"));
			return;
		}

		new ActiveGamesGUI(main).inv.open(player);

//		String mapName = args[0];
//		Maps map = null;
//
//		for (Maps maps : Maps.values()) {
//			if (maps.toString().equalsIgnoreCase(mapName)) {
//				map = maps;
//				break;
//			}
//		}
//
//		if (map == null) {
//			player.sendMessage(main.color("&c&l(!) &rThis map does not exist! Use &e/maps &rfor a list of maps"));
//			return;
//		}
//
//		main.getGameManager().SpectatorJoinMap(player, map);
	}

	private void playersCommand(Player player) {
		GameInstance game = main.getGameManager().GetInstanceOfPlayer(player);

		if (game == null) {
			player.sendMessage(main.color("&c&l(!) &rYou are not in a game!"));
			return;
		}

		String players = "";
		for (Player gamePlayer : game.players) {
			if (!players.isEmpty()) {
				players += ", ";
			}

			players += gamePlayer.getName() + "";
		}

		player.sendMessage(main.color("&l(!) &aPlayers in your game (" + game.players.size() + "): "));
		player.sendMessage(main.color("l--> " + players));
	}

	private void classCommand(String[] args, Player player) {
		GameInstance game = main.getGameManager().GetInstanceOfPlayer(player);

		PlayerData playerData = main.getDataManager().getPlayerData(player);

		if (args.length == 0) {
			player.sendMessage(main.color("&c&l(!) &rIncorrect usage! Try doing: &e/class <classname>"));
			return;
		}

		// A custom game's players pick their class during the countdown, not before it
		if (game != null && game.isCustomGame() && game.state == GameState.WAITING && !game.isCustomGameCountdownStarted()) {
			player.sendMessage(main.color("&c&l(!) &rYou can pick a class once the countdown starts."));
			return;
		}

		String className = args[0];

		// One For All: the class is chosen by the host / co-host, or voted on (a null class is a random one)
		if (game != null && game.isOneForAll() && game.state == GameState.WAITING) {
			if (className.equalsIgnoreCase("random")) {
				game.chooseOneForAllClass(player, null, false);
				return;
			}
			ClassType type = getClassType(className);
			if (type == null || !type.isPlayable() || !game.isClassSelectable(type)) {
				player.sendMessage(main.color("&c&l(!) &rThat class isn't enabled in this custom game"));
				return;
			}
			game.chooseOneForAllClass(player, type, false);
			return;
		}

		if (className.equalsIgnoreCase("random") && game != null && game.state == GameState.WAITING) {
			selectRandomClass(player, playerData);
			player.playSound(player.getLocation(), Sound.SUCCESSFUL_HIT, 0.5f, 1);
			return;
		}

		ClassType selectedClassType = getClassType(className);
		// Vaulted classes can only be picked in private games that enabled them
		if (selectedClassType != null && selectedClassType.isVaulted()
				&& (game == null || !game.isCustomGame() || !game.isClassSelectable(selectedClassType)))
			selectedClassType = null;
		if (selectedClassType == null) {
			player.sendMessage(
					main.color("&c&l(!) &rThis class does not exist! Use &e/classes &rfor a list of playable classes"));
			return;
		}

		handleClassSelection(player, game, playerData, selectedClassType, args.length > 1 && args[1].equals("2"));
	}

	/** second: /class <name> 2 picks the 2nd class of a Tag Team game (the menus use right click for it). */
	private void handleClassSelection(Player player, GameInstance game, PlayerData playerData, ClassType type,
			boolean second) {
		if (game != null && game.isOGMap() && !OGMaps.isOGClass(type)) {
			player.sendMessage(main.color("&c&l(!) &rYou can only play OG characters on this map, look at your Classes item for details"));
			return;
		}

		ClassDetails classDetails = playerData.playerClasses.get(type.getID());
		boolean ignoreRequirements = game != null && game.ignoresClassRequirements(type);

		if (!ignoreRequirements && (!isClassUnlocked(player, classDetails, type) || !isLevelUnlocked(player, playerData, type)
				|| !isFishermanClassUnlocked(player, type) || !isChristmasClassUnlocked(player, type)
				|| !isRankRequirementMet(player, type)) || (game != null && !isGameStateWaiting(game, player))
				|| (game != null && !isFrenzyGameType(game, player))) {
			return;
		}

		if (!type.isPlayable()) {
			player.sendMessage(main.color("&c&l(!) &r" + type.getTag() + " &ris a holiday class and isn't available right now"));
			return;
		}

		if (game != null && game.isCustomGame() && !game.isClassSelectable(type)) {
			player.sendMessage(main.color("&c&l(!) &rThat class is disabled in this custom game"));
			return;
		}

		if (second && game != null && game.isTagTeam()) {
			if (game.setSecondClass(player, type)) {
				player.sendMessage(main.color("&2&l(!) &rYou have selected the " + type.getTag() + "&f class as your 2nd class!"));
				player.playSound(player.getLocation(), Sound.SUCCESSFUL_HIT, 0.5f, 1);
			}
			return;
		}

		displayClassSelectionMessage(player, type);

		if (game != null) {
			main.getGameManager().playerSelectClass(player, type);
			player.playSound(player.getLocation(), Sound.SUCCESSFUL_HIT, 0.5f, 1);
		}
	}

	private void displayClassSelectionMessage(Player player, ClassType type) {
        player.sendMessage(main.color("&2&l(!) &rYou have selected the " + type.getTag() + "&f class!"));
    }

	private void selectRandomClass(Player player, PlayerData playerData) {
		Random random = new Random();
		ClassType classType = ClassType.getAvailableClasses()[random.nextInt(ClassType.getAvailableClasses().length)];

		if (playerData.playerClasses.get(classType.getID()) != null
				&& playerData.playerClasses.get(classType.getID()).purchased || classType.getTokenCost() == 0) {
			if (!main.getChristmasManager().hasUnlockedChristmasClass(player, classType)) return;
			Rank donor = classType.getMinRank();

			if (donor == null || player.hasPermission("scb." + donor.toString().toLowerCase())) {
				player.sendMessage(main.color("&2&l(!) " + "&rYou have selected to go a &aRandom &rclass"));
				GameInstance game = main.getGameManager().GetInstanceOfPlayer(player);
				if (game != null) game.setRandomClass(player, classType); // shown as Random, the class itself is hidden
			}
		}
	}

	private boolean isRankRequirementMet(Player player, ClassType type) {
		Rank donor = type.getMinRank();
		if (donor != null && !player.hasPermission("scb." + donor.toString().toLowerCase())) {
			player.sendMessage(main.color("&c&l(!) &rYou need a rank to use this class"));
			return false;
		}
		return true;
	}

	private boolean isLevelUnlocked(Player player, PlayerData playerData, ClassType type) {
		// Level Classes
		if (type.getLevel() > 0 && playerData.level < type.getLevel()) {
			player.sendMessage(main.color("&c&l(!) &rYou have not unlocked this class yet!"));
			return false;
		}
		return true;
	}
	
	private boolean isFishermanClassUnlocked(Player player, ClassType type) {
		if (type == ClassType.Fisherman && !main.fishing.hasUnlockedFisherman(player) && !player.isOp()) {
			player.sendMessage(main.color("&c&l(!) &rYou have not unlocked this class yet!"));
			return false;
		}
		return true;
	}

	private boolean isChristmasClassUnlocked(Player player, ClassType type) {
		if (!main.getChristmasManager().hasUnlockedChristmasClass(player, type) && !player.isOp()) {
			player.sendMessage(main.color("&c&l(!) &rYou have not unlocked this class yet!"));
			return false;
		}
		return true;
	}

	private boolean isClassUnlocked(Player player, ClassDetails classDetails, ClassType type) {
		boolean isPurchased = classDetails != null && classDetails.purchased;

		if (!isPurchased && type.getTokenCost() != 0) {
			player.sendMessage(main.color("&c&l(!) &rYou do not have this class unlocked"));
			return false;
		}
		return true;
	}

	private boolean isFrenzyGameType(GameInstance game, Player player) {
		if (game.gameType == GameType.FRENZY) {
			player.sendMessage(main.color("&c&l(!) &rYou cannot select a class in a Frenzy game!"));
			return false;
		}
		return true;
	}

	private ClassType getClassType(String className) {
		for (ClassType type : ClassType.getPlayableClasses()) {
			if (className.equalsIgnoreCase(type.toString())) {
				return type;
			}
		}
		return null;
	}

    /** The party leader takes the whole party out of the game; anyone else just leaves by themselves. */
    public boolean leaveGame(Player player) {
        if (main.getFwGameManager().getInstanceOfPlayer(player) != null
                || main.getFwGameManager().getInstanceOfSpectator(player) != null) {
            // The party leader takes the party with them, and a member who leaves leaves the party
            if (main.getFwGameManager().leaveGameWithParty(player)) {
                player.sendMessage(main.color("&2&l(!) &rYou left Flag Wars."));
            } else {
                player.sendMessage(main.color("&c&l(!) &rYou are not in a game!"));
            }
            return true;
        }

        if (main.getPartyManager() != null) {
            Party party = main.getPartyManager().getParty(player);

            if (party != null && party.isLeader(player.getUniqueId())) {
                leavePartyGame(player, party);
                return true;
            }
        }

        boolean wasInGame = getGameOf(player) != null;
        leaveSinglePlayerGame(player, true);

        // A party member who leaves a game, in any way (command, item or menu), leaves the party too
        if (wasInGame && getGameOf(player) == null && main.getPartyManager() != null
                && main.getPartyManager().isInParty(player)) {
            main.getPartyManager().leave(player);
        }
        return true;
    }

    private void leavePartyGame(Player leader, Party party) {
        boolean anyoneLeft = false;

        for (Player member : party.getOnlineMembers()) {
            if (main.getGameManager().GetInstanceOfPlayer(member) != null
                    || main.getGameManager().GetInstanceOfSpectator(member) != null) {
                anyoneLeft = true;
                break;
            }
        }

        if (!anyoneLeft) {
            leader.sendMessage(main.color("&c&l(!) &rYour party is not in a game!"));
            return;
        }

        // Only the members in the leader's game go with them (not ones in the lobby or elsewhere), and only
        // they get told. The leader goes last, so the game isn't closed on members who are leaving anyway
        GameInstance leaderGame = getGameOf(leader);

        // The host of a custom game that's already playing leaves on their own, so it keeps running for the party
        if (leaderGame != null && leaderGame.isCustomGame() && leaderGame.isCustomGameHost(leader)
                && leaderGame.state != GameState.WAITING) {
            leaveSinglePlayerGame(leader, false);
            return;
        }

        List<Player> leaving = new ArrayList<>();
        for (Player member : party.getOnlineMembers()) {
            if (member != leader && leaderGame != null && getGameOf(member) == leaderGame) leaving.add(member);
        }

        for (Player member : leaving) leaveSinglePlayerGame(member, false);
        leaveSinglePlayerGame(leader, false);

        for (Player member : leaving) {
            member.sendMessage(main.color("&e&l(!) &rYour party leader left the game, so the whole party was removed."));
        }
    }

    /** The game the player is playing or spectating, if any. */
    private GameInstance getGameOf(Player player) {
        GameInstance game = main.getGameManager().GetInstanceOfPlayer(player);
        return game != null ? game : main.getGameManager().GetInstanceOfSpectator(player);
    }

    /** Takes the player out of whatever game they're playing or spectating and back to the lobby. */
    public void removeFromGame(Player player) {
        leaveSinglePlayerGame(player, false);
    }

    private void leaveSinglePlayerGame(Player player, boolean sendNotInGameMessage) {
        GameInstance game = main.getGameManager().GetInstanceOfSpectator(player);

        player.spigot().setCollidesWithEntities(true);
        player.setAllowFlight(false);
        player.setAllowFlight(true);

        for (Player p : Bukkit.getOnlinePlayers()) {
            player.showPlayer(p);
            p.showPlayer(player);
        }

        if (game != null && game.state == GameState.ENDED) {
            return;
        } else if (main.getGameManager().RemovePlayerFromAll(player)) {
            for (PotionEffect type : player.getActivePotionEffects()) {
                player.removePotionEffect(type.getType());
            }

            removeArmor(player);
            main.ResetPlayer(player);

            player.sendMessage("" + ChatColor.RESET + ChatColor.DARK_GREEN + ChatColor.BOLD + "(!) " + ChatColor.RESET
                    + "You have left your game");

            if (game != null && game.getGameSettings() != null) {
                GameSettings gs = game.getGameSettings();

                if (gs.startVotes.contains(player)) {
                    gs.totalStartVotes--;
                    gs.startVotes.remove(player);
                }
            }
        } else if (game != null && game.spectators.contains(player)) {
            String mapName = "";

            if (game.duosMap != null) {
                mapName = game.duosMap.toString();
            } else {
                mapName = game.getMap().toString();
            }

            player.sendMessage("" + ChatColor.RESET + ChatColor.DARK_GREEN + ChatColor.BOLD + "(!) " + ChatColor.RESET
                    + "You have left " + mapName);

            main.ResetPlayer(player);
            main.getScoreboardManager().lobbyBoard(player);
            main.sendScoreboardUpdate(player);
            game.spectators.remove(player);
            player.setDisplayName("" + player.getName());
        } else if (sendNotInGameMessage) {
            player.sendMessage(main.color("&c&l(!) &rYou are not in a game!"));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String commandLabel, String[] args) {
        if (cmd.getName().equalsIgnoreCase("join")
                || cmd.getName().equalsIgnoreCase("spectate")) {
            if (args.length == 1) {
                List<String> mapNames = Arrays.stream(Maps.values())
                        .map(Maps::name)
                        .collect(Collectors.toList());

                if (cmd.getName().equalsIgnoreCase("join")) {
                    mapNames = new ArrayList<>(mapNames);
                    mapNames.add("flagwars");
                }

                return StringUtil.copyPartialMatches(args[0], mapNames, new ArrayList<>());
            }

            if (cmd.getName().equalsIgnoreCase("join") && (args.length == 2 || args.length == 3)
                    && (args[0].equalsIgnoreCase("flagwars") || args[0].equalsIgnoreCase("fw"))) {
                List<String> options = new ArrayList<>();
                for (anthony.flagwars.FWGameMode mode : anthony.flagwars.FWGameMode.availableModes()) {
                    options.add(mode == anthony.flagwars.FWGameMode.SOLO ? "solo" : "duo");
                }
                for (anthony.flagwars.map.FWMapConfig map : main.getFwGameManager().getPlayableMaps()) {
                    options.add(map.getWorldName());
                }
                return StringUtil.copyPartialMatches(args[args.length - 1], options, new ArrayList<>());
            }
        } else if (cmd.getName().equalsIgnoreCase("class")
                || cmd.getName().equalsIgnoreCase("purchases")
                || cmd.getName().equalsIgnoreCase("forceclass")) {
            List<String> classNames = Arrays.stream(ClassType.getAvailableClasses())
                    .map(Enum::name)
                    .collect(Collectors.toList());

            boolean isClassCmd = cmd.getName().equalsIgnoreCase("class") && args.length == 1;
            boolean isForceClassCmd = cmd.getName().equalsIgnoreCase("forceclass") && args.length == 1;
            boolean isPurchasesCmd = cmd.getName().equalsIgnoreCase("purchases")
                    && args.length == 2
                    && args[0].equalsIgnoreCase("get");

            if (isClassCmd || isPurchasesCmd || isForceClassCmd) {
                String partial = isPurchasesCmd ? args[1] : args[0];
                return StringUtil.copyPartialMatches(partial, classNames, new ArrayList<>());
            }
        } else if (cmd.getName().equalsIgnoreCase("friends")) {
            if (args.length == 1) {
                List<String> options = Arrays.asList("add", "accept", "reject", "remove", "requests", "list", "help");
                return StringUtil.copyPartialMatches(args[0], options, new ArrayList<>());
            }
        } else if (cmd.getName().equalsIgnoreCase("items")) {
            if (args.length == 1) {
                List<String> items = Arrays.stream(GameLootDrops.values())
                        .map(GameLootDrops::name)
                        .collect(Collectors.toList());
                return StringUtil.copyPartialMatches(args[0], items, new ArrayList<>());
            }
        } else if (cmd.getName().equalsIgnoreCase("party")) {
            if (args.length == 1) {
                List<String> options = Arrays.asList("invite", "accept", "reject", "leave", "list", "kick", "promote", "disband");
                return StringUtil.copyPartialMatches(args[0], options, new ArrayList<>());
            }
        } else if (cmd.getName().equalsIgnoreCase("sound")) {
            if (args.length == 1) {
                List<String> soundNames = Arrays.stream(Sound.values())
                        .map(Sound::name)
                        .collect(Collectors.toList());
                return StringUtil.copyPartialMatches(args[0], soundNames, new ArrayList<>());
            }
        } else if (cmd.getName().equalsIgnoreCase("soundnms")) {
            if (args.length == 1) {
                return StringUtil.copyPartialMatches(args[0], getAllNMSSounds(), new ArrayList<>());
            }
        }
        return null;
    }

	private boolean isGameStateWaiting(GameInstance game, Player player) {
		if (game.state != GameState.WAITING) {
			player.sendMessage(main.color("&c&l(!) &rYou cannot select a class while in a game!"));
			return false;
		}
		return true;
	}

	private boolean isPlayerInGame(Player player, GameInstance game) {
		if (game == null) {
			player.sendMessage(main.color("&c&l(!) &rYou have to be in a game to select a class!"));
			return false;
		}
		return true;
	}

	private void removeArmor(Player player) {
		ItemStack air = new ItemStack(Material.AIR, 1);
		player.getInventory().setHelmet(air);
		player.getInventory().setChestplate(air);
		player.getInventory().setLeggings(air);
		player.getInventory().setBoots(air);
	}

	private void resetDoubleJump(Player player) {
		player.setAllowFlight(false);
		player.setAllowFlight(true);
	}

	// Testing command for the Enchant Table rework: /et <levels>
	private void enchantTableCommand(Player player, String[] args) {
		if (!player.hasPermission("scb.admin")) {
			player.sendMessage(main.color("&c&l(!) &rYou do not have permission for that!"));
			return;
		}

		if (args.length < 1) {
			player.sendMessage(main.color("&c&l(!) &rUsage: &e/et <levels>"));
			return;
		}

		int levels = tryParseInt(args[0], 1);

		GameInstance game = main.getGameManager().GetInstanceOfPlayer(player);
		if (game == null) {
			player.sendMessage(main.color("&c&l(!) &rYou are not in a game!"));
			return;
		}

		BaseClass baseClass = game.classes.get(player);
		if (!(baseClass instanceof EnchantTableClass)) return;
		EnchantTableClass enchantTableClass = (EnchantTableClass) baseClass;
		enchantTableClass.addExp(levels * EnchantTableClass.PER_LEVEL_EXP);
	}

	// Testing command for the Enchant Table rework: /etv <version(2-6)>
	private void enchantTableVersionCommand(Player player, String[] args) {
		if (!player.hasPermission("scb.admin")) {
			player.sendMessage(main.color("&c&l(!) &rYou do not have permission for that!"));
			return;
		}

		if (args.length < 1) {
			player.sendMessage(main.color("&c&l(!) &rUsage: &e/etv <version(2-6)>"));
			return;
		}

		int version = tryParseInt(args[0], 1);

		GameInstance game = main.getGameManager().GetInstanceOfPlayer(player);
		if (game == null) {
			player.sendMessage(main.color("&c&l(!) &rYou are not in a game!"));
			return;
		}

		BaseClass baseClass = game.classes.get(player);
		if (!(baseClass instanceof EnchantTableClass)) return;
		EnchantTableClass enchantTableClass = (EnchantTableClass) baseClass;

		ItemStack weapon;
		enchantTableClass.customWeaponDamage = null; // Only versions 5 and 6 set the sword's damage with NBT

		switch (version) {
			case 2:
				weapon = new ItemStack(Material.STICK);
				weapon.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 3);
				enchantTableClass.weakness = false;
				enchantTableClass.weakness2 = false;
				player.sendMessage(main.color("&eYou have now a Stick with Sharpness 3"));
				player.sendMessage(main.color("&eWeapon damage: 4.75 &7(1 fist + 3.75 Sharpness)"));
				break;
			case 3:
				weapon = new ItemStack(Material.WOOD_SWORD);
				enchantTableClass.weakness = true;
				enchantTableClass.weakness2 = false;
				player.sendMessage(main.color("&eYou have now permanent Weakness 1 (0.5 damage reduction)"));
				player.sendMessage(main.color("&eWeapon damage: 4.5"));
				break;
			case 4:
				weapon = new ItemStack(Material.WOOD_SWORD);
				enchantTableClass.weakness = false;
				enchantTableClass.weakness2 = true;
				player.sendMessage(main.color("&eYou have now permanent Weakness 2 (1 damage reduction)"));
				player.sendMessage(main.color("&eWeapon damage: 4"));
				break;
			case 5:
			case 6:
				weapon = new ItemStack(Material.WOOD_SWORD);
				enchantTableClass.weakness = false;
				enchantTableClass.weakness2 = false;
				enchantTableClass.customWeaponDamage = version == 5 ? 3.0 : 3.5;
				String bonus = ItemHelper.formatDouble(enchantTableClass.customWeaponDamage);
				String hitDamage = ItemHelper.formatDouble(enchantTableClass.customWeaponDamage + 1); // + the fist's 1
				player.sendMessage(main.color("&eYou have now a Wooden Sword with +" + bonus + " Attack Damage (NBT)"));
				player.sendMessage(main.color("&eWeapon damage: " + hitDamage + " &7(Boomerang too)"));
				break;
			default:
				weapon = new ItemStack(Material.WOOD_SWORD);
				enchantTableClass.weakness = false;
				enchantTableClass.weakness2 = false;
				player.sendMessage(main.color("&eDefault version: Wooden Sword"));
				player.sendMessage(main.color("&eWeapon damage: 5 &7(1 fist + 4 sword)"));
				break;
		}

		updateEnchantTableVersion(weapon, enchantTableClass, player);
	}

	private void updateEnchantTableVersion(ItemStack newWeapon, EnchantTableClass enchantTableClass, Player player) {
		ItemMeta ogWeapon = enchantTableClass.getAttackWeapon().getItemMeta();
		ItemStack weapon = ItemHelper.setDetails(
				newWeapon,
				ogWeapon.getDisplayName(),
				ogWeapon.getLore()
		);
		ItemHelper.setUnbreakable(weapon);

		player.removePotionEffect(PotionEffectType.WEAKNESS);
		enchantTableClass.setWeapon(weapon);
		enchantTableClass.setItems(player.getInventory());
	}

	private int tryParseInt(String value, int defaultValue) {
		try {
			return Integer.parseInt(value);
		} catch (NumberFormatException e) {
			return defaultValue;
		}
	}
}
