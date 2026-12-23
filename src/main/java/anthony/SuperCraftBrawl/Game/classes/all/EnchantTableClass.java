package anthony.SuperCraftBrawl.Game.classes.all;

import anthony.SuperCraftBrawl.Game.GameManager;
import anthony.SuperCraftBrawl.Game.projectile.ItemProjectile;
import anthony.SuperCraftBrawl.Game.projectile.ProjectileOnHit;
import anthony.SuperCraftBrawl.gui.EnchantTableAbilityGUI;
import anthony.SuperCraftBrawl.Game.classes.Ability;
import anthony.util.SoundManager;
import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import anthony.util.ItemHelper;
import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import xyz.xenondevs.particle.ParticleBuilder;
import xyz.xenondevs.particle.ParticleEffect;

import java.util.*;

public class EnchantTableClass extends BaseClass {

	private ItemStack weapon;
	private ItemStack enchantItem;
	private final Ability enchantAbility = new Ability("&d&lEnchant", player);
	private static final double LIFESTEAL_HEALING = 0.75;
	private static final double BLEEDING_TOTAL_DAMAGE = 2;
	private static final double BLEEDING_DURATION = 4;
	private static final double BLEEDING_PROC_INTERVAL_SECONDS = 1;
	private static final double FIRE_ASPECT_DURATION_SECONDS = 4;
	private static final int BOOMERANG_RETURN_DELAY = 3;
	/** Marks a Boomerang sword lying on the ground, which nobody but its thrower can pick up. */
	public static final String BOOMERANG_SWORD_META = "BoomerangSword";
	private static final int ON_HIT_EXP = 10;
	private static final int ON_KILL_EXP = 50;
	public static final int PER_LEVEL_EXP = 100;
	private final Map<LivingEntity, BukkitRunnable> bleedingEntities = new HashMap<>();
	// The Boomerang throw that hasn't come back yet, all null when the sword isn't out
	private ItemProjectile thrownSword;
	private Item droppedSword;
	private BukkitTask swordReturnTask;

	public int totalLevels = 0; // testing
	public int totalExp = 0; // testing
	private static final PotionEffect weaknessEffect = new PotionEffect(PotionEffectType.WEAKNESS, 999999999, 0, false, true); // testing
	private static final PotionEffect weaknessEffect2 = new PotionEffect(PotionEffectType.WEAKNESS, 999999999, 1, false, true); // testing

	public boolean weakness; // testing
	public boolean weakness2; // testing

	private static final double PLAYER_BASE_DAMAGE = 1; // A player's fist, which the weapon's Attack Damage is added on top of
	private static final double SHARPNESS_DAMAGE_PER_LEVEL = 1.25;
	private static final double WEAKNESS_DAMAGE_PER_LEVEL = 0.5;
	private static final double STRENGTH_MULTIPLIER_PER_LEVEL = 1.3;
	public Double customWeaponDamage; // testing: the sword's Attack Damage bonus set with NBT by /etv 5 and 6, or null

	public EnchantTableClass(GameInstance instance, Player player) {
		super(instance, player);
		createArmor(
				null,
				"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMTc2MmExNWIwNDY5MmEyZTRiM2ZiMzY2M2JkNGI3ODQzNGRjZTE3MzJiOGViMWM3YTlmN2MwZmJmNmYifX19",
				"120021",
				6,
				"EnchantmentTable"
		);

		initializeItems();
		updateExpBar();
	}

	private void initializeItems() {
		// Weapon
		weapon = ItemHelper.setDetails(
				new ItemStack(Material.WOOD_SWORD),
				"&d&lNot so great of a Sword"
		);
		ItemHelper.setUnbreakable(weapon);

		// Enchant Ability
		enchantItem = ItemHelper.setDetails(
				new ItemStack(Material.ENCHANTMENT_TABLE),
				enchantAbility.getAbilityNameRightClickMessage(),
				"&7Gain exp by hitting and killing enemies",
				"&7Use it to enchant your sword",
				"",
				"&7You keep your exp on death",
				"",
				"&7On hit: &a" + ON_HIT_EXP + " &7exp",
				"&7On kill: &a" + ON_KILL_EXP + " &7exp",
				"&7Level up amount: &a" + PER_LEVEL_EXP + " &7exp"
		);
	}

	@Override
	public void doDamage(EntityDamageByEntityEvent event) {
		checkWeaponMeleeDamage(event);
	}

	private void checkWeaponMeleeDamage(EntityDamageByEntityEvent event) {
		ItemStack heldItem = player.getInventory().getItem(player.getInventory().getHeldItemSlot());

		boolean isWeaponMelee =
				event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
						&& heldItem != null
						&& heldItem.equals(weapon);

		if (!isWeaponMelee) return;

		Entity damageeEntity = event.getEntity();

		if (!(damageeEntity instanceof LivingEntity)) return;
		LivingEntity damageeLivingEntity = (LivingEntity) damageeEntity;
		checkLifesteal(damageeLivingEntity);
		checkBleeding(damageeLivingEntity);
		checkFireAspect(damageeLivingEntity);
		checkKnockback(damageeEntity);

		if (!(damageeLivingEntity instanceof Player)) return;
		addExp(ON_HIT_EXP);
	}

	private void checkLifesteal(LivingEntity damageeLivingEntity) {
		if (!hasEnchantment(Enchantment.LIFESTEAL.displayName)) return;
		onLifesteal(damageeLivingEntity);
	}

	private void checkBleeding(LivingEntity damageeLivingEntity) {
		if (!hasEnchantment(Enchantment.BLEEDING.displayName)) return;
		onBleeding(damageeLivingEntity);
	}

	private void checkFireAspect(LivingEntity damageeLivingEntity) {
		if (!hasEnchantment(Enchantment.FIRE_ASPECT_1.displayName)) return;
		onFireAspect(damageeLivingEntity);
	}

	private void checkKnockback(Entity entity) {
		if (!hasEnchantment(Enchantment.KNOCKBACK_3.displayName)) return;
		onKnockback(entity);
	}

	private void onLifesteal(LivingEntity damageeLivingEntity) {
		player.setHealth(Math.min(player.getHealth() + LIFESTEAL_HEALING, player.getMaxHealth()));
		displayLifestealParticles(damageeLivingEntity);
		SoundManager.playSoundToAll(player, Sound.SILVERFISH_IDLE, 1, 0.5f);
	}

	private void displayLifestealParticles(LivingEntity damageeLivingEntity) {
		ParticleBuilder particleBuilder = new ParticleBuilder(ParticleEffect.REDSTONE);
		particleBuilder.setColor(java.awt.Color.PINK);

		Location initialLocation = damageeLivingEntity.getEyeLocation();
		Location finalLocation = player.getEyeLocation();
		Vector direction = finalLocation.toVector().subtract(initialLocation.toVector());
		double distance = direction.length();
		direction.normalize();

		for (double j = 0; j <= distance; j+= 0.5) {
			Vector offset = direction.clone().multiply(j);
			Location particleLocation = initialLocation.clone().add(offset);
			particleBuilder.setLocation(particleLocation);
			particleBuilder.display(instance.players);
		}

//		// Spawn particles randomly
//		int particles = 15;
//		double radius = 1.2;
//		double yOffset = 2.2;
//
//		for (int i = 0; i < particles; i++) {
//			// Generate random offsets within the radius
//			double x = (Math.random() - 0.5) * radius;
//			double z = (Math.random() - 0.5) * radius;
//
//			// Calculate location and display
//			Location particleLocation = initialLocation.clone().add(x, yOffset, z);
//			particleBuilder.setLocation(particleLocation);
//			particleBuilder.display(instance.players);
//		}
	}

	private void onBleeding(LivingEntity damageeLivingEntity) {
		long ticksPerProc = (long) (BLEEDING_PROC_INTERVAL_SECONDS * 20);
		double damagePerProc = (BLEEDING_TOTAL_DAMAGE / BLEEDING_DURATION) / ((double) 20 / ticksPerProc);
		double durationInTicks = BLEEDING_DURATION *  ((double) 20 / ticksPerProc);

		checkIfIsAlreadyBleeding(damageeLivingEntity);

		new BukkitRunnable() {
			int ticks = 0;
			@Override
			public void run() {
				boolean isDamageeDead;
				if (damageeLivingEntity instanceof Player) {
					Player damageePlayer = (Player) damageeLivingEntity;
					isDamageeDead = checkIfDead(damageePlayer, instance);
				} else isDamageeDead = damageeLivingEntity.isDead();

				if (ticks > durationInTicks || isDamageeDead) {
					this.cancel();
					return;
				}
				applyBleed(damageeLivingEntity, damagePerProc);
				bleedingEntities.put(damageeLivingEntity, this);
				ticks++;
			}
		}.runTaskTimer(instance.getGameManager().getMain(), 0, ticksPerProc);
	}

	private void checkIfIsAlreadyBleeding(LivingEntity damageeLivingEntity) {
		if (bleedingEntities.containsKey(damageeLivingEntity)) {
			bleedingEntities.get(damageeLivingEntity).cancel();
			bleedingEntities.remove(damageeLivingEntity);
		}
	}

	private void applyBleed(LivingEntity damageeLivingEntity, double damage) {
		double animationDamage = 0;
		double currentHealth = damageeLivingEntity.getHealth();
		double newHealth = Math.max(0, currentHealth - damage);
		if (newHealth == 0) {
			newHealth = 1;
			EntityDamageEvent damageEvent = new EntityDamageEvent(damageeLivingEntity, EntityDamageEvent.DamageCause.VOID, 1.0);
			instance.getGameManager().getMain().getServer().getPluginManager().callEvent(damageEvent);
			animationDamage = damageEvent.getDamage();
		}
		damageeLivingEntity.setHealth(newHealth);
		damageeLivingEntity.damage(animationDamage);
		// Particles
		displayBleedingParticles(damageeLivingEntity);
	}

	private void displayBleedingParticles(LivingEntity damageeLivingEntity) {
		ParticleBuilder particleBuilder = new ParticleBuilder(ParticleEffect.REDSTONE);

		Location location = damageeLivingEntity.getLocation();

		// Spawn particles randomly around the player's upper body
		int particles = 15;
		double radius = 1.2;
		double yOffset = 2.2;

		for (int i = 0; i < particles; i++) {
			// Generate random offsets within the radius
			double x = (Math.random() - 0.5) * radius;
			double z = (Math.random() - 0.5) * radius;

			// Calculate location and display
			Location particleLocation = location.clone().add(x, yOffset, z);
			particleBuilder.setLocation(particleLocation);
			particleBuilder.display(instance.players);
		}
	}

	private void onFireAspect(Entity damageeEntity) {
		damageeEntity.setFireTicks((int) (FIRE_ASPECT_DURATION_SECONDS * 20));
	}

	private void onKnockback(Entity damageeEntity) {
		applyKnockback(damageeEntity, player, 3.0);
	}

	public void applyKnockback(Entity damagee, Player damager, double strength) {
		Vector direction = damagee.getLocation().toVector().subtract(damager.getLocation().toVector()).normalize();
		Vector knockback = direction.multiply(strength);
		knockback.setY(0.2);
		damagee.setVelocity(knockback);
	}

	private boolean hasEnchantment(String searchString) {
		ItemMeta itemMeta = weapon.getItemMeta();
		if (!itemMeta.hasLore()) return false;
		List<String> lore = itemMeta.getLore();

		return lore.stream()
				.anyMatch(line -> line.contains(searchString));
	}

	@Override
	public void killEvent(Player damagerPlayer) {
		if (!instance.classes.containsKey(damagerPlayer) || checkIfDead(player, instance)) return;
		addExp(ON_KILL_EXP);
	}

	public void addExp(int amount) {
		totalExp += amount;
		checkForLevelChange();
		updateExpBar();
	}

	public void subtractExp(int amount) {
		totalExp = Math.max(0, totalExp - amount);
		checkForLevelChange();
		updateExpBar();
	}

	private void checkForLevelChange() {
		int newLevels = totalExp / PER_LEVEL_EXP;

		if (newLevels == totalLevels) return;

		if (newLevels > totalLevels) onLevelUp();
		else onLevelDown();
		totalLevels = newLevels;
	}

	private void onLevelDown() {
	}

	private void updateExpBar() {
		int currentLevelExp = totalExp % PER_LEVEL_EXP;
		float levelProgress = (float) currentLevelExp / PER_LEVEL_EXP;
		player.setLevel(totalLevels);
		player.setExp(levelProgress);
	}

	private void onLevelUp() {
		SoundManager.playSoundToPlayer(player, Sound.LEVEL_UP, 1, 1);
	}

	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getItem();
		Action action = event.getAction();

		if (item == null) return;

		if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

		if (item.equals(enchantItem)) {
			new EnchantTableAbilityGUI(
					instance.getGameManager().getMain(),
					this
			).inv.open(player);
		}

		if (item.equals(weapon)) {
			if (hasEnchantment(Enchantment.BOOMERANG.displayName)) {
				event.setCancelled(true);
				throwSword();
			}
		}
	}

	private void throwSword() {
		cancelBoomerang();

		ItemProjectile itemProjectile = new ItemProjectile(instance, player, new ProjectileOnHit() {
			@Override
			public void onHit(Player playerHit) {
				if (this.getBaseProj() == thrownSword) {
					dropSword(this.getBaseProj().getEntity().getLocation());
				}

				if (playerHit != null) {
					if (checkIfDead(playerHit, instance)) return;
					if (instance.getGameManager().spawnProt.containsKey(playerHit)) return;
					if (bedrockInvincibility) return;
					addExp(ON_HIT_EXP);
					checkBleeding(playerHit);
					checkFireAspect(playerHit);
					checkLifesteal(playerHit);
					checkKnockback(playerHit);

					playerHit.damage(getMeleeDamage(), player);
					playBoomerangSound(playerHit.getLocation());
				} else {
					Location hitLoc = this.getBaseProj().getEntity().getLocation();
					playBoomerangSound(hitLoc);
				}
			}
		}, weapon, BOOMERANG_RETURN_DELAY * 20); // It doesn't fly on after the sword is back
		instance.getGameManager().getProjManager().shootProjectile(itemProjectile, player.getLocation().add(0, 1.5, 0),
				player.getLocation().getDirection().multiply(2.0D));

		player.getInventory().remove(weapon);
		thrownSword = itemProjectile;
		swordReturnTask = Bukkit.getScheduler().runTaskLater(instance.getGameManager().getMain(), this::returnSword, BOOMERANG_RETURN_DELAY * 20);
	}

	/** Leaves the sword where the throw ended, until it returns or its thrower picks it up. */
	private void dropSword(Location location) {
		droppedSword = location.getWorld().dropItem(location, weapon.clone());
		droppedSword.setVelocity(new Vector(0, 0, 0));
		droppedSword.setMetadata(BOOMERANG_SWORD_META, new FixedMetadataValue(instance.getGameManager().getMain(), true));
		GameManager.protectDrop(droppedSword);
	}

	/** This player walked over a Boomerang sword. If it's the one they threw, they get it back early. */
	public void pickUpBoomerangSword(Item sword) {
		if (sword.equals(droppedSword)) returnSword();
	}

	private void returnSword() {
		cancelBoomerang();
		// They may have left the game or switched class since the throw
		if (instance.classes.get(player) == this) addSwordBack();
	}

	/** Takes the sword off the ground and stops its return. */
	private void cancelBoomerang() {
		if (swordReturnTask != null) swordReturnTask.cancel();
		if (droppedSword != null) droppedSword.remove();
		swordReturnTask = null;
		droppedSword = null;
		thrownSword = null;
	}

	@Override
	public void onPlayerDied() {
		cancelBoomerang(); // They respawn with the sword
	}

	@Override
	public void GameEnd() {
		cancelBoomerang();
	}

	private void addSwordBack() {
		Inventory inventory = player.getInventory();
		ItemStack item = inventory.getItem(0);

		if (item != null && !item.isSimilar(weapon)) {
			int emptySlot = inventory.firstEmpty();
			if (emptySlot != -1) {
				inventory.setItem(emptySlot, item);
			}
		}

		inventory.setItem(0, weapon);
		SoundManager.playItemPickup(player);
	}

	private void playBoomerangSound(Location location) {
		SoundManager.playSoundToAll(player, location, Sound.ANVIL_LAND, 2, 1.5f);
	}

	@Override
	public void setItems(Inventory playerInv) {
		removeAllEnchantments(weapon);
		applyCustomWeaponDamage();
		playerInv.setItem(0, weapon);
		playerInv.setItem(1, enchantItem);
		if (weakness) {
			player.addPotionEffect(weaknessEffect);
		} else if (weakness2) {
			player.addPotionEffect(weaknessEffect2);
		}
	}

	private void removeAllEnchantments(ItemStack item) {
		ItemMeta itemMeta = item.getItemMeta();
		if (itemMeta == null) return;

		for (org.bukkit.enchantments.Enchantment enchantment : itemMeta.getEnchants().keySet()) {
			itemMeta.removeEnchant(enchantment);
		}

		if (!itemMeta.hasLore()) return;
		itemMeta.setLore(null);
		item.setItemMeta(itemMeta);
	}

	public int getTotalLevels() {
		return totalLevels;
	}

	@Override
	public ClassType getType() {
		return ClassType.EnchantTable;
	}

	@Override
	public ItemStack getAttackWeapon() {
		return weapon;
	}

	public void setWeapon(ItemStack weapon) {
		this.weapon = weapon;
	}

	/**
	 * The damage a melee hit with the weapon deals, before armor and critical hits, worked out the way 1.8 does it:
	 * the Attack Damage attribute (fist + weapon bonus - Weakness, times Strength), then Sharpness on top.
	 * The Boomerang throw uses it, so throwing the sword always hits as hard as swinging it.
	 */
	private double getMeleeDamage() {
		double attackDamage = PLAYER_BASE_DAMAGE + getWeaponAttackBonus();
		double strengthMultiplier = 1;

		for (PotionEffect effect : player.getActivePotionEffects()) {
			int level = effect.getAmplifier() + 1;
			if (effect.getType().equals(PotionEffectType.WEAKNESS)) {
				attackDamage -= WEAKNESS_DAMAGE_PER_LEVEL * level;
			} else if (effect.getType().equals(PotionEffectType.INCREASE_DAMAGE)) {
				strengthMultiplier += STRENGTH_MULTIPLIER_PER_LEVEL * level;
			}
		}

		double sharpnessLevel = weapon.getEnchantmentLevel(org.bukkit.enchantments.Enchantment.DAMAGE_ALL);
		return Math.max(0, attackDamage * strengthMultiplier) + sharpnessLevel * SHARPNESS_DAMAGE_PER_LEVEL;
	}

	// The weapon's Attack Damage bonus: the NBT one from /etv 5 and 6, otherwise the item's vanilla default
	private double getWeaponAttackBonus() {
		if (customWeaponDamage != null) return customWeaponDamage;

		switch (weapon.getType()) {
			case WOOD_SWORD:
			case GOLD_SWORD:
				return 4;
			case STONE_SWORD:
				return 5;
			case IRON_SWORD:
				return 6;
			case DIAMOND_SWORD:
				return 7;
			default:
				return 0; // A stick, or anything else with no Attack Damage bonus
		}
	}

	// Rewrites the sword's NBT damage, so it's kept however the sword was rebuilt (enchanting, dying)
	public void applyCustomWeaponDamage() {
		if (customWeaponDamage == null) return;
		ItemHelper.setAttackDamage(weapon, customWeaponDamage);
	}

	public enum Enchantment {

		BOOMERANG(
				Material.ARROW,
				"Boomerang",
				"&6&l",
				1,
				"&7You can throw your sword",
				"&7Applies all enchantment effects"
		),
		LIFESTEAL(
				Material.APPLE,
				"Lifesteal",
				"&d&l",
				1,
				"&7Your hits heal you for &e" + ItemHelper.formatDouble(LIFESTEAL_HEALING / 2) + " &c❤"
		),
		BLEEDING(
				Material.REDSTONE,
				"Bleeding",
				"&4&l",
				2,
				"&7Your hits apply Bleeding",
				"&7Dealing &e" + ItemHelper.formatDouble(BLEEDING_TOTAL_DAMAGE / 2) + " &c❤ &7of damage over &a" + ItemHelper.formatDouble(BLEEDING_DURATION) + "&as"
		),
		FIRE_ASPECT_1(
				Material.BLAZE_POWDER,
				"Fire Aspect I",
				"&c&l",
				2,
				"&7Your hits set the player on fire for &a" + ItemHelper.formatDouble(FIRE_ASPECT_DURATION_SECONDS) + "&as"
		),
		KNOCKBACK_3(
				Material.GOLD_INGOT,
				"Knockback III",
				"&e&l",
				2,
				"&7Your hits do a lot of knockback"
		),
		SHARPNESS_2(
				Material.DIAMOND,
				"Sharpness II",
				"&b&l",
				5,
				"&7Your hits do &e2.5 &7more damage"
		);

        private final String displayName;
		private final int cost;
		private final ItemStack item;

		Enchantment(Material material, String displayName, String color, int cost, String... lore) {
            this.displayName = displayName;
			this.cost = cost;

			this.item = ItemHelper.setDetails(
					new ItemStack(material, cost),
					color + displayName,
					lore
			);
		}

		public ItemStack getItem() {
			return item;
		}

		public int getCost() {
			return cost;
		}

		public String getDisplayName() {
			return displayName;
		}
	}
}

// (Right-Click) (Right-Click) (Right-Click)

// Fix boomerang mc killing you
// Fix Bleeding mc killing you
