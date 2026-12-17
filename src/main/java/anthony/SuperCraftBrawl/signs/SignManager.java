package anthony.SuperCraftBrawl.signs;

import anthony.SuperCraftBrawl.Game.GameState;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.gui.ClassesGUI;
import anthony.SuperCraftBrawl.gui.DonorClassesGUI;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.map.MapInstance;
import anthony.SuperCraftBrawl.Game.map.Maps;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public class SignManager implements Listener {

	// The class signs. A sign is made by typing a class name, PRO CLASSES or CAC on its first line, and works when clicked.
	/** A class sign's name line starts with this, then the class name. */
	private static final String CLASS_PREFIX = signText("&9&n");
	/** Opens the Donor Classes menu. */
	private static final String[] PRO_SIGN = { "", signText("&9&l&nPRO"), signText("&9&l&nCLASSES"), "" };
	/** Opens the Class Selector. */
	private static final String[] CAC_SIGN = { "", signText("&f&l&nCHOOSE A"), signText("&f&l&nCHARACTER"), "" };

	private static String signText(String text) {
		return ChatColor.translateAlternateColorCodes('&', text);
	}

	private Core core;

	public SignManager(Core core) {
		this.core = core;
        this.core.getServer().getPluginManager().registerEvents(this, core);
	}

	/*
	 * This function updates the lobby sign when a player joins the game.
	 */
	public void updateSign(MapInstance mi, GameInstance instance) {
		Location loc = new Location(core.getLobbyWorld(), mi.signLoc.getX(), mi.signLoc.getY(), mi.signLoc.getZ());
		Block b = core.getLobbyWorld().getBlockAt(loc);

		if (b.getType() == Material.SIGN || b.getType() == Material.WALL_SIGN || b.getType() == Material.SIGN_POST) {
			if (instance != null) {
				Sign s = (Sign) b.getState();
				instance.setSign(s);
				s.setLine(2, core.color("&0Players: " + instance.players.size() + "/"
						+ instance.getMaxPlayerCount()));
				s.setLine(3, core.color("&0" + instance.timeToStartSeconds + "s"));
				s.update();
			}
		}
	}

	/*
	 * This updates the sign in the lobby to show map is in progress and to
	 * "Spectate" if clicked
	 */
	public void updateSignInProgress(Sign s) {
		if (s != null) {
			s.setLine(0, core.color("&2In Progress"));
			s.setLine(3, "" + ChatColor.BLACK + ChatColor.UNDERLINE + "Spectate");
			s.update();
		}
	}

	public void updateSignCountdown(Sign s, int timeToStartSeconds) {
		if (s != null) {
			s.setLine(3, core.color("&0" + timeToStartSeconds + "s"));
			s.update();
		}
	}

	public void resetSign(Sign s, Maps map) {
		if (s != null) {
			s.setLine(0, core.color("&2Lobby"));
			s.setLine(1, core.color("&0" + map.toString()));
			if (map != null)
				s.setLine(2, core.color("&0Players: 0/" + map.GetInstance().gameType.getMaxPlayers()));
			else
				s.setLine(2, core.color("&0Players: 0/6"));

			s.setLine(3, core.color("&030s"));
			s.update();
		}
	}

    //EVENT HANDLERS:

    /*
    * This event listener handles when players interact with a game
    * sign in the lobby. Player will either be able to join a game,
    * or spectate if the game is playing already
     */
    @EventHandler
    public void onGameSignInteract(PlayerInteractEvent e) {
        Player player = e.getPlayer();

        if (e.getClickedBlock() == null)
            return;
        if (e.getClickedBlock().getType() == Material.WALL_SIGN || e.getClickedBlock().getType() == Material.SIGN_POST
                || e.getClickedBlock().getType() == Material.SIGN) {
            Sign s = (Sign) e.getClickedBlock().getState();
            for (Maps map : Maps.values()) {
                if (s.getLine(1).equalsIgnoreCase(map.toString())) {
                    // Joins the map's open game, or starts a new one on a copy of the map if it's busy
                    core.getGameManager().JoinMap(player, map);
                    GameInstance i = core.getGameManager().GetInstanceOfPlayer(player);

                    if (i != null && i.getMap() == map) {
                        if (i.state == GameState.WAITING) {
                            s.setLine(2, core.color("&0Players: " + i.players.size() + "/"
                                    + i.getMaxPlayerCount()));
                            s.setLine(3, core.color("&0" + i.timeToStartSeconds + "s"));
                            s.update();
                        }
                        i.setSign(s);
                    }
                }
            }
        }
    }

	/*
	 * Typing a class name (Bat), PRO CLASSES or CAC on the first line of a new sign fills in the whole sign.
	 */
	@EventHandler
	public void onSignFormat(SignChangeEvent e) {
		String typed = e.getLine(0).trim();
		String[] lines;
		if (typed.equalsIgnoreCase("pro classes")) {
			lines = PRO_SIGN;
		} else if (typed.equalsIgnoreCase("cac")) {
			lines = CAC_SIGN;
		} else {
			ClassType type = ClassType.fromName(typed);
			if (type == null) return;
			lines = new String[] { "", CLASS_PREFIX + type.name(), "", "" };
		}
		for (int i = 0; i < lines.length; i++) e.setLine(i, lines[i]);
	}

	/*
	 * Clicking a class sign picks that class (like /class <name>, so every unlock and game rule applies), a PRO
	 * CLASSES sign opens the Donor Classes and a CAC sign the Class Selector.
	 */
	@EventHandler
	public void onClassSignInteract(PlayerInteractEvent e) {
		if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
		Material material = e.getClickedBlock().getType();
		if (material != Material.WALL_SIGN && material != Material.SIGN_POST) return;

		Sign sign = (Sign) e.getClickedBlock().getState();
		String name = sign.getLine(1);
		Player player = e.getPlayer();

		if (name.startsWith(CLASS_PREFIX)) {
			ClassType type = ClassType.fromName(name.substring(CLASS_PREFIX.length()));
			if (type != null) player.performCommand("class " + type.name());
			return;
		}

		boolean pro = name.equals(PRO_SIGN[1]) && sign.getLine(2).equals(PRO_SIGN[2]);
		boolean cac = name.equals(CAC_SIGN[1]) && sign.getLine(2).equals(CAC_SIGN[2]);
		if (!pro && !cac) return;

		// The menus are only for picking a class: not once the game has started or the class selector is gone
		GameInstance game = core.getGameManager().GetInstanceOfPlayer(player);
		if (game != null && (game.state != GameState.WAITING || game.isClassSelectorRemoved())) return;
		if (pro) new DonorClassesGUI(core).inv.open(player);
		else new ClassesGUI(core).inv.open(player);
	}

}
