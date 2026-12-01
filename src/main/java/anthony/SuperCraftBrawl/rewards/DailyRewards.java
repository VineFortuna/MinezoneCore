package anthony.SuperCraftBrawl.rewards;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.mysterychest.ChestRarity;
import anthony.SuperCraftBrawl.mysterychest.ChestStorage;
import anthony.SuperCraftBrawl.playerdata.PlayerData;
import org.bukkit.entity.Player;

import java.util.UUID;

public class DailyRewards {

    /** What the daily reward gives (besides one COMMON MysteryChest). Shown in the Rewards menu too. */
    public static final int DAILY_TOKENS = 20;
    public static final int DAILY_EXP = 100;

    private Core core;
    private static final long DAILY_REWARD_COOLDOWN = 24 * 60 * 60 * 1000L;

    public DailyRewards(Core core) {
        this.core = core;
    }

    /** True if the 24 hours since their last daily reward are up (or they never claimed one). */
    public boolean isDailyClaimable(PlayerData data) {
        return dailyCooldownLeft(data) <= 0;
    }

    /** Milliseconds until their next daily reward, 0 if it can be claimed now. */
    public long dailyCooldownLeft(PlayerData data) {
        if (data.lastDailyReward <= 0) return 0;
        return Math.max(0L, DAILY_REWARD_COOLDOWN - (System.currentTimeMillis() - data.lastDailyReward));
    }

    /** How many rewards the player can claim right now (the daily reward, and the supporter reward if they have one). */
    public int claimableCount(Player player) {
        PlayerData data = this.core.getDataManager().getPlayerData(player);
        if (data == null) return 0;

        int count = isDailyClaimable(data) ? 1 : 0;

        SupporterRewards supporter = this.core.getSupporterRewards();
        if (supporter != null && supporter.status(player) == SupporterRewards.Status.READY) {
            count++;
        }
        return count;
    }

    /**
     * The second line of the REWARDS NPC for this player. The daily reward always comes first: while it can be
     * claimed the line is "Daily Reward Available!", flipping between white and red ({@code flip} says which one it is
     * now, the NPC flips it every 0.4 seconds). Once it is claimed and they have a supporter reward waiting, it is
     * "Supporter Reward Available" the same way. When there is nothing to claim it is "Come back in:" and the time
     * until whichever of the two rewards is back first.
     */
    public String getSubtitle(Player player, boolean flip) {
        PlayerData data = this.core.getDataManager().getPlayerData(player);
        if (data == null) return null; // not loaded yet, nothing to say

        String color = flip ? "&c" : "&f";
        if (isDailyClaimable(data)) return color + "Daily Reward Available!";

        long next = dailyCooldownLeft(data);
        SupporterRewards supporter = this.core.getSupporterRewards();
        if (supporter != null) {
            SupporterRewards.Status status = supporter.status(player);
            if (status == SupporterRewards.Status.READY) return color + "Supporter Reward Available";
            if (status == SupporterRewards.Status.CLAIMED) next = Math.min(next, supporter.millisUntilReset());
        }

        return "&fCome back in: " + this.core.formatCooldown(next);
    }

    /**
     * Called when a player clicks the Daily Reward in the Rewards menu (the one the REWARDS NPC opens).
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

            if (!isDailyClaimable(data)) {
                long remaining = dailyCooldownLeft(data);
                player.sendMessage(this.core.color("&c&l(!) &rYou already claimed your daily reward!"));
                player.sendMessage(this.core.color("&rNext reward available in: &a" + this.core.formatCooldown(remaining)));
                // The villager says no: a haggle sound from the NPC
                if (this.core.getNPCManager() != null) this.core.getNPCManager().playDailyRewardSound(player, false);
                return;
            }

            // The chest is a COMMON MysteryChest. If chests can't be saved right now, they get its price in tokens instead.
            ChestStorage chests = this.core.getChestStorage();
            boolean gotChest = chests != null && chests.isEnabled() && chests.giveChest(player, ChestRarity.COMMON);
            int tokens = DAILY_TOKENS + (gotChest ? 0 : ChestRarity.COMMON.cost);

            // Lock the cooldown immediately so spam-clicking cannot claim again
            data.lastDailyReward = now;

            // Update the REWARDS NPC's text immediately for this player and play the animation at it. Only when the
            // reward is actually claimed
            refreshRewards(player, true);

            // Give the reward here
            player.sendMessage(this.core.color("&8&m------------------------------"));
            player.sendMessage(this.core.color("&6&l★ DAILY REWARD CLAIMED! ★"));
            player.sendMessage(this.core.color(""));
            player.sendMessage(this.core.color("&a+" + tokens + " Tokens"));
            player.sendMessage(this.core.color("&a+" + DAILY_EXP + " EXP"));
            if (gotChest) {
                player.sendMessage(this.core.color("&a+1 " + ChestRarity.COMMON.boldLabel() + " &aMysteryChest"));
            }
            player.sendMessage(this.core.color(""));
            player.sendMessage(this.core.color("&rCome back tomorrow for more!"));
            player.sendMessage(this.core.color("&8&m------------------------------"));
            player.playSound(player.getLocation(), org.bukkit.Sound.LEVEL_UP, 1f, 1f);
            // And the villager says yes: from the NPC
            if (this.core.getNPCManager() != null) this.core.getNPCManager().playDailyRewardSound(player, true);
            this.core.battlePassQuest(player, anthony.SuperCraftBrawl.battlepass.BattlePassQuest.DAILY_REWARD, 1);

            data.tokens += tokens;
            data.exp += DAILY_EXP;

            this.core.getLevelManager().checkLevelUp(player); //Check if player should level up if has >= 2500 exp
            this.core.getScoreboardManager().lobbyBoard(player); //Resend lobby board to update
            this.core.getMysteryChestManager().removeAndAddMysteryStand(player); //Update mystery chest hologram
            this.core.getDataManager().saveData(data); //Save player data

        } finally {
            this.core.dailyRewardClaimsInProgress.remove(uuid);
        }
    }

    /**
     * Redraws the "N to claim!" text of the REWARDS NPC for this player, and optionally plays the claim animation
     * at it. Does nothing if the NPC isn't there.
     */
    public void refreshRewards(Player player, boolean animate) {
        if (this.core.getNPCManager() == null) return;

        this.core.getNPCManager().refreshDailyReward(player);
        if (animate) this.core.getNPCManager().playDailyRewardEffect();
    }
}
