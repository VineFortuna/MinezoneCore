package anthony.SuperCraftBrawl.Game.classes.all;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.Game.projectile.ItemProjectile;
import anthony.SuperCraftBrawl.Game.projectile.ProjectileOnHit;
import anthony.util.ChatColorHelper;
import anthony.util.ItemHelper;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Random;

public class SummonerClass extends BaseClass {
	private ItemStack weapon;
	private ItemStack summonMobItem;
	private BukkitRunnable egg;
	private int count = 0;
	
	public SummonerClass(GameInstance instance, Player player) {
		super(instance, player);
		createArmor(
				null,
				"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTA2ODZhMGQ5MzliYzlhY2YxY2UxZjY2OGQ0MDg0ZTdlNjRkNjE1NTUzZmIxYzM2ZjUxMjdiNDFjOGNiNzkxMSJ9fX0=",
				"482B56",
				6,
				"Summoner"
		);
	}
	
	/** Whether the Zombies get Speed II. */
	protected boolean zombiesAreFast() {
		return true;
	}

	/** Spawns one of the Summoner's Zombies where the egg landed. */
	protected void spawnZombie(Location hitLoc) {
		// Spawning Zombie
		Zombie en = (Zombie) player.getWorld().spawnCreature(hitLoc, EntityType.ZOMBIE);
		// Customizing Zombie
		// Setting Zombie to not de-spawn when far away
		en.setRemoveWhenFarAway(false);
		// Setting Zombie name to owner's
		en.setCustomName(ChatColorHelper.color("&c" + player.getName() + "'s &eZombie"));
		// Setting Custom name visible
		en.setCustomNameVisible(true);
		// Setting Zombie higher speed
		if (zombiesAreFast()) en.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 999999, 1, false, false));
		// Setting full unbreakable leather armor
		EntityEquipment equipment = en.getEquipment();
		
		// Helmet
		ItemStack helmet = ItemHelper.create(Material.LEATHER_HELMET);
		ItemHelper.setUnbreakable(helmet);
		// Chestplate
		ItemStack chestplate = ItemHelper.create(Material.LEATHER_CHESTPLATE);
		ItemHelper.setUnbreakable(chestplate);
		// Leggings
		ItemStack leggings = ItemHelper.create(Material.LEATHER_LEGGINGS);
		ItemHelper.setUnbreakable(leggings);
		// Boots
		ItemStack boots = ItemHelper.create(Material.LEATHER_BOOTS);
		ItemHelper.setUnbreakable(boots);
		
		equipment.setHelmet(helmet);
		equipment.setChestplate(chestplate);
		equipment.setLeggings(leggings);
		equipment.setBoots(boots);
		
		// Setting unbreakable diamond sword
		ItemStack sword = ItemHelper.create(Material.DIAMOND_SWORD);
		ItemHelper.setUnbreakable(sword);
		
		equipment.setItemInHand(sword);
		
		// Damage Summoner when spawns mob
//							EntityDamageEvent damageEvent = new EntityDamageEvent(player, DamageCause.PROJECTILE, 2.0);
//							instance.getManager().getMain().getServer().getPluginManager().callEvent(damageEvent);
//							player.damage(2.0);
		en.setTarget(instance.getNearestPlayer(player, en, 150));
	}

	/** Spawns one of the Summoner's Creepers where the egg landed. */
	protected Creeper spawnCreeper(Location hitLoc) {
		// Spawning Creeper
		Creeper en = (Creeper) player.getWorld().spawnCreature(hitLoc, EntityType.CREEPER);
		// Customizing Creeper
		// Setting Creeper to not de-spawn when far away
		en.setRemoveWhenFarAway(false);
		// Setting Creeper Name to owner's
		en.setCustomName(ChatColorHelper.color("&c" + player.getName() + "'s &eCreeper"));
		// Setting Custom name visible
		en.setCustomNameVisible(true);
		// Setting to Charged Creeper
		en.setPowered(true);
		en.setTarget(instance.getNearestPlayer(player, en, 150));
		return en;
	}

	/** Spawns one of the Summoner's Skeletons where the egg landed. */
	protected void spawnSkeleton(Location hitLoc) {
		// Spawning Skeleton
		Skeleton en = (Skeleton) player.getWorld().spawnCreature(hitLoc, EntityType.SKELETON);
		// Customizing Skeleton
		// Setting Skeleton to not de-spawn when far away
		en.setRemoveWhenFarAway(false);
		// Setting Skeleton Name to owner's
		en.setCustomName(ChatColorHelper.color("&c" + player.getName() + "'s &eSkeleton"));
		// Setting Custom name visible
		en.setCustomNameVisible(true);
		// Setting Bow
		EntityEquipment equipment = en.getEquipment();
		// Setting Flame
		ItemStack flameBow = ItemHelper.create(Material.BOW);
		flameBow.addEnchantment(Enchantment.ARROW_FIRE, 1);
		// Setting Unbreakable
		ItemHelper.setUnbreakable(flameBow);
		equipment.setItemInHand(flameBow);
		
		// Setting unbreakable gold armor
		// Helmet
		ItemStack helmet = ItemHelper.create(Material.GOLD_HELMET);
		ItemHelper.setUnbreakable(helmet);
		// Chestplate
		ItemStack chestplate = ItemHelper.create(Material.GOLD_CHESTPLATE);
		ItemHelper.setUnbreakable(chestplate);
		
		equipment.setHelmet(helmet);
		equipment.setChestplate(chestplate);
		en.setTarget(instance.getNearestPlayer(player, en, 150));
	}

	@Override
	public ClassType getType() {
		return ClassType.Summoner;
	}
	
	@Override
	public void setArmor(EntityEquipment playerEquip) {
		setArmorNew(playerEquip);
	}
	
	@Override
	public ItemStack getAttackWeapon() {
		return weapon;
	}
	
	@Override
	public void setNameTag() {
		// TODO Auto-generated method stub
		
	}
	
	@Override
	public void tick(int gameTicks) {
		if (instance.classes.containsKey(player) && instance.classes.get(player).getType() == ClassType.Summoner
				&& instance.classes.get(player).getLives() > 0) {
			if (count >= 7) {
				String msg = instance.getGameManager().getMain()
						.color("&eSummons &rremaining: &cnone");
				getActionBarManager().setActionBar(player, "summoner.count", msg, 2);
			} else {
				String msg = instance.getGameManager().getMain()
						.color("&eSummons &rremaining: &e" + (7 - count));
				getActionBarManager().setActionBar(player, "summoner.count", msg, 2);
			}
			if (summon.getTime() < 6000) {
				int seconds = (6000 - summon.getTime()) / 1000 + 1;
				String msg = instance.getGameManager().getMain()
						.color("&2&lSummon &rregenerates in: &e" + seconds + "s");
				getActionBarManager().setActionBar(player, "summon.cooldown", msg, 2);
			} else {
				String msg = instance.getGameManager().getMain()
						.color("&rYou can use &2&lSummon");
				getActionBarManager().setActionBar(player, "summon.cooldown", msg, 2);
			}
			
		}
	}
	
	@Override
	public void setItems(Inventory playerInv) {
		summon.startTime = System.currentTimeMillis() - 100000;
		count = 0;
		
		// Weapon
		ItemStack weapon = ItemHelper.create(Material.ENCHANTED_BOOK, "&0Book of Wisdom");
		weapon.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 3); // Sharpness 3
		weapon.addUnsafeEnchantment(Enchantment.KNOCKBACK, 1);  // Knockback 1
		
		this.weapon = weapon;
		
		// Summon Mob
		ItemStack summonMobItem = ItemHelper.create(Material.MONSTER_EGG, "&2&lSummons Call");
		
		this.summonMobItem = summonMobItem;
		
		// Setting items
		playerInv.setItem(0, weapon);
		playerInv.setItem(1, summonMobItem);
	}
	
	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getItem();
		if (item != null) {
			if (item.equals(summonMobItem)
					&& (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)) {
				if (egg != null)
					return;
				else if (summon.getTime() < 6000) {
					int seconds = (6000 - summon.getTime()) / 1000 + 1;
					player.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET
							+ "Summon is still regenerating for " + ChatColor.YELLOW + seconds + " more seconds ");
					return;
				} else if (count >= 7) {
					player.sendMessage(instance.getGameManager().getMain()
							.color("&c&l(!) &rYou have used the max amount of Summons"));
					return;
				}
				
				Random r = new Random();
				int chance = r.nextInt(3) + 1;
				
				// Spawn Zombie
				if (chance == 1) {
					ItemProjectile proj = new ItemProjectile(instance, player, new ProjectileOnHit() {
						@Override
						public void onHit(Player hit) {
							Location hitLoc = this.getBaseProj().getEntity().getLocation();
							// Playing Sound
							player.playSound(hitLoc, Sound.SUCCESSFUL_HIT, 1, 1);
							
							spawnZombie(hitLoc);
						}
						
					}, new ItemStack(Material.MONSTER_EGG));
					instance.getGameManager().getProjManager().shootProjectile(proj, player.getEyeLocation(),
							player.getLocation().getDirection().multiply(2.0D));
					// Spawn Creeper
				} else if (chance == 2) {
					ItemProjectile proj = new ItemProjectile(instance, player, new ProjectileOnHit() {
						@Override
						public void onHit(Player hit) {
							Location hitLoc = this.getBaseProj().getEntity().getLocation();
							// Playing Sound
							player.playSound(hitLoc, Sound.SUCCESSFUL_HIT, 1, 1);
							
							spawnCreeper(hitLoc);
						}
						
					}, new ItemStack(Material.MONSTER_EGG));
					instance.getGameManager().getProjManager().shootProjectile(proj, player.getEyeLocation(),
							player.getLocation().getDirection().multiply(2.0D));
					// Spawn Skeleton
				} else if (chance == 3) {
					ItemProjectile proj = new ItemProjectile(instance, player, new ProjectileOnHit() {
						@Override
						public void onHit(Player hit) {
							Location hitLoc = this.getBaseProj().getEntity().getLocation();
							// Playing Sound
							player.playSound(hitLoc, Sound.SUCCESSFUL_HIT, 1, 1);
							
							spawnSkeleton(hitLoc);
						}
						
					}, new ItemStack(Material.MONSTER_EGG));
					instance.getGameManager().getProjManager().shootProjectile(proj, player.getEyeLocation(),
							player.getLocation().getDirection().multiply(2.0D));
				}
				count++;
				summon.restart();
			}
		}
	}
}
