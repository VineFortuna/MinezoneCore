package anthony.SuperCraftBrawl.cosmetics;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.GameState;
import anthony.SuperCraftBrawl.playerdata.PlayerData;
import net.minecraft.server.v1_8_R3.IChatBaseComponent;
import net.minecraft.server.v1_8_R3.PacketPlayOutChat;
import org.bukkit.*;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;


/** Right-click behavior for the physical GADGET cosmetic items (Magic Broom, Paintball Gun,
 *  Melon) - not equip/unequip, which is handled by the Cosmetic equip system instead
 *  (see GadgetCosmetics in cosmetics.all). */
public class GadgetListener implements Listener {

    private final Core main;
    private final PaintSplatter splatter;
    private final ChestGadgets chestGadgets;

    public GadgetListener(Core main) {
        this.main = main;
        this.splatter = new PaintSplatter(main);
        this.chestGadgets = new ChestGadgets(main); // the gadgets won from MysteryChests
        this.main.getServer().getPluginManager().registerEvents(this, main);
    }

    /*
     * This function deals with the Magic Broom cosmetic
     */
    @EventHandler
    public void magicBroom(PlayerInteractEvent event) {
        if (!isRightClick(event)) return;

        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (item == null || item.getType() != Material.WHEAT) {
            return;
        }

        if (!canUseGadget(player)) return;

        PlayerData data = main.getDataManager().getPlayerData(player);

            double boosterStrength = 2.0;
            Vector vel = player.getLocation().getDirection().multiply(boosterStrength);
            player.setVelocity(vel);
            data.magicbroom = 1;
    }

    /*
     * This function deals with the Melon cosmetic
     */
    @EventHandler
    public void melon(PlayerInteractEvent event) {
        if (!isRightClick(event)) return;

        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (item == null || item.getType() != Material.MELON) {
            return;
        }

        if (!canUseGadget(player)) {
            return;
        }

        if (player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }

        PlayerData data = main.getDataManager().getPlayerData(player);

        // Supplies are unlimited while testing every cosmetic: no melons needed, none used up
        boolean unlimited = hasUnlimitedSupplies(player);
        if (data.melon <= 0 && !unlimited) {
            return;
        }

        if (unlimited) {
            sendActionBar(player, "&9&l(!) &rTesting: &eunlimited melons");
        } else {
            data.melon--;
            main.getDataManager().saveData(data);

            sendActionBar(player, "&9&l(!) &rYou have &e" + data.melon + " melons");
        }

        player.playSound(player.getLocation(), Sound.EAT, 2, 1);
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 110, 9), true);
        player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP, 110, 9), true);

        if (data.melon == 0 && !unlimited) {
            player.getInventory().clear(player.getInventory().getHeldItemSlot());
        }

        event.setCancelled(true);
    }

    @EventHandler
    public void paintballGun(PlayerInteractEvent event) {
        if (!isRightClick(event)) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (item == null || item.getType() != Material.GOLD_BARDING) {
            return;
        }

        if (!canUseGadget(player)) {
            return;
        }

        PlayerData data = main.getDataManager().getPlayerData(player);

        // Supplies are unlimited while testing every cosmetic: no paintballs needed, none used up
        boolean unlimited = hasUnlimitedSupplies(player);
        if (data.paintball <= 0 && !unlimited) {
            player.sendMessage(main.color("&c&l(!) &rYou do not have anymore &ePaintballs &r:("));
            return;
        }

        Snowball snowball = player.launchProjectile(Snowball.class);
        splatter.launch(snowball);

        if (unlimited) {
            sendActionBar(player, "&9&l(!) &rTesting: &eunlimited paintballs");
        } else {
            data.paintball--;
            main.getDataManager().saveData(data);

            sendActionBar(player, "&9&l(!) &rYou have &e" + data.paintball + " paintballs");
        }

        player.getWorld().playSound(player.getLocation(), Sound.CHICKEN_EGG_POP, 1, 1);
    }

    @EventHandler
    public void snowballHit(ProjectileHitEvent event) {
        Entity entity = event.getEntity();

        if (!(entity instanceof Snowball)) {
            return;
        }

        Snowball snowball = (Snowball) entity;

        // Stops the paintball's trail. Null means this snowball isn't one of the gun's.
        PaintSplatter.Shot shot = splatter.endShot(snowball);
        if (shot == null) {
            return;
        }

        if (!(snowball.getShooter() instanceof Player)) {
            return;
        }

        Player player = (Player) snowball.getShooter();

        GameInstance game = main.getGameManager().GetInstanceOfPlayer(player);

        // Do not allow paintballs to modify blocks during active games.
        if (game != null && game.state == GameState.STARTED) {
            return;
        }

        splatter.splat(snowball, shot);
    }

    /** Puts any paint still on the lobby back. Called when the plugin shuts down. */
    public void shutdown() {
        splatter.shutdown();
        chestGadgets.shutdown();
    }

    private boolean isRightClick(PlayerInteractEvent event) {
        Action action = event.getAction();

        return action.name().contains("RIGHT_CLICK");
    }

    private boolean canUseGadget(Player player) {
        return main.isInLobby(player);
    }

    /** True while the player is testing every cosmetic (/enableallcosmetics): supplies work with no charges and use none. */
    private boolean hasUnlimitedSupplies(Player player) {
        CosmeticManager manager = main.getCosmeticManager();
        return manager != null && manager.hasUnlimitedSupplies(player);
    }

    private void sendActionBar(Player player, String message) {
        String formatted = main.color(message);

        PacketPlayOutChat packet = new PacketPlayOutChat(
                IChatBaseComponent.ChatSerializer.a(
                        "{\"text\":\"" + formatted + "\"}"
                ),
                (byte) 2
        );

        CraftPlayer craftPlayer = (CraftPlayer) player;
        craftPlayer.getHandle().playerConnection.sendPacket(packet);
    }
}
