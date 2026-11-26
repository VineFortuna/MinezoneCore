package anthony.SuperCraftBrawl.Game.classes.all;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.Ability;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.Game.projectile.FireworkShots;
import anthony.util.ChatColorHelper;
import anthony.util.ItemHelper;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class FireworkClass extends BaseClass {

	private static final int ROCKET_POWER = 8;
	private static final double ROCKET_UP_VELOCITY = 1;

	/** The effects a shot of the bow can infect with, and the color of the firework that goes off on the one hit. */
	private enum Infection {
		POISON("&2", new PotionEffect(PotionEffectType.POISON, 5 * 20, 1), Color.GREEN),
		BLINDNESS("&8", new PotionEffect(PotionEffectType.BLINDNESS, 3 * 20, 0), Color.BLACK),
		SLOWNESS("&3", new PotionEffect(PotionEffectType.SLOW, 5 * 20, 2), Color.SILVER),
		WEAKNESS("&7", new PotionEffect(PotionEffectType.WEAKNESS, 5 * 20, 3), Color.GRAY);

		private final String color;
		private final PotionEffect effect;
		private final Color fireworkColor;

		Infection(String color, PotionEffect effect, Color fireworkColor) {
			this.color = color;
			this.effect = effect;
			this.fireworkColor = fireworkColor;
		}
	}

	private final ItemStack bowItem;
	private final ItemStack rocketItem;
	private final ItemStack rocketUsedItem;
	private final Ability bowAbility = new Ability("&c&lBow", 5, player);
	private final Ability rocketAbility = new Ability("&c&lRocket", player);
	private final Random random = new Random();
	/** The bow shoots a firework instead of an arrow, see FireworkShots. */
	private final FireworkShots shots;
	/** The Rocket can only be used once every life. */
	private boolean used = false;

	public FireworkClass(GameInstance instance, Player player) {
		super(instance, player);
		baseVerticalJump = 1.0;
		createArmor(
				null,
				"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMzAyZjQ4ZjM0ZDIyZGVkNzQwNGY3NmU4YTEzMmFmNWQ3OTE5YzhkY2Q1MWRmNmU3YTg1ZGRmYWM4NWFiIn19fQ==",
				"C00000",
				"FFFFFF",
				"C00000",
				6,
				"Firework"
		);

		// Rocket Ability, which is also the weapon
		rocketItem = ItemHelper.setDetails(
				new ItemStack(Material.FIREWORK),
				rocketAbility.getAbilityNameRightClickMessage(),
				"&7Ride ur firework highhhh!!",
				"",
				"&7You can use this once per life"
		);
		rocketItem.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 3);
		rocketItem.addUnsafeEnchantment(Enchantment.KNOCKBACK, 1);
		ItemHelper.setHideFlags(rocketItem, true);

		// The same rocket without the click message, which replaces it once it is used since it can't be used again
		// until the next life
		rocketUsedItem = rocketItem.clone();
		ItemMeta usedMeta = rocketUsedItem.getItemMeta();
		usedMeta.setDisplayName(ChatColorHelper.color(rocketAbility.getAbilityName()));
		rocketUsedItem.setItemMeta(usedMeta);

		// Bow Ability
		List<String> bowLore = new ArrayList<>();
		bowLore.add("&7Shoot players to apply one of these effects:");
		for (Infection infection : Infection.values()) {
			PotionEffect effect = infection.effect;
			bowLore.add("&7▸ " + infection.color + "&o" + ItemHelper.getPotionEffectName(effect.getType())
					+ " &e" + (effect.getAmplifier() + 1) + " &7for &e" + effect.getDuration() / 20 + "s");
		}

		bowItem = ItemHelper.setDetails(
				new ItemStack(Material.BOW),
				bowAbility.getAbilityNameRightClickMessage(),
				bowLore.toArray(new String[0])
		);
		bowItem.addUnsafeEnchantment(Enchantment.ARROW_INFINITE, 1);
		ItemHelper.setUnbreakable(bowItem);
		ItemHelper.setHideFlags(bowItem, true);

		shots = new FireworkShots(this, instance, player,
				FireworkEffect.builder().withColor(Color.RED).flicker(true).build(), new FireworkShots.Impact() {
			@Override
			public void onPlayerHit(Player target, double damage) {
				hitBy(target, damage);
			}

			@Override
			public void onGround(Location at, double damage) {
				blast(at, damage);
			}
		});
	}

	@Override
	public ClassType getType() {
		return ClassType.Firework;
	}

	@Override
	public void setItems(Inventory playerInv) {
		shots.clear();
		this.used = false; // Reset each life
		bowAbility.getCooldownInstance().reset(); // Reset each life

		playerInv.setItem(0, rocketItem);
		playerInv.setItem(1, bowItem);
		playerInv.setItem(35, new ItemStack(Material.ARROW));
	}

	@Override
	public ItemStack getAttackWeapon() {
		return rocketItem;
	}

	@Override
	public void tick(int gameTicks) {
		shots.tick();
		if (!isPlayerAlive()) return;
		bowAbility.updateActionBar(player, this);
	}

	@Override
	public void projectileLaunch(ProjectileLaunchEvent event) {
		if (!(event.getEntity() instanceof Arrow)) return;

		// The arrow never flies: the bow shoots a firework instead
		event.setCancelled(true);

		if (!bowAbility.isReady()) {
			bowAbility.sendPlayerRemainingCooldownChatMessage();
			return;
		}
		bowAbility.use();
		shots.launch(event.getEntity().getLocation(), event.getEntity().getVelocity(),
				arrowDamage((Arrow) event.getEntity()));
	}

	/** What an arrow shot like this would have done: 2 for every block per tick it flies at, plus a fully drawn bow's extra. */
	private double arrowDamage(Arrow arrow) {
		int damage = (int) Math.ceil(arrow.getVelocity().length() * 2.0);
		if (arrow.isCritical()) damage += random.nextInt(damage / 2 + 2);
		return damage;
	}

	private Infection randomInfection() {
		return Infection.values()[random.nextInt(Infection.values().length)];
	}

	/** The firework hit a player: one of the effects, the damage, and a firework of that effect's color goes up from them. */
	private void hitBy(Player target, double damage) {
		if (shots.isTeammate(target)) return;

		// Where they were hit, since a hit that eliminates them can move them
		Location hitAt = target.getLocation();

		Infection infection = randomInfection();
		target.addPotionEffect(infection.effect);
		target.damage(damage, player);

		Firework firework = (Firework) hitAt.getWorld().spawnEntity(hitAt, EntityType.FIREWORK);
		FireworkMeta meta = firework.getFireworkMeta();
		meta.setPower(0);
		meta.addEffect(FireworkEffect.builder().withColor(infection.fireworkColor).flicker(true).build());
		firework.setFireworkMeta(meta);
	}

	/** It landed: everyone close takes the damage and one of the effects. Just the explosion, no firework. */
	private void blast(Location at, double damage) {
		shots.explosionEffect(at);
		for (Player target : shots.playersNear(at)) {
			if (shots.isTeammate(target)) continue;

			target.addPotionEffect(randomInfection().effect);
			target.damage(damage, player);
		}
	}

	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getItem();
		Action action = event.getAction();

		if (item == null || item.getType() != Material.FIREWORK) return;
		event.setCancelled(true);
		if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

		if (used) {
			rocketAbility.sendCustomMessage("&c&l(!) &rYou already used your Firework ability this life!");
			return;
		}
		used = true;
		player.getInventory().setItem(player.getInventory().getHeldItemSlot(), rocketUsedItem);

		Location rocketLocation = player.getLocation().add(0.5, 1, 0.5);
		Firework firework = (Firework) rocketLocation.getWorld().spawnEntity(rocketLocation, EntityType.FIREWORK);
		FireworkMeta meta = firework.getFireworkMeta();
		meta.setPower(ROCKET_POWER);
		meta.addEffect(FireworkEffect.builder().withColor(Color.RED).flicker(true).build());
		firework.setVelocity(new Vector(0, ROCKET_UP_VELOCITY, 0));
		firework.setFireworkMeta(meta);
		firework.setPassenger(player);

		player.sendMessage(ChatColorHelper.color("&2&l(!) &rFlyyy me to the moon!"));
	}
}
