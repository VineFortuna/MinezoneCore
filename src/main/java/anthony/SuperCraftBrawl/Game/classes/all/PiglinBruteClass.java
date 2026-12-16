package anthony.SuperCraftBrawl.Game.classes.all;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.GameState;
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

public class PiglinBruteClass extends BaseClass {

	public PiglinBruteClass(GameInstance instance, Player player) {
		super(instance, player);
		createArmor(
				null,
				"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvM2UzMDBlOTAyNzM0OWM0OTA3NDk3NDM4YmFjMjllM2E0Yzg3YTg0OGM1MGIzNGMyMTI0MjcyN2I1N2Y0ZTFjZiJ9fX0=",
				"302F35",
				"302F35",
				"F29271",
				6,
				"PiglinBrute"
		);
	}

	@Override
	public void setArmor(EntityEquipment playerEquip) {
		setArmorNew(playerEquip);
	}

	public ItemStack getGoldBalls() {
		return ItemHelper.setDetails(new ItemStack(Material.GOLD_BLOCK, 1),
				"&eGold Balls",
				 "&7Right click to throw DEADLY gold balls!");
	}

	@Override
	public void tick(int gameTicks) {
		if (!isPlayerAlive()) return;
		if (instance.state == GameState.ENDED) return;

		// Slot 1 is empty (null) once the last gold ball is thrown
		ItemStack goldBallSlot = player.getInventory().getItem(1);
		if (goldBallSlot != null && goldBallSlot.getType() != Material.GOLD_BLOCK)
			player.getInventory().setItem(1, getBarrier());
	}

	/** The last gold ball was thrown: the barrier takes the slot until a kill gives one back. */
	protected void onOutOfGoldBalls() {
		player.getInventory().setItem(1, getBarrier());
	}

	private ItemStack getBarrier() {
		ItemStack barrier = ItemHelper.setDetails(new ItemStack(Material.BARRIER),
				instance.color("&c&lOut of Gold Balls!"),
				instance.color("&7Each kill regenerates 1 Gold Ball"));
		return barrier;
	}

	@Override
	public void setItems(Inventory playerInv) {
		playerInv.setItem(0, this.getAttackWeapon());
		ItemStack goldBalls = getGoldBalls();
		goldBalls.setAmount(5);
		playerInv.setItem(1, goldBalls);
	}

	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getItem();
		if (item != null && item.getType() == Material.GOLD_BLOCK) {
			if (player.getGameMode() != GameMode.SPECTATOR) {
				int amount = item.getAmount();
				if (amount > 0) {
					amount--;
					if (amount == 0)
						onOutOfGoldBalls();
					else
						item.setAmount(amount);
					ItemProjectile proj = new ItemProjectile(instance, player, new ProjectileOnHit() {
						@Override
						public void onHit(Player hit) {
							if (hit == null || hit.getGameMode() != GameMode.SPECTATOR) {
								Location hitLoc = this.getBaseProj().getEntity().getLocation();
								player.playSound(hitLoc, Sound.SUCCESSFUL_HIT, 1, 1);

								for (Player gamePlayer : this.getNearby(3.0)) {
									if (instance.duosMap != null) {
										if (!(instance.team.get(gamePlayer).equals(instance.team.get(player)))) {
											EntityDamageEvent damageEvent = new EntityDamageEvent(gamePlayer,
													DamageCause.PROJECTILE, 4.0);
											instance.getGameManager().getMain().getServer().getPluginManager()
													.callEvent(damageEvent);
											gamePlayer.damage(4.0, player);
										}
									} else {
										EntityDamageEvent damageEvent = new EntityDamageEvent(gamePlayer,
												DamageCause.PROJECTILE, 4.0);
										instance.getGameManager().getMain().getServer().getPluginManager()
												.callEvent(damageEvent);
										gamePlayer.damage(4.0, player);
									}
								}
								player.getWorld().playSound(hitLoc, Sound.EXPLODE, 2, 1);
								player.getWorld().playEffect(hitLoc, Effect.EXPLOSION_HUGE, 1);

							}
						}

					}, new ItemStack(Material.GOLD_BLOCK));
					instance.getGameManager().getProjManager().shootProjectile(proj, player.getEyeLocation(),
							player.getLocation().getDirection().multiply(2.5D));
				}
				event.setCancelled(true);
			}
		}
	}

	@Override
	public ClassType getType() {
		return ClassType.PiglinBrute;
	}

	@Override
	public void setNameTag() {
		// TODO Auto-generated method stub

	}

	@Override
	public ItemStack getAttackWeapon() {
		ItemStack item = ItemHelper.addEnchant(
				ItemHelper.setDetails(new ItemStack(Material.GOLD_AXE), ChatColor.YELLOW + "Gold Axe"),
				Enchantment.KNOCKBACK, 3);
		ItemMeta meta = item.getItemMeta();
		meta.spigot().setUnbreakable(true);
		item.setItemMeta(meta);
		return item;
	}

	@Override
	public void killEvent(Player damagerPlayer) {
		if (instance.classes.containsKey(damagerPlayer) && !checkIfDead(player, instance)) {
			damagerPlayer.sendMessage(instance.getGameManager().getMain().color("&2&l(!) &rYou got a kill and gained an extra &eGold Ball"));

			// The barrier is in the slot while there are none left, and the ball takes its place
			ItemStack currentItem = damagerPlayer.getInventory().getItem(1);
			if (currentItem == null || currentItem.getType() != Material.GOLD_BLOCK)
				damagerPlayer.getInventory().setItem(1, getGoldBalls());
			else
				damagerPlayer.getInventory().addItem(getGoldBalls());
		}
	}

}
