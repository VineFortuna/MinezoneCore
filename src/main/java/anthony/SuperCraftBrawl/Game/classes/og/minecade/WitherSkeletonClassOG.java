package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.Ability;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.Game.projectile.FireworkShots;
import anthony.util.ItemHelper;
import anthony.util.SoundManager;
import org.bukkit.Color;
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
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * An Eye of Ender (Sharpness I, Knockback I, Fire Aspect I) and a bow that shoots a firework which flies like an arrow (see
 * {@link FireworkShots}). A direct hit does 9.5 hearts of damage in all after armor and protection (the hit, and the blast
 * that goes off where it lands), then the Wither goes on; a firework that lands on the ground blasts everyone close. How hard
 * any of it hits depends on how far the bow was drawn.
 */
public class WitherSkeletonClassOG extends BaseClass {

	private static final int BOW_SLOT = 1;
	private static final int ARROW_SLOT = 35;

	private static final PotionEffect WITHER = new PotionEffect(PotionEffectType.WITHER, 5 * 20, 0, true);

	private static final int BOW_COOLDOWN_SECONDS = 9;
	/** How often the bar of the bow, which shows the cooldown, is updated. */
	private static final int BOW_BAR_UPDATE_TICKS = 5;
	private static final PotionEffect BOW_SLOWNESS = new PotionEffect(PotionEffectType.SLOW, 10 * 20, 0);
	/** What a shot that hits a player directly does to them in all (the hit and the blast), once their armor has had its say: 9.5 hearts. */
	private static final double DIRECT_HIT_TOTAL_DAMAGE = 19.0;
	/** The blast where a shot lands does this to each player close, the same way (to the one it hit too). */
	private static final double BLAST_DAMAGE = 8.0;
	/** So the hit itself does the rest of the total. */
	private static final double DIRECT_HIT_DAMAGE = DIRECT_HIT_TOTAL_DAMAGE - BLAST_DAMAGE;
	/** The speed of an arrow shot from a fully drawn bow: how far the bow was drawn is the speed over this. */
	private static final double FULL_DRAW_SPEED = 3.0;

	private final ItemStack weapon;
	private final ItemStack bow;
	private final Ability bowAbility = new Ability("&8&lBow", BOW_COOLDOWN_SECONDS, player);
	private final FireworkShots shots;

	/** Set while a shot's damage is being dealt, so doDamage can make it exactly this much (see damageExactly). */
	private Player exactTarget;
	private double exactDamage;

	public WitherSkeletonClassOG(GameInstance instance, Player player) {
		super(instance, player);
		createArmor(
				null,
				"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZjVlYzk2NDY0NWE4ZWZhYzc2YmUyZjE2MGQ3Yzk5NTYzNjJmMzJiNjUxNzM5MGM1OWMzMDg1MDM0ZjA1MGNmZiJ9fX0=",
				"363636",
				6,
				"WitherSkeleton"
		);

		weapon = ItemHelper.setDetails(new ItemStack(Material.EYE_OF_ENDER), "&rEye of Ender");
		weapon.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 1);
		weapon.addUnsafeEnchantment(Enchantment.KNOCKBACK, 1);
		weapon.addUnsafeEnchantment(Enchantment.FIRE_ASPECT, 1);

		bow = ItemHelper.setDetails(
				new ItemStack(Material.BOW),
				bowAbility.getAbilityNameRightClickMessage(),
				"&7Shoots a firework for up to &e" + DIRECT_HIT_TOTAL_DAMAGE / 2 + " &7hearts of damage",
				"&7The further the bow is drawn, the harder it hits",
				"&7Then &8&oWither &e" + (WITHER.getAmplifier() + 1) + " &7for &e" + WITHER.getDuration() / 20 + "s",
				"",
				"&7Shooting gives you &3&oSlowness&r &e" + (BOW_SLOWNESS.getAmplifier() + 1) + " &7for &e"
						+ BOW_SLOWNESS.getDuration() / 20 + "s"
		);
		bow.addUnsafeEnchantment(Enchantment.DURABILITY, 1000);
		bow.addUnsafeEnchantment(Enchantment.ARROW_INFINITE, 1);
		ItemHelper.setHideFlags(bow, true);

		shots = new FireworkShots(this, instance, player, creeperEffect(), new FireworkShots.Impact() {
			@Override
			public void onPlayerHit(Player target, double charge) {
				hitBy(target, charge);
			}

			@Override
			public void onGround(Location at, double charge) {
				blast(at, charge);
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

	@Override
	public void GameEnd() {
		shots.clear();
	}

	/**
	 * The durability bar of the bow is the cooldown: empty when the arrow was just shot, full when it's ready. It is changed
	 * on the bow itself, and not while the bow is drawn (a change makes the client drop a bow that is being drawn).
	 */
	private void updateBowBar() {
		ItemStack current = player.getInventory().getItem(BOW_SLOT);
		if (current == null || current.getType() != Material.BOW) return;
		if (((CraftPlayer) player).getHandle().bS()) return; // drawing it

		double remaining = bowAbility.getCooldownInstance().getRemainingCooldownMillis() / (BOW_COOLDOWN_SECONDS * 1000.0);
		short durability = (short) Math.round(Material.BOW.getMaxDurability() * remaining);
		if (current.getDurability() != durability) current.setDurability(durability);
	}

	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getItem();
		boolean rightClick = event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK;
		if (item != null && item.getType() == Material.EYE_OF_ENDER && rightClick) event.setCancelled(true); // no eye thrown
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

		double charge = Math.min(1.0, event.getEntity().getVelocity().length() / FULL_DRAW_SPEED);
		shots.launch(event.getEntity().getLocation(), event.getEntity().getVelocity(), charge);
	}

	/** A direct hit: the hit, then the blast on top of it (9.5 hearts in all), the Wither after, and a creeper face where they were hit. */
	private void hitBy(Player target, double charge) {
		Location hitAt = target.getLocation(); // (a hit that eliminates them can move them)

		damageExactly(target, DIRECT_HIT_DAMAGE * charge);
		blast(hitAt, charge); // reaches the player hit as well, and puts the Wither on everyone it hurts
		showCreeperFace(hitAt);
	}

	/** The explosion, and the damage and then the Wither for everyone close. */
	private void blast(Location at, double charge) {
		shots.explosionEffect(at);

		for (Player hit : shots.playersNear(at)) {
			if (shots.isTeammate(hit)) continue;
			damageExactly(hit, BLAST_DAMAGE * charge);
			hit.addPotionEffect(WITHER, true);
		}
	}

	/**
	 * Hurts them for exactly this much after their armor and protection, which would otherwise take a good part of it:
	 * doDamage sets the armor, resistance and enchantment reductions of this one hit to nothing.
	 */
	private void damageExactly(Player target, double damage) {
		exactTarget = target;
		exactDamage = damage;
		try {
			target.setNoDamageTicks(0); // the blast right after a hit would be ignored otherwise
			target.damage(damage, player);
		} finally {
			exactTarget = null;
		}
	}

	@Override
	public void doDamage(EntityDamageByEntityEvent event) {
		if (event.getEntity() != exactTarget) return;

		event.setDamage(DamageModifier.BASE, exactDamage);
		for (DamageModifier reduction : new DamageModifier[] {DamageModifier.ARMOR, DamageModifier.RESISTANCE, DamageModifier.MAGIC}) {
			if (event.isApplicable(reduction)) event.setDamage(reduction, 0);
		}
	}

	/** A firework with a creeper face goes up from where they were hit. */
	private void showCreeperFace(Location location) {
		Firework firework = (Firework) location.getWorld().spawnEntity(location, EntityType.FIREWORK);
		FireworkMeta meta = firework.getFireworkMeta();
		meta.setPower(0); // the shortest flight there is: it explodes right away, low to the ground
		meta.addEffect(creeperEffect());
		firework.setFireworkMeta(meta);
	}

	private FireworkEffect creeperEffect() {
		return FireworkEffect.builder()
				.with(FireworkEffect.Type.CREEPER)
				.withColor(Color.GREEN)
				.withFade(Color.LIME)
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
