package anthony.SuperCraftBrawl.rewards;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.playerdata.PlayerData;
import org.bukkit.entity.Player;

import java.util.UUID;

public class DailyRewards {

    private Core core;
    private static final long DAILY_REWARD_COOLDOWN = 24 * 60 * 60 * 1000L;

    public DailyRewards(Core core) {
        this.core = core;
    }

    /** The second line of the Daily Reward NPC for this player: Click to Claim! or how long until the next reward. */
    public String getSubtitle(Player player) {
        PlayerData data = this.core.getDataManager().getPlayerData(player);
        if (data == null) return "&aClick to Claim!";

        long elapsed = System.currentTimeMillis() - data.lastDailyReward;

        if (data.lastDailyReward > 0 && elapsed < DAILY_REWARD_COOLDOWN) {
            return "&rNext Reward: &a" + this.core.formatCooldown(DAILY_REWARD_COOLDOWN - elapsed);
        }

        return "&aClick to Claim!";
    }

    /**
     * Called when a player clicks the Daily Reward NPC.
     * Checks the 24-hour cooldown and either gives the reward or tells
     * the player how long they have to wait.
     */
    public void claimDailyReward(Player player) {
        PlayerData data = this.core.getDataManager().getPlayerData(player);
        if (data == null) return;

        UUID uuid = player.getUniqueId();

        // Stops double-clicks / duplicate interact events from giving multiple rewards at once
        if (!this.core.dailyRewardClaimsInProgress.add(uuid)) {
            return;
        }

        try {
            long now = System.currentTimeMillis();
            long elapsed = now - data.lastDailyReward;

            if (data.lastDailyReward > 0 && elapsed < DAILY_REWARD_COOLDOWN) {
                long remaining = DAILY_REWARD_COOLDOWN - elapsed;
                player.sendMessage(this.core.color("&c&l(!) &rYou already claimed your daily reward!"));
                player.sendMessage(this.core.color("&rNext reward available in: &a" + this.core.formatCooldown(remaining)));
                // The villager says no: a haggle sound from the NPC
                if (this.core.getNPCManager() != null) this.core.getNPCManager().playDailyRewardSound(player, false);
                return;
            }

            // Lock the cooldown immediately so spam-clicking cannot claim again
            data.lastDailyReward = now;

            // Update the Daily Reward NPC's text immediately for this player, and play the animation. Only here,
            // when the reward is actually claimed
            if (this.core.getNPCManager() != null) {
                this.core.getNPCManager().refreshDailyReward(player);
                this.core.getNPCManager().playDailyRewardEffect();
            }

            // Give the reward here
            player.sendMessage(this.core.color("&8&m------------------------------"));
            player.sendMessage(this.core.color("&6&l★ DAILY REWARD CLAIMED! ★"));
            player.sendMessage(this.core.color(""));
            player.sendMessage(this.core.color("&a+20 Tokens"));
            player.sendMessage(this.core.color("&a+100 EXP"));
            player.sendMessage(this.core.color("&a+1 Mystery Chest"));
            player.sendMessage(this.core.color(""));
            player.sendMessage(this.core.color("&rCome back tomorrow for more!"));
            player.sendMessage(this.core.color("&8&m------------------------------"));
            player.playSound(player.getLocation(), org.bukkit.Sound.LEVEL_UP, 1f, 1f);
            // And the villager says yes: from the NPC
            if (this.core.getNPCManager() != null) this.core.getNPCManager().playDailyRewardSound(player, true);
            this.core.battlePassQuest(player, anthony.SuperCraftBrawl.battlepass.BattlePassQuest.DAILY_REWARD, 1);

            data.tokens += 20;
            data.exp += 100;
            data.mysteryChests++;

            this.core.getLevelManager().checkLevelUp(player); //Check if player should level up if has >= 2500 exp
            this.core.getScoreboardManager().lobbyBoard(player); //Resend lobby board to update
            this.core.getMysteryChestManager().removeAndAddMysteryStand(player); //Update mystery chest hologram
            this.core.getDataManager().saveData(data); //Save player data

        } finally {
            this.core.dailyRewardClaimsInProgress.remove(uuid);
        }
    }
}
