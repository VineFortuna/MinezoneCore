package anthony.SuperCraftBrawl.gui;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.mysterychest.ChestRarity;
import anthony.SuperCraftBrawl.playerdata.PlayerData;
import anthony.SuperCraftBrawl.ranks.Rank;
import anthony.SuperCraftBrawl.rewards.DailyRewards;
import anthony.SuperCraftBrawl.rewards.SupporterRewards;
import anthony.util.ItemHelper;
import anthony.util.SoundManager;
import fr.minuskube.inv.ClickableItem;
import fr.minuskube.inv.SmartInventory;
import fr.minuskube.inv.content.InventoryContents;
import fr.minuskube.inv.content.InventoryProvider;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Opens from the REWARDS floating block in the lobby: the daily reward, and the monthly reward
 * ranked supporters can claim.
 */
public class RewardsGUI implements InventoryProvider {

    public Core main;
    public SmartInventory inv;

    public RewardsGUI(Core main) {
        inv = SmartInventory.builder()
                .id("myInventory")
                .provider(this)
                .size(3, 9)
                .title(main.color("&e&lREWARDS"))
                .build();
        this.main = main;
    }

    @Override
    public void init(Player player, InventoryContents contents) {
        PlayerData data = main.getDataManager().getPlayerData(player);
        if (data == null) return;

        contents.fillBorders(ClickableItem.empty(ItemHelper.getGlassFiller()));
        contents.set(1, 3, dailyItem(player, data));
        contents.set(1, 5, supporterItem(player));
    }

    private ClickableItem dailyItem(final Player player, PlayerData data) {
        DailyRewards rewards = main.getDailyRewards();
        boolean ready = rewards.isDailyClaimable(data);

        List<String> lore = new ArrayList<>();
        lore.add("");
        lore.add("&7Claim a reward every day!");
        lore.add("");
        lore.add("&a" + DailyRewards.DAILY_TOKENS + " Tokens");
        lore.add("&a" + DailyRewards.DAILY_EXP + " EXP");
        lore.add("&a1 " + ChestRarity.COMMON.boldLabel() + " &aMysteryChest");
        lore.add("");
        if (ready) {
            lore.add("&eClick to claim!");
        } else {
            lore.add("&cAlready claimed");
            lore.add("&7Next reward in: &a" + main.formatCooldown(rewards.dailyCooldownLeft(data)));
        }

        ItemStack icon = ItemHelper.setDetails(new ItemStack(Material.CHEST), "&e&lDAILY REWARD",
                lore.toArray(new String[0]));
        if (ready)
            ItemHelper.setGlowing(icon, true);

        return ClickableItem.of(icon, e -> {
            SoundManager.playClickSound(player);
            main.getDailyRewards().claimDailyReward(player);
            inv.open(player); // redraw with the new state
        });
    }

    private ClickableItem supporterItem(final Player player) {
        SupporterRewards supporter = main.getSupporterRewards();

        if (supporter == null) {
            return ClickableItem.empty(ItemHelper.setDetails(new ItemStack(Material.NETHER_STAR),
                    "&6&lSUPPORTER REWARD", "", "&cUnavailable right now"));
        }

        SupporterRewards.Status status = supporter.status(player);
        SupporterRewards.Tier tier = supporter.tierOf(player);

        List<String> lore = new ArrayList<>();
        lore.add("");
        lore.add("&7Ranked supporters can claim");
        lore.add("&7a reward once a month!");
        lore.add("");

        if (tier != null) {
            // Titled with their own rank, not the reward's: staff and media get the LEGENDARY reward under their own tag
            PlayerData data = main.getDataManager().getPlayerData(player);
            lore.add((data == null ? tier.rank : data.getRank()).getTag() + " &7Rewards:");
            lore.add("&a" + tier.tokens + " Tokens");
            lore.add("&a" + tier.exp + " EXP");
            lore.add("&a" + tier.rareChests + " " + ChestRarity.RARE.boldLabel() + " &aMysteryChest"
                    + (tier.rareChests == 1 ? "" : "s"));
            lore.add("&a" + tier.legendaryChests + " " + ChestRarity.LEGENDARY.boldLabel() + " &aMysteryChest"
                    + (tier.legendaryChests == 1 ? "" : "s"));
            lore.add("");
        } else {
            lore.add("&7For " + Rank.VIP.getTag() + "&7, " + Rank.PRO.getTag() + " &7and " + Rank.LEGENDARY.getTag());
            lore.add("");
        }

        switch (status) {
            case READY:
                lore.add("&eClick to claim!");
                break;
            case CLAIMED:
                lore.add("&cAlready claimed this month");
                lore.add("&7Next reward in: &a" + main.formatCooldown(supporter.millisUntilReset()));
                break;
            case NO_RANK:
                lore.add("&cYou need a rank to claim this");
                lore.add("&7Get one at &e/store");
                break;
            default:
                lore.add("&cUnavailable right now");
                break;
        }

        ItemStack icon = ItemHelper.setDetails(new ItemStack(Material.NETHER_STAR), "&6&lSUPPORTER REWARD",
                lore.toArray(new String[0]));
        if (status == SupporterRewards.Status.READY)
            ItemHelper.setGlowing(icon, true);

        return ClickableItem.of(icon, e -> {
            SoundManager.playClickSound(player);
            main.getSupporterRewards().claim(player);
            inv.open(player); // redraw with the new state
        });
    }

    @Override
    public void update(Player player, InventoryContents contents) {
        // no-op
    }
}
