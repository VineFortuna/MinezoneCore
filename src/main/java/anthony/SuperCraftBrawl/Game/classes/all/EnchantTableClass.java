package anthony.SuperCraftBrawl.Game.classes.all;

import anthony.util.ChatColorHelper;
import anthony.SuperCraftBrawl.Game.classes.Ability;
import anthony.util.SoundManager;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import anthony.util.ItemHelper;
import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import net.md_5.bungee.api.ChatColor;

public class EnchantTableClass extends BaseClass {

	private Ability enchantAbility = new Ability("Enchant Ability", 0, player);
	private ItemStack weapon;
	int levelEnchanted = 0;
	private static final int ON_HIT_EXP = 10;
	private static final int ON_KILL_EXP = 50;
	public static final int PER_LEVEL_EXP = 100;

	public int totalLevels = 0; // testing
	public int totalExp = 0; // testing

	public EnchantTableClass(GameInstance instance, Player player) {
		super(instance, player);
		createArmor(
				null,
				"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMTc2MmExNWIwNDY5MmEyZTRiM2ZiMzY2M2JkNGI3ODQzNGRjZTE3MzJiOGViMWM3YTlmN2MwZmJmNmYifX19",
				"120021",
				6,
				"EnchantmentTable"
		);

		updateExpBar();
	}

	@Override
	public ClassType getType() {
		return ClassType.EnchantTable;
	}

	@Override
	public void setArmor(EntityEquipment playerEquip) {
		setArmorNew(playerEquip);
	}

	@Override
	public void setNameTag() {

	}

	@Override
	public void setItems(Inventory playerInv) {
		// Weapon
		ItemStack weapon = ItemHelper.create(Material.WOOD_SWORD, ChatColorHelper.color("&dNot so great of a Sword"));
		ItemHelper.setUnbreakable(weapon);

		this.weapon = weapon;

		// Enchant Ability
		ItemStack enchantItem = ItemHelper.create(Material.ENCHANTMENT_TABLE, ChatColorHelper.color("&dEnchant Weapon &7(Right Click)"),
				ChatColorHelper.color("&7Right click to enchant your sword"),
				ChatColorHelper.color("&7Get level by getting kills"));

		// Settings Items
		playerInv.setItem(0, weapon);
		playerInv.setItem(1, enchantItem);

		levelEnchanted = 0;

		player.sendMessage("" + ChatColor.BOLD + "===============================");
		player.sendMessage("" + ChatColor.BOLD + "||");
		player.sendMessage("" + ChatColor.BOLD + "|| " + ChatColor.AQUA + "      Get " + PER_LEVEL_EXP + " exp per level by hitting and killing players");
		player.sendMessage("" + ChatColor.BOLD + "||");
		player.sendMessage("" + ChatColor.BOLD + "|| " + "        " + ChatColor.YELLOW + ChatColor.BOLD + ChatColor.UNDERLINE + "  Enchantments:");
		player.sendMessage("" + ChatColor.BOLD + "||");
		player.sendMessage("" + ChatColor.BOLD + "|| " + "   " + ChatColor.YELLOW + "  1 Level: Sharpness 1");
		player.sendMessage("" + ChatColor.BOLD + "|| " + "   " + ChatColor.YELLOW + "  2 Levels: Sharpness 1 & Knockback 1");
		player.sendMessage("" + ChatColor.BOLD + "|| " + "   " + ChatColor.YELLOW + "  3 Levels: Sharpness 1 & Knockback 2");
		player.sendMessage("" + ChatColor.BOLD + "|| " + "   " + ChatColor.YELLOW + "  5 Levels: Sharpness 1 & Knockback 1 & Fire Aspect 1");
		player.sendMessage("" + ChatColor.BOLD + "|| " + "   " + ChatColor.YELLOW + "  8 Levels: Sharpness 2 & Knockback 1 & Fire Aspect 1");
		player.sendMessage("" + ChatColor.BOLD + "||");
		player.sendMessage("" + ChatColor.BOLD + "||");
		player.sendMessage("" + ChatColor.BOLD + "===============================");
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

		if (!(damageeLivingEntity instanceof Player)) return;
		addExp(ON_HIT_EXP);
	}

	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getItem();
		BaseClass bc = instance.classes.get(player);
		Inventory inventory = player.getInventory();

		// Enchant Ability
		if (item != null && item.getType() == Material.ENCHANTMENT_TABLE
				&& (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)) {

			// Checks if player has experience
			if (totalLevels == 0) {
				enchantAbility.sendCustomMessage("&c&l(!) &rYou do not have enough levels to enchant");
				// 1 Level
			} else if (totalLevels == 1) {
				if (levelEnchanted == 1) {
					enchantAbility.sendCustomMessage("&a&l(!) &rYou already have that enchantment");
					return;
				} else {
					weapon.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 1);
					enchantAbility.sendCustomMessage("&a&l(!) &rWeapon enchanted with &c&lSharpness 1");

					subtractExp(1 * PER_LEVEL_EXP);
					levelEnchanted = 1;
				}
				// 2 Levels
			} else if (totalLevels == 2) {
				if (levelEnchanted == 2) {
					enchantAbility.sendCustomMessage("&a&l(!) &rYou already have that enchantment");
					return;
				} else {
					weapon.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 1);
					weapon.addUnsafeEnchantment(Enchantment.KNOCKBACK, 1);
					enchantAbility.sendCustomMessage("&a&l(!) &rWeapon enchanted with &c&lSharpness 1");
					enchantAbility.sendCustomMessage("&a&l(!) &rWeapon enchanted with &b&lKnockback 1");

					subtractExp(2 * PER_LEVEL_EXP);
					levelEnchanted = 2;
				}

				// 3 and 4 Levels
			} else if (totalLevels == 3 || totalLevels == 4) {
				if (levelEnchanted == 3) {
					enchantAbility.sendCustomMessage("&a&l(!) &rYou already have that enchantment");
					return;
				} else {
					weapon.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 1);
					weapon.addUnsafeEnchantment(Enchantment.KNOCKBACK, 2);
					enchantAbility.sendCustomMessage("&a&l(!) &rWeapon enchanted with &c&lSharpness 1");
					enchantAbility.sendCustomMessage("&a&l(!) &rWeapon enchanted with &b&lKnockback 2");

					subtractExp(3 * PER_LEVEL_EXP);
					levelEnchanted = 3;
				}

				// 5, 6 and 7 Levels
			} else if (totalLevels == 5 || totalLevels == 6 || totalLevels == 7) {
				if (levelEnchanted == 5) {
					enchantAbility.sendCustomMessage("&a&l(!) &rYou already have that enchantment");
					return;
				} else {
					weapon.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 1);
					weapon.addUnsafeEnchantment(Enchantment.KNOCKBACK, 1);
					weapon.addUnsafeEnchantment(Enchantment.FIRE_ASPECT, 1);
					enchantAbility.sendCustomMessage("&a&l(!) &rWeapon enchanted with &c&lSharpness 1");
					enchantAbility.sendCustomMessage("&a&l(!) &rWeapon enchanted with &b&lKnockback 1");
					enchantAbility.sendCustomMessage("&a&l(!) &rWeapon enchanted with &6&lFire Aspect 1");

					subtractExp(5 * PER_LEVEL_EXP);
					levelEnchanted = 5;
				}

			} else {
				if (levelEnchanted == 8) {
					enchantAbility.sendCustomMessage("&a&l(!) &rYou already have that enchantment");
					return;
				} else {
					weapon.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 2);
					weapon.addUnsafeEnchantment(Enchantment.KNOCKBACK, 1);
					weapon.addUnsafeEnchantment(Enchantment.FIRE_ASPECT, 1);
					enchantAbility.sendCustomMessage("&a&l(!) &rWeapon enchanted with &c&lSharpness 2");
					enchantAbility.sendCustomMessage("&a&l(!) &rWeapon enchanted with &b&lKnockback 1");
					enchantAbility.sendCustomMessage("&a&l(!) &rWeapon enchanted with &6&lFire Aspect 1");

					subtractExp(8 * PER_LEVEL_EXP);
					levelEnchanted = 8;
				}
			}
			// Changing sword display name
			weapon.getItemMeta().setDisplayName(ChatColorHelper.color("&dNow that is something"));

			// Setting Weapon
			inventory.setItem(0, weapon);
		}
	}

	@Override
	public void killEvent(Player damagerPlayer) {
		if (instance.classes.containsKey(damagerPlayer) && !checkIfDead(player, instance)) {
			addExp(ON_KILL_EXP);
		}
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

	public int getTotalLevels() {
		return totalLevels;
	}

	@Override
	public ItemStack getAttackWeapon() {
		return weapon;
	}

}
