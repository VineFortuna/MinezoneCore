package anthony.playermanager;

import anthony.SuperCraftBrawl.Core;
import org.bukkit.entity.Player;

public class PlayerManager {

    private Core core;
    private Player player;
    private Player recentMessage;
    private String nickname;

    public PlayerManager(Core core, Player player) {
        this.core = core;
        this.player = player;
        this.nickname = "";
        this.recentMessage = null;
    }

    //GETTERS:

    public Core getCore() {
        return this.core;
    }

    public Player getPlayer() {
        return this.player;
    }

    public String getNickname() {
        return this.nickname;
    }

    public Player getRecentMessage() {
        return this.recentMessage;
    }

    //SETTERS:

    public void setRecentMessage(Player recentMessage) {
        this.recentMessage = recentMessage;
    }

    public void sendPrivateMsg(Player player, Player target, String msg) {
        player.sendMessage(core.color("&aYou -> " + target.getName() + ":&f " + msg));
        target.sendMessage(core.color("&a" + player.getName() + " -> You:&f " + msg));

        this.recentMessage = target;
        this.core.getPlayerManager(target).setRecentMessage(player);
    }
}
