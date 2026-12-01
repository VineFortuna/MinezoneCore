package anthony.SuperCraftBrawl.Game.classes.all;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.GameState;
import anthony.SuperCraftBrawl.Game.classes.Ability;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.util.ItemHelper;
import anthony.util.SoundManager;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.Effect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.Potion;
import org.bukkit.potion.PotionType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

public class CreeperClass extends BaseClass {

	/** Self Explode: the Creeper swells for this long (1.5 seconds), then blows up. */
	private static final int CHARGE_TICKS = 30;
	/** Slowness this strong means they can't walk, and this much Jump Boost (a huge one turns into none at all) can't jump. */
	private static final int CHARGE_SLOWNESS = 6;
	private static final int CHARGE_NO_JUMP = 128;
	/** Back toward where they stood, as a part of the way each tick (the Shulker's levitation does the same). */
	private static final double CHARGE_HOLD_STRENGTH = 0.5;
	/** The blast reaches this far in every direction (a ball, so up and down count the same as sideways). */
	private static final double BLAST_RADIUS = 7.0;
	/** What someone standing right in the Creeper takes: 10 hearts. */
	private static final double BLAST_MAX_DAMAGE = 20.0;
	/**
	 * How fast the damage drops with the distance. 1 would be a straight line, a bit more keeps it higher close by:
	 * about 13 (6.5 hearts) 2 blocks away, 7 (3.5 hearts) 4 blocks away and nothing at the edge. Armor doesn't lower it.
	 */
	private static final double BLAST_FALLOFF = 1.2;
	/** How hard the blast throws someone right next to it (less and less further away). */
	private static final double BLAST_PUSH = 1.3;

	private ItemStack weapon;
	private ItemStack potionItem;
	private ItemStack tntItem;
	private ItemStack suicideItem;
	private ItemStack barrierItem;
	private final Ability potionAbility = new Ability("&a&lDamage Potion", 3, player);
	private final Ability tntAbility = new Ability("&a&lDestructionators", 10, player);
	private final Ability suicideAbility = new Ability("&a&lSelf Explode", 1, player);
	/** They are swelling right now: a right click on the button again cancels it. */
	private boolean charging = false;
	private BukkitTask chargeTask;
	/** The blast is hurting someone right now, see doDamage. */
	private boolean blasting = false;

	public CreeperClass(GameInstance instance, Player player) {
		super(instance, player);
		createArmor(
				null,
				"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMWZmOGY2ZDAwZDViMDczODc1ODRmMTE3YzY2ZDY5OGM5MGM2OWNlZGIwMWE2ZTY5ZGJiMDI3NzFjNzMwMmQxNiJ9fX0=",
				"62E04A",
				6,
				"Creeper"
		);

		initializeItems();
	}

	private void initializeItems() {
		// Weapon
		weapon = ItemHelper.setDetails(
				new ItemStack(Material.SULPHUR),
				"&a&lCreeper Essence"
		);
		weapon.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 2);
		weapon.addUnsafeEnchantment(Enchantment.KNOCKBACK, 1);

		// Potion ability
		potionItem = ItemHelper.setDetails(
				new ItemStack(Material.POTION),
				potionAbility.getAbilityNameRightClickMessage(),
				"",
				"&7Throw a damage potion far away"
		);
		Potion potion = new Potion(PotionType.INSTANT_DAMAGE);
		potion.setSplash(true);
		potion.apply(potionItem);

		// Barrier, shown while the potion is on cooldown
		barrierItem = ItemHelper.setDetails(
				new ItemStack(Material.BARRIER),
				"&c&lOn Cooldown!",
				"",
				"&7A new potion every &e" + ItemHelper.formatDouble(potionAbility.getCooldownDurationSeconds()) + "s"
		);

		// Tnt ability
		tntItem = ItemHelper.setDetails(
				new ItemStack(Material.TNT),
				tntAbility.getAbilityNameRightClickMessage(),
				"&7Spawn TNT at your location"
		);

		// Suicide Ability
		suicideItem = ItemHelper.setDetails(
				new ItemStack(Material.STONE_BUTTON),
				suicideAbility.getAbilityNameRightClickMessage(),
				"",
				"&7Charge up like a real Creeper, unable",
				"&7to move, then explode and die, hurting",
				"&7&oeveryone &7within &a7 &7blocks, more the closer",
				"",
				"&7Right Click again while charging to cancel"
		);
	}

	@Override
	public void setItems(Inventory playerInv) {
		tntAbility.getCooldownInstance().reset();
		playerInv.setItem(0, weapon);
		playerInv.setItem(1, potionItem);
		playerInv.setItem(2, tntItem);
		playerInv.setItem(3, suicideItem);
	}

	@Override
	public void tick(int gameTicks) {
		if (!isPlayerAlive()) return;
		if (instance.state == GameState.ENDED) return;
		tntAbility.updateActionBar(player,this);
	}

	@Override
	public void projectileLaunch(ProjectileLaunchEvent event) {
		Entity entity = event.getEntity();
		if (!(entity instanceof ThrownPotion)) return;
		ThrownPotion potion = (ThrownPotion) entity;
		if (!potion.getItem().isSimilar(potionItem)) return;
		if (!(potion.getShooter() instanceof Player)) return;
		Player shooter = (Player) potion.getShooter();
		potionAbility.use();
		throwPotionFurther(potion);
		setBarrierPotion(shooter);
	}

	private void throwPotionFurther(ThrownPotion potion) {
		Vector velocity = potion.getVelocity();
		potion.setVelocity(velocity.multiply(1.3));
	}

	private void setBarrierPotion(Player shooter) {
		shooter.getInventory().remove(potionItem);
		// Set the barrier after 1 tick (fix I found othewise the barrier won't be set at all)
		Bukkit.getScheduler().runTaskLater(
				instance.getGameManager().getMain(),
				() -> shooter.getInventory().setItem(1, barrierItem),
				1L
		);

		// Set the potion after the cooldown
		Bukkit.getScheduler().runTaskLater(
				instance.getGameManager().getMain(),
				() -> {
					if (!isPlayerAlive()) return;
					if (instance.state == GameState.ENDED) return;

					shooter.getInventory().remove(Material.BARRIER);
					shooter.getInventory().setItem(1, potionItem);
				},
				(long) (potionAbility.getCooldownDurationSeconds() * 20)
		);
	}

	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getPlayer().getItemInHand();
		Action action = event.getAction();

		if (item == null) return;
		if (player.getGameMode() == GameMode.SPECTATOR) return;

		if (action != Action.RIGHT_CLICK_BLOCK && action != Action.RIGHT_CLICK_AIR) return;

		if (item.equals(tntItem)) {
			if (!tntAbility.isReady()) return;
			spawnTnt();
			tntAbility.use();
			return;
		}

		if (item.equals(suicideItem)) {
			// Right click again while it charges: the Creeper calms down
			if (charging) {
				cancelCharge();
				return;
			}
			if (instance.getGameManager().spawnProt.containsKey(player)) return;
			if (!suicideAbility.isReady()) return;
			useSuicideAbility();
			suicideAbility.use();
		}
	}

	private void spawnTnt() {
		TNTPrimed tnt = player.getWorld().spawn(player.getLocation().add(0, 1, 0), TNTPrimed.class);
		tnt.setFuseTicks(40);
		SoundManager.playSoundToAll(player, Sound.FUSE, 1, 1);
	}

	/**
	 * Like a real Creeper: it stops, hisses and swells, flashing white faster and faster, and then blows up.
	 * <p>
	 * It freezes them the way the Shulker's levitation does: they can't walk (Slowness) or jump (Jump Boost), and every
	 * tick they are only pushed back toward the spot they stood at, so whatever their keys try to do is taken back at
	 * once, in the air as well as on the ground. They are never teleported, which would snap their view when they turn
	 * their head. A hit's knockback is turned into the same pull-back (GameManager#onFrozenVelocity), and the double jump
	 * is off (DoubleJumpManager#OnToggleJump).
	 */
	private void useSuicideAbility() {
		charging = true;
		final Location anchor = player.getLocation();
		instance.frozen.put(player.getUniqueId(), anchor);
		player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, CHARGE_TICKS + 10, CHARGE_SLOWNESS, true));
		player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP, CHARGE_TICKS + 10, CHARGE_NO_JUMP, true));
		player.setVelocity(new Vector(0, 0, 0));

		chargeTask = instance.trackClassTask(new BukkitRunnable() {
			private int ticks = 0;
			private int sinceFlash = 0;
			private boolean white = false;

			@Override
			public void run() {
				// Gone, dead meanwhile or the game is over: nothing to explode, like a Creeper killed while it swells
				if (!player.isOnline() || !instance.players.contains(player) || !isPlayerAlive()
						|| instance.state == GameState.ENDED) {
					stopCharging(player.isOnline() && isPlayerAlive());
					cancel();
					return;
				}

				if (ticks >= CHARGE_TICKS) {
					cancel();
					stopCharging(true);
					explodeAndDie();
					return;
				}

				// Stopped right where they were, on the ground or in the air: set again every tick
				player.setVelocity(holdVelocity(anchor, player.getLocation()));

				// The flash: white and back, quicker and quicker, like the Creeper's body swelling
				int period = ticks < 12 ? 5 : ticks < 22 ? 3 : 2;
				if (ticks == 0 || ++sinceFlash >= period) {
					sinceFlash = 0;
					white = !white;
					if (white) showWhiteArmor();
					else loadArmor(player);
				}

				playChargeSounds(ticks);
				ticks++;
			}
		}.runTaskTimer(instance.getGameManager().getMain(), 0L, 1L));
	}

	/** The velocity that takes someone back toward the spot they are held at: nothing when they are on it. */
	public static Vector holdVelocity(Location anchor, Location now) {
		return new Vector(
				(anchor.getX() - now.getX()) * CHARGE_HOLD_STRENGTH,
				(anchor.getY() - now.getY()) * CHARGE_HOLD_STRENGTH,
				(anchor.getZ() - now.getZ()) * CHARGE_HOLD_STRENGTH);
	}

	/** Ends the charge: they can move again, and the class armor is back on unless they are dead. */
	private void stopCharging(boolean restoreArmor) {
		if (!charging) return;
		charging = false;
		chargeTask = null;
		instance.frozen.remove(player.getUniqueId());

		if (!player.isOnline()) return;
		player.removePotionEffect(PotionEffectType.SLOW);
		player.removePotionEffect(PotionEffectType.JUMP);
		// Not onto a new class they switched to, or a dead player: they get their armor when they respawn
		if (restoreArmor && instance.classes.get(player) == this) loadArmor(player);
	}

	/** They died while it charged: the freeze ends right there. */
	@Override
	public void onPlayerDied() {
		if (!charging) return;
		if (chargeTask != null) chargeTask.cancel();
		stopCharging(false);
	}

	/** A second right click: no explosion, the Creeper can move again and nothing happens. */
	private void cancelCharge() {
		if (chargeTask != null) chargeTask.cancel();
		stopCharging(true);
		for (Player gamePlayer : instance.players)
			gamePlayer.playSound(player.getLocation(), Sound.FIZZ, 1, 1);
		suicideAbility.sendCustomMessage("&e&l(!) &rYou calmed down");
	}

	/** The whole body goes white, the head too. */
	private void showWhiteArmor() {
		org.bukkit.inventory.EntityEquipment equipment = player.getEquipment();
		equipment.setHelmet(new ItemStack(Material.WOOL));
		equipment.setChestplate(ItemHelper.createColoredArmor(Material.LEATHER_CHESTPLATE, "FFFFFF"));
		equipment.setLeggings(ItemHelper.createColoredArmor(Material.LEATHER_LEGGINGS, "FFFFFF"));
		equipment.setBoots(ItemHelper.createColoredArmor(Material.LEATHER_BOOTS, "FFFFFF"));
	}

	/** The hiss of a Creeper about to blow, and notes that go up as it gets closer. */
	private void playChargeSounds(int tick) {
		Location loc = player.getLocation();
		float progress = tick / (float) CHARGE_TICKS;

		if (tick % 10 == 0) {
			for (Player gamePlayer : instance.players)
				gamePlayer.playSound(loc, Sound.CREEPER_HISS, 1.2f, 0.6f + progress * 0.8f);
		}
		if (tick % 3 == 0) {
			for (Player gamePlayer : instance.players)
				gamePlayer.playSound(loc, Sound.NOTE_PLING, 0.5f, 0.5f + progress * 1.5f);
		}
	}

	/**
	 * Every class has armor and a Protection enchant, which would take more than half of the blast away, and the damage
	 * numbers of Self Explode are what people should take. So the blast is a hit that armor and enchants don't reduce:
	 * only the damage itself (and the Resistance and absorption of a potion) is left.
	 */
	@Override
	public void doDamage(EntityDamageByEntityEvent event) {
		if (!blasting) return;
		if (event.isApplicable(DamageModifier.ARMOR)) event.setDamage(DamageModifier.ARMOR, 0);
		if (event.isApplicable(DamageModifier.MAGIC)) event.setDamage(DamageModifier.MAGIC, 0);
	}

	/**
	 * The blast: a real explosion that hurts everyone within BLAST_RADIUS, a lot at the center and less and less the
	 * further away they are, and throws them away from it. It breaks no blocks. The Creeper itself is always killed by it.
	 */
	private void explodeAndDie() {
		Location loc = player.getLocation();
		Location center = loc.clone().add(0, 1, 0);

		for (Player gamePlayer : instance.players) {
			gamePlayer.playEffect(center, Effect.EXPLOSION_HUGE, 1);
			gamePlayer.playSound(loc, Sound.EXPLODE, 3, 1);
		}

		for (Player other : new java.util.ArrayList<Player>(instance.players)) {
			if (other == player || !other.isOnline() || other.getWorld() != loc.getWorld()) continue;
			if (other.getGameMode() == GameMode.SPECTATOR) continue;
			if (!instance.classes.containsKey(other) || instance.classes.get(other).getLives() <= 0) continue;
			if (instance.duosMap != null && instance.team.get(other).equals(instance.team.get(player))) continue;

			Location body = other.getLocation().add(0, 1, 0);
			double distance = body.distance(center);
			if (distance > BLAST_RADIUS) continue;

			// 1 right in the Creeper, 0 at the edge
			double strength = Math.pow(1.0 - distance / BLAST_RADIUS, BLAST_FALLOFF);
			double damage = BLAST_MAX_DAMAGE * strength;

			// A hit from a moment ago would otherwise swallow this one. The hit goes through the game's damage handling
			// like every other (spawn protection, teams, deaths), with doDamage taking the armor out of it
			other.setNoDamageTicks(0);
			blasting = true;
			try {
				other.damage(damage, player);
			} finally {
				blasting = false;
			}

			// Thrown away from the blast, up a bit; right in the middle they only go up
			Vector away = body.toVector().subtract(center.toVector());
			away = away.lengthSquared() < 0.0001 ? new Vector(0, 0, 0) : away.normalize();
			if (!instance.classes.get(other).isDead)
				other.setVelocity(away.multiply(BLAST_PUSH * strength).setY(0.4 + 0.4 * strength));
		}

		// Always dead, whatever the blast would have done: this is the game's own death (the one every lethal hit ends
		// in, see GameManager#OnEntityDamage), so no armor, recent hit or protection can save them, and they never die
		// in vanilla. The hit from long ago that would name someone else as the killer is forgotten
		player.setLastDamageCause(null);
		instance.PlayerDeath(player);
	}

	@Override
	public ClassType getType() {
		return ClassType.Creeper;
	}

	@Override
	public ItemStack getAttackWeapon() {
		return weapon;
	}
}
