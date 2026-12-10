package anthony.SuperCraftBrawl.Game.classes.all;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.Ability;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.Game.projectile.FireworkShots;
import anthony.util.ItemHelper;
import anthony.util.SoundManager;
import org.bukkit.Color;
import org.bukkit.Effect;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Random;

public class WitherSkeletonClass extends BaseClass {

	private static final int BOW_SLOT = 1;
	private static final int ARROW_SLOT = 35;

	/** What the Nether Star and the bow both apply on a hit. */
	private static final PotionEffect WITHER = new PotionEffect(PotionEffectType.WITHER, 5 * 20, 0, true);

	// Bow
	private static final int BOW_COOLDOWN_SECONDS = 9;
	/** How often the bar of the bow, which shows the cooldown, is updated. */
	private static final int BOW_BAR_UPDATE_TICKS = 5;
	private static final PotionEffect BOW_SLOWNESS = new PotionEffect(PotionEffectType.SLOW, 10 * 20, 0);
	private static final int RARE_SHOT_CHANCE_PERCENT = 10;
	/** What hitting a player directly does, before the explosion on top of it. */
	private static final double ARROW_DAMAGE = 9.0;
	/** The rare (red) shot does double the damage of a normal one, the arrow and the explosion both. */
	private static final double RARE_DAMAGE_MULTIPLIER = 2;
	/** The explosion where a shot lands, also on the player it hit. */
	private static final double BLAST_DAMAGE = 8.0;

	/** The colors of the creeper face that shows which shot it was. */
	private enum Shot {
		NORMAL(Color.GREEN, Color.LIME),
		RARE(Color.RED, Color.MAROON);

		private final Color color;
		private final Color fade;

		Shot(Color color, Color fade) {
			this.color = color;
			this.fade = fade;
		}
	}

	private final ItemStack weapon;
	private final ItemStack bow;
	private final Ability bowAbility = new Ability("&8&lBow", BOW_COOLDOWN_SECONDS, player);
	private final Random random = new Random();
	/** The bow shoots a firework instead of an arrow, see FireworkShots. */
	private final FireworkShots shots;

	public WitherSkeletonClass(GameInstance instance, Player player) {
		super(instance, player);
		createArmor(
				null,
				"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZjVlYzk2NDY0NWE4ZWZhYzc2YmUyZjE2MGQ3Yzk5NTYzNjJmMzJiNjUxNzM5MGM1OWMzMDg1MDM0ZjA1MGNmZiJ9fX0=",
				"363636",
				6,
				"WitherSkeleton"
		);

		// Weapon
		weapon = ItemHelper.setDetails(
				new ItemStack(Material.NETHER_STAR),
				"&8&lNether Star",
				"",
				"&7Apply &8&oWither &e" + (WITHER.getAmplifier() + 1) + " &7for &e" + WITHER.getDuration() / 20 + "s"
		);
		weapon.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 1);
		weapon.addUnsafeEnchantment(Enchantment.KNOCKBACK, 1);

		// Bow
		bow = ItemHelper.setDetails(
				new ItemStack(Material.BOW),
				bowAbility.getAbilityNameRightClickMessage(),
				"&7Apply &8&oWither &e" + (WITHER.getAmplifier() + 1) + " &7for &e" + WITHER.getDuration() / 20 + "s",
				"",
				"&7Shoots a big explosive",
				"&7Has a &e" + RARE_SHOT_CHANCE_PERCENT + "% &7chance of doing double damage",
				"",
				"&7Shooting gives you &3&oSlowness&r &e" + (BOW_SLOWNESS.getAmplifier() + 1) + " &7for &e"
						+ BOW_SLOWNESS.getDuration() / 20 + "s"
		);
		bow.addUnsafeEnchantment(Enchantment.DURABILITY, 1000);
		bow.addUnsafeEnchantment(Enchantment.ARROW_INFINITE, 1);
		ItemHelper.setHideFlags(bow, true);

		shots = new FireworkShots(this, instance, player, creeperEffect(Shot.NORMAL), new FireworkShots.Impact() {
			@Override
			public void onPlayerHit(Player target, double multiplier) {
				hitBy(target, multiplier);
			}

			@Override
			public void onGround(Location at, double multiplier) {
				blast(at, multiplier);
			}
		});
	}

	@Override
	public void setItems(Inventory playerInv) {
		bowAbility.getCooldownInstance().reset();
		shots.clear();

		playerInv.setItem(0, weapon);
		playerInv.setItem(BOW_SLOT, bow);
		playerInv.setItem(ARROW_SLOT, new ItemStack(Material.ARROW));
	}

	@Override
	public void tick(int gameTicks) {
		shots.tick();
		if (!isPlayerAlive()) return;

		bowAbility.updateActionBar(player, this);
		if (gameTicks % BOW_BAR_UPDATE_TICKS == 0) updateBowBar();
	}

	/**
	 * The durability bar of the bow is the cooldown: empty when the arrow was just shot, full when it's ready. The bar
	 * is changed on the bow itself, without giving the player a new item, like the Instagib drop does with its hoe.
	 * But any change of the item in hand makes the client drop a bow that is being drawn, so while it is drawn the bar
	 * waits, which lets the player draw it before the cooldown is over.
	 */
	private void updateBowBar() {
		ItemStack current = player.getInventory().getItem(BOW_SLOT);
		if (current == null || current.getType() != Material.BOW) return;
		if (isDrawingBow()) return;

		double remaining = bowAbility.getCooldownInstance().getRemainingCooldownMillis() / (BOW_COOLDOWN_SECONDS * 1000.0);
		short durability = (short) Math.round(Material.BOW.getMaxDurability() * remaining);
		if (current.getDurability() != durability) current.setDurability(durability); // No change, nothing sent
	}

	/** Whether the player is using the item in hand, which for the bow means they are drawing it (v1_8_R3's isUsingItem). */
	private boolean isDrawingBow() {
		return ((CraftPlayer) player).getHandle().bS();
	}

	/**
	 * A shot that hits a player does the damage of the arrow and then the explosion on top of it, the explosion
	 * reaching the player hit as well. A red shot does double of both. Creeper face firework from where they were hit.
	 */
	private void hitBy(Player target, double multiplier) {
		Shot shot = multiplier > 1 ? Shot.RARE : Shot.NORMAL;

		// Where they were hit, since a hit that eliminates them can move them
		Location hitAt = target.getLocation();

		target.damage(ARROW_DAMAGE * multiplier, player);
		target.addPotionEffect(WITHER);
		blast(hitAt, multiplier);
		showShot(hitAt, shot);
	}

	/** A shot that lands: the explosion, and the damage and the Wither for everyone close. No firework. */
	private void blast(Location at, double multiplier) {
		shots.explosionEffect(at);

		for (Player hit : shots.playersNear(at)) {
			if (shots.isTeammate(hit)) continue;

			// Right after the arrow's damage the same hit would be ignored if it is not bigger, so the explosion counts as its own
			// The Wither goes on first and is forced, so nothing in the damage handling can leave it off
			hit.addPotionEffect(WITHER, true);
			hit.setNoDamageTicks(0);
			hit.damage(BLAST_DAMAGE * multiplier, player);
		}
	}

	@Override
	public void projectileLaunch(ProjectileLaunchEvent event) {
		if (!(event.getEntity() instanceof Arrow)) return;

		// The arrow never flies: the bow shoots a firework instead
		event.setCancelled(true);
		if (!bowAbility.isReady()) return;

		bowAbility.use();
		SoundManager.playSoundToAll(player, Sound.WITHER_SHOOT, 1, 1);
		player.addPotionEffect(BOW_SLOWNESS);
		// Decided when it is shot, so a red shot is double on the ground too
		double multiplier = random.nextInt(100) < RARE_SHOT_CHANCE_PERCENT ? RARE_DAMAGE_MULTIPLIER : 1;
		shots.launch(event.getEntity().getLocation(), event.getEntity().getVelocity(), multiplier);
	}

	@Override
	public void doDamage(EntityDamageByEntityEvent event) {
		if (!(event.getEntity() instanceof Player) || event.getEntity() == player) return;

		if (event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
				&& isPlayerAlive() && weapon.equals(player.getInventory().getItemInHand())) {
			((Player) event.getEntity()).addPotionEffect(WITHER);
		}
	}

	/** A firework with a creeper face goes up from where the arrow hit, the color shows which shot it was. */
	private void showShot(Location location, Shot shot) {
		shots.explosionEffect(location);

		// Power 0 is the shortest flight there is, so it explodes right away, low to the ground
		Firework firework = (Firework) location.getWorld().spawnEntity(location, EntityType.FIREWORK);
		FireworkMeta meta = firework.getFireworkMeta();
		meta.setPower(0);
		meta.addEffect(creeperEffect(shot));
		firework.setFireworkMeta(meta);
	}

	private FireworkEffect creeperEffect(Shot shot) {
		return FireworkEffect.builder()
				.with(FireworkEffect.Type.CREEPER)
				.withColor(shot.color)
				.withFade(shot.fade)
				.trail(true)
				.flicker(false)
				.build();
	}

	@Override
	public ClassType getType() {
		return ClassType.WitherSkeleton;
	}

	@Override
	public ItemStack getAttackWeapon() {
		return weapon;
	}
}
