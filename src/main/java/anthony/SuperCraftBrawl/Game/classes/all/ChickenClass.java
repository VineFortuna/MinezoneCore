package anthony.SuperCraftBrawl.Game.classes.all;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.Game.projectile.ItemProjectile;
import anthony.SuperCraftBrawl.Game.projectile.ProjectileOnHit;
import anthony.util.ItemHelper;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.util.Vector;

public class ChickenClass extends BaseClass {

    public ChickenClass(GameInstance instance, Player player) {
        super(instance, player);
        baseVerticalJump = 1.1;
        createArmor(
                null,
                "e3RleHR1cmVzOntTS0lOOnt1cmw6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNDg5ZmVmMmVmNGY4MWVlYzZkMDdiYWVmNmM0YWVhNzRlNDQyZGNlNzJhMDFkZTk2NGViY2JhYzhhOGQ4MmM3NyJ9fX0=",
                "FFFFFF",
                "FFFFFF",
                "FF7F10",
                6,
                "Chicken"
        );
    }

    @Override
    public void setArmor(EntityEquipment playerEquip) {
        setArmorNew(playerEquip);
    }

    public ItemStack getEggs() {
        ItemStack eggs = ItemHelper.setDetails(new ItemStack(Material.EGG, 10),
                instance.color("&eExplosive Eggs"),
                "",
                instance.color("&7Right click to throw DEADLY eggs!"));
        return eggs;
    }

    /** The damage the eggs do around where they land, in health points. */
    protected double getEggDamage() {
        return 4.0;
    }

    @Override
    public void setItems(Inventory playerInv) {
        playerInv.setItem(0, this.getAttackWeapon());
        playerInv.setItem(1, this.getEggs());
    }

    protected ItemStack getBarrier() {
        ItemStack barrier = ItemHelper.setDetails(new ItemStack(Material.BARRIER),
                instance.color("&c&lOut of Eggs!"),
                "",
                instance.color("&7Each kill regenerates 2 eggs"));

        return barrier;
    }

    @Override
    public void useItem(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item != null && item.getType() == Material.EGG) {
            ItemMeta meta = item.getItemMeta();

            if (meta.getDisplayName().contains("Easter"))
                return;

            event.setCancelled(true);
            if (player.getGameMode() != GameMode.SPECTATOR) {
                for (Player gamePlayer : instance.players)
                    gamePlayer.playSound(player.getLocation(), Sound.CHICKEN_HURT, 1, 1);

                int amount = item.getAmount();
                if (amount > 0) {
                    amount--;
                    if (amount == 0)
                        player.getInventory().setItem(1, getBarrier());
                    else
                        item.setAmount(amount);

                    ItemProjectile proj = new ItemProjectile(instance, player, new ProjectileOnHit() {
                        @SuppressWarnings("deprecation")
                        @Override
                        public void onHit(Player hit) {
                            if (hit == null || hit.getGameMode() != GameMode.SPECTATOR) {
                                Location hitLoc = this.getBaseProj().getEntity().getLocation();
                                player.playSound(hitLoc, Sound.SUCCESSFUL_HIT, 1, 1);

                                for (Player gamePlayer : this.getNearby(2.0)) {
                                    EntityDamageEvent damageEvent = new EntityDamageEvent(gamePlayer,
                                            DamageCause.PROJECTILE, getEggDamage());
                                    instance.getGameManager().getMain().getServer().getPluginManager()
                                            .callEvent(damageEvent);
                                    gamePlayer.damage(getEggDamage(), player);

                                    // Direct hit: launch straight up only — no X/Z drift
                                    if (gamePlayer == hit) {
                                        gamePlayer.setVelocity(new Vector(0, 0.7, 0));
                                    }
                                }
                                for (Player gamePlayer : instance.players) {
                                    gamePlayer.playSound(hitLoc, Sound.EXPLODE, 2, 1);
                                    gamePlayer.playEffect(hitLoc, Effect.EXPLOSION_LARGE, 1);
                                }
                            }
                        }
                    }, new ItemStack(Material.EGG));
                    instance.getGameManager().getProjManager().shootProjectile(proj, player.getEyeLocation(),
                            player.getLocation().getDirection().multiply(2.5D));
                }
            }
        }
    }

    @Override
    public ClassType getType() {
        return ClassType.Chicken;
    }

    @Override
    public ItemStack getAttackWeapon() {
        ItemStack sword = ItemHelper.addEnchant(new ItemStack(Material.WOOD_SWORD), Enchantment.KNOCKBACK, 1);
        ItemMeta meta = sword.getItemMeta();
        meta.spigot().setUnbreakable(true);
        sword.setItemMeta(meta);
        return sword;
    }

    @Override
    public void killEvent(Player damagerPlayer) {
        if (instance.classes.containsKey(damagerPlayer) && !checkIfDead(player, instance)) {
            ItemStack item = ItemHelper.setDetails(
                    new ItemStack(Material.EGG, 2),
                    instance.color("&eExplosive Eggs"),
                    "",
                    instance.color("&7Right click to throw DEADLY eggs!")
            );

            damagerPlayer.sendMessage(instance.getGameManager().getMain().color(
                    "&2&l(!) &rYou got a kill and gained 2 extra &eExplosive Eggs"
            ));

            ItemStack currentItem = damagerPlayer.getInventory().getItem(1);

            if (currentItem == null || currentItem.getType() != Material.EGG) {
                damagerPlayer.getInventory().setItem(1, item);
            } else {
                damagerPlayer.getInventory().addItem(item);
            }
        }
    }
}