package anthony.SuperCraftBrawl.Game.classes.all;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.Ability;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.Game.projectile.ItemProjectile;
import anthony.SuperCraftBrawl.Game.projectile.ProjectileOnHit;
import anthony.util.ChatColorHelper;
import anthony.util.ItemHelper;
import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import xyz.xenondevs.particle.ParticleBuilder;
import xyz.xenondevs.particle.ParticleEffect;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class BlazeClass extends BaseClass {

	private int fireballCounter;
	private final ItemStack weapon;
	private final ItemStack fireballItem;
	private final ItemStack armyItem;
	private final Ability riseAbility = new Ability("&6&lRise", 15, player);
	private final Ability fireballAbility = new Ability("&6&lFireball", 5, player);
	private final Ability armyAbility = new Ability("&6&lArmy", player);
	private static final double ARMY_ABILITY_DURATION = 25;
	private static final int FIREBALL_AMOUNT = 10;
	/** Rise: the blaze powders fly this many ticks after the launch, when the player is already up in the air. */
	private static final long RISE_POWDER_DELAY_TICKS = 6;
	/** The gap between neighbouring blaze powders of the H, in blocks. */
	private static final double H_SPACING = 0.7;
	private static final double RISE_POWDER_SPEED = 0.9;
	/** A blaze powder that hasn't hit anything is gone after this many ticks. */
	private static final int RISE_POWDER_LIFETIME_TICKS = 60;
	private static final double RISE_POWDER_DAMAGE = 5.0;
	private static final int RISE_POWDER_FIRE_TICKS = 100;
	/** A powder that went less than this part of its speed in a tick has hit a block. */
	private static final double RISE_POWDER_BLOCK_HIT_FRACTION = 0.5;
	/** A flame is drawn behind each powder this often (every 3rd tick), more would be too many with seven of them. */
	private static final int RISE_POWDER_TRAIL_INTERVAL_TICKS = 3;
	/** The H as (column, row) cells: two bars with the crossbar's middle between them. Row 1 is the top. */
	private static final int[][] H_CELLS = {
			{-1, 1}, {1, 1},
			{-1, 0}, {0, 0}, {1, 0},
			{-1, -1}, {1, -1}
	};
	/** The blazes of the army that is out, and the task that despawns them. */
	private final List<Blaze> armyBlazes = new ArrayList<>();
	private BukkitTask armyDespawnTask;

	public BlazeClass(GameInstance instance, Player player) {
		super(instance, player);
		createArmor(
				null,
				"e3RleHR1cmVzOntTS0lOOnt1cmw6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZjU5Njk4MmMzZGJhN2Y2NzRjZmI5M2RkMzllMTcxM2E4ZWMxMjk5MDQ3M2FjYmZkODVhMThmZDkwOTE4ZGE0MSJ9fX0=",
				"FC9513",
				"FCAA00",
				"FCBF00",
				6,
				"Blaze"
		);

		// Weapon
		weapon = ItemHelper.setDetails(
				new ItemStack(Material.BLAZE_ROD),
				riseAbility.getAbilityNameRightClickMessage(),
				"",
				"&7Launch fireballs and send yourself up"
		);
		weapon.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 1);
		weapon.addUnsafeEnchantment(Enchantment.KNOCKBACK, 1);
		weapon.addUnsafeEnchantment(Enchantment.FIRE_ASPECT, 1);

		// Fireball Launcher Ability
		fireballItem = ItemHelper.setDetails(
				new ItemStack(Material.BOW),
				fireballAbility.getAbilityName() + " Shooter &7(Right Click)",
				"&7Shoot up to &e" + FIREBALL_AMOUNT + " &7fireballs before recharging",
				"&7Fireballs do damage and set fire",
				"",
				"&7Left Click or drop the bow to reload,",
				"&7all &e" + FIREBALL_AMOUNT + " &7fireballs come back after &e"
						+ ItemHelper.formatDouble(fireballAbility.getCooldownDurationSeconds()) + "s",
				"&7You can't shoot while reloading",
				"",
				"&7You can spam this ability"
		);
		fireballItem.addUnsafeEnchantment(Enchantment.ARROW_INFINITE, 1);
		ItemHelper.setUnbreakable(fireballItem);
		ItemHelper.setHideFlags(fireballItem, true);

		// Army Ability
		String durationDisplay = ItemHelper.formatDouble(ARMY_ABILITY_DURATION);

		armyItem = ItemHelper.setDetails(
				new ItemStack(Material.MOB_SPAWNER),
				armyAbility.getAbilityNameRightClickMessage(),
				"&7Summon 3 Blazes to help you fight",
				"",
				"&7Duration: &a" + durationDisplay + "&as"
		);
		ItemHelper.setHideFlags(armyItem, true);
	}

	@Override
	public void setItems(Inventory playerInv) {
		riseAbility.getCooldownInstance().reset();
		fireballAbility.getCooldownInstance().reset();
		fireballCounter = FIREBALL_AMOUNT;
		playerInv.setItem(0, weapon);
		playerInv.setItem(1, fireballItem);
		playerInv.setItem(2, armyItem);
		playerInv.setItem(35, new ItemStack(Material.ARROW));
	}

	@Override
	public void tick(int gameTicks) {
		if (!isPlayerAlive()) return;

		// Fireball Launcher Ability Message
		String fireballMessage;
		if (!fireballAbility.isReady()) {
			int remainingTime = (int) (fireballAbility.getCooldownInstance().getRemainingCooldownSeconds() + 1);
			fireballMessage = ChatColorHelper.color(fireballAbility.getAbilityName() + "s &rregenerate in &e" + remainingTime + "s");
		} else {
			if (fireballCounter == 0) return;
			String plural =  fireballCounter > 1 ? "s" : "";
			fireballMessage = ChatColorHelper.color("&e" + fireballCounter + " &rmore " + fireballAbility.getAbilityName() + plural);
		}

		// Rise Ability Message
		String riseMessage;
		if (!riseAbility.isReady()) {
			int remainingTime = (int) riseAbility.getCooldownInstance().getRemainingCooldownSeconds();
			riseMessage = ChatColorHelper.color(riseAbility.getAbilityName() + " &rregenerates in &e" + (remainingTime + 1) + "s");
		} else {
			riseMessage = ChatColorHelper.color("&rYou can use " + riseAbility.getAbilityName());
		}

		String wholeMessage = riseMessage + ChatColor.DARK_GRAY + " ┃ " + fireballMessage;
		getActionBarManager().setActionBar(player, "blaze.cooldown", wholeMessage, 2);

	}

	@Override
	public void projectileLaunch(ProjectileLaunchEvent event) {
		if (event.getEntityType() == EntityType.ARROW) {
			event.setCancelled(true);

			if (instance.getGameManager().spawnProt.containsKey(player)) return;
			if (!fireballAbility.isReady()) return;

			SmallFireball fireball = player.launchProjectile(SmallFireball.class);
			fireball.setIsIncendiary(false);
			fireballCounter--;
			if (fireballCounter == 0) {
				fireballAbility.use();
				fireballCounter = FIREBALL_AMOUNT;
			}
		}
	}

	@SuppressWarnings("deprecation")
	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getItem();
		Action action = event.getAction();

		if (item == null) return;
		if (player.getGameMode() == GameMode.SPECTATOR) return;

		// Punching with the bow reloads the fireballs, see reload
		if ((action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK) && item.isSimilar(fireballItem)) {
			reload();
			return;
		}

		if (action == Action.RIGHT_CLICK_BLOCK || action == Action.RIGHT_CLICK_AIR) {
			// Fireball Ability
			if (item.equals(weapon)) {
				if (!riseAbility.isReady()) return;

				useRiseAbility();
				riseAbility.use();
			}

			if (item.equals(armyItem)) useArmyAbility();
		}
	}

	/**
	 * Dropping the bow reloads too. The drop itself is cancelled by the game, but while this runs the dropped item is
	 * already out of the inventory, so a bow that isn't in it anymore is the one being dropped.
	 */
	@Override
	public void onItemDropped() {
		super.onItemDropped();
		if (!isPlayerAlive()) return;
		if (!player.getInventory().contains(Material.BOW)) reload();
	}

	/**
	 * All the fireballs come back, but only after the same wait as when they run out, and the bow can't shoot until then.
	 * With all of them left there is nothing to reload.
	 */
	private void reload() {
		if (!isPlayerAlive()) return;
		if (instance.getGameManager().spawnProt.containsKey(player)) return;

		if (!fireballAbility.isReady()) {
			player.sendMessage(ChatColorHelper.color("&c&l(!) &fYour fireballs are already reloading!"));
			return;
		}
		if (fireballCounter >= FIREBALL_AMOUNT) {
			player.sendMessage(ChatColorHelper.color("&c&l(!) &fYour fireballs are already fully charged!"));
			return;
		}

		fireballAbility.use();
		fireballCounter = FIREBALL_AMOUNT;
	}

	/** The player is launched first, and the H of blaze powders flies a moment later, from up in the air. */
	private void useRiseAbility() {
		launchPlayerUp();
		instance.trackClassTask(Bukkit.getScheduler().runTaskLater(instance.getGameManager().getMain(), () -> {
			if (!isPlayerAlive()) return;
			launchHPowders();
			playBlazeEffect();
		}, RISE_POWDER_DELAY_TICKS));
	}

	private void launchPlayerUp() {
		player.setVelocity(new Vector(0, 1.6, 0).multiply(1.0D));
	}

	/**
	 * Seven blaze powders in the shape of an H, in the plane across where the player is looking, all flying the way
	 * they look at this moment. They are the game's item projectiles (the Wizard's fireballs are the same), so they hit
	 * players and stop at blocks like every other projectile.
	 */
	private void launchHPowders() {
		Location eye = player.getEyeLocation();
		Vector forward = eye.getDirection().normalize();
		// Across the view, level with the ground, so the H stays upright however they are looking up or down
		double yaw = Math.toRadians(eye.getYaw());
		Vector right = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw));
		Vector up = right.clone().crossProduct(forward).normalize();
		Vector origin = eye.toVector().add(forward.clone().multiply(1.0));
		Vector velocity = forward.clone().multiply(RISE_POWDER_SPEED);

		for (int[] cell : H_CELLS) {
			Vector position = origin.clone()
					.add(right.clone().multiply(cell[0] * H_SPACING))
					.add(up.clone().multiply(cell[1] * H_SPACING));
			Location from = new Location(player.getWorld(), position.getX(), position.getY(), position.getZ());

			ItemProjectile powder = new ItemProjectile(instance, player, new ProjectileOnHit() {
				@SuppressWarnings("deprecation")
				@Override
				public void onHit(Player hit) {
					Location hitLoc = this.getBaseProj().getEntity().getLocation();
					if (hit != null && hit.getGameMode() != GameMode.SPECTATOR && hit != player
							&& (instance.duosMap == null || !instance.team.get(hit).equals(instance.team.get(player)))) {
						EntityDamageEvent damageEvent = new EntityDamageEvent(hit, DamageCause.PROJECTILE, RISE_POWDER_DAMAGE);
						instance.getGameManager().getMain().getServer().getPluginManager().callEvent(damageEvent);
						hit.damage(RISE_POWDER_DAMAGE, player);
						hit.setFireTicks(RISE_POWDER_FIRE_TICKS);
					}
					for (Player gamePlayer : instance.players) {
						gamePlayer.playEffect(hitLoc, Effect.MOBSPAWNER_FLAMES, 1);
					}
				}
			}, new ItemStack(Material.BLAZE_POWDER), RISE_POWDER_LIFETIME_TICKS);

			instance.getGameManager().getProjManager().shootProjectile(powder, from, velocity.clone());
			// Only for looks: a burning item is drawn with flames around it. It lasts as long as the powder flies
			// (it takes a little fire damage each second, far from what an item can take)
			if (powder.getEntity() != null) powder.getEntity().setFireTicks(RISE_POWDER_LIFETIME_TICKS + 20);
			keepFlyingStraight(powder, velocity);
		}
	}

	/** The powder would fall, so its velocity is set again every tick until it hits something or its time is up. */
	private void keepFlyingStraight(final ItemProjectile projectile, final Vector velocity) {
		instance.trackClassTask(new BukkitRunnable() {
			private int ticks = 0;
			private Location previous;

			@Override
			public void run() {
				if (projectile.getEntity() == null || !projectile.getEntity().isValid() || projectile.getEntity().isDead()) {
					cancel();
					return;
				}

				if (++ticks > RISE_POWDER_LIFETIME_TICKS) {
					projectile.getEntity().remove();
					cancel();
					return;
				}

				// It has hit a block when it is on the ground or went a lot less far than it should have this tick. The
				// projectiles notice a block by the velocity dropping to nothing, which setting it again every tick
				// would hide: the powder would slide along the floor, into a player, and hit them from there. So the
				// velocity is taken away instead, and the projectile ends where it hit
				Location now = projectile.getEntity().getLocation();
				if (previous != null && previous.getWorld() == now.getWorld()
						&& (projectile.getEntity().isOnGround()
						|| previous.distance(now) < velocity.length() * RISE_POWDER_BLOCK_HIT_FRACTION)) {
					projectile.getEntity().setVelocity(new Vector(0, 0, 0));
					cancel();
					return;
				}
				previous = now;

				projectile.getEntity().setVelocity(velocity.clone());

				// A light trail of flames behind it: a single one every few ticks, there are seven powders at once
				if (ticks % RISE_POWDER_TRAIL_INTERVAL_TICKS == 0) {
					ParticleBuilder flame = new ParticleBuilder(ParticleEffect.FLAME);
					flame.setLocation(projectile.getEntity().getLocation());
					flame.setOffset(0.05f, 0.05f, 0.05f);
					flame.setSpeed(0.01f);
					flame.setAmount(1);
					flame.display(instance.players);
				}
			}
		}.runTaskTimer(instance.getGameManager().getMain(), 1L, 1L));
	}

	private void playBlazeEffect() {
		for (Player gamePlayer : instance.players) gamePlayer.playEffect(player.getLocation(), Effect.BLAZE_SHOOT, 1);
	}

	private void useArmyAbility() {
		// Spawning Blazes
		Location location = player.getLocation();
		spawnBlazes(location);
		// Removing item
		int slot = player.getInventory().first(armyItem);
		player.getInventory().clear(slot);
		// Playing sound
		player.playSound(player.getLocation(), Sound.FIZZ, 1, 0);
	}

	@SuppressWarnings("deprecation")
	private void spawnBlazes(Location loc) {
		endArmy(false);
		armyAbility.sendCustomMessage("&2&l(!) &rYou spawned your &6&lBlaze Army");

		// Helper method to spawn a Blaze with given location
		Consumer<Location> spawnBlaze = (spawnLoc) -> {
			Blaze blaze = (Blaze) player.getWorld().spawnCreature(spawnLoc, EntityType.BLAZE);
			blaze.setCustomName(ChatColor.RED + player.getName() + "'s " + ChatColor.YELLOW + "Blaze Army");
			blaze.setTarget(instance.getNearestPlayer(player, blaze, 150));
			armyBlazes.add(blaze);
		};

		// Spawn blazes at offsets
		spawnBlaze.accept(new Location(player.getWorld(), loc.getX(), loc.getY(), loc.getZ() + 1));
		spawnBlaze.accept(new Location(player.getWorld(), loc.getX(), loc.getY(), loc.getZ() - 1));
		spawnBlaze.accept(new Location(player.getWorld(), loc.getX() + 1, loc.getY(), loc.getZ()));


		// Remove all blazes after duration
		armyDespawnTask = instance.trackClassTask(Bukkit.getScheduler().runTaskLater(instance.getGameManager().getMain(),
				() -> endArmy(true), (long) (ARMY_ABILITY_DURATION * 20)));
	}

	/**
	 * Removes the blazes and stops the task that would. The player is only told it despawned if it ran
	 * out by itself while they are still playing, not when they died or left meanwhile.
	 */
	private void endArmy(boolean ranOut) {
		if (armyDespawnTask != null) {
			armyDespawnTask.cancel();
			armyDespawnTask = null;
		}

		boolean hadArmy = !armyBlazes.isEmpty();
		for (Blaze blaze : armyBlazes)
			if (blaze != null && !blaze.isDead()) blaze.remove();
		armyBlazes.clear();

		if (ranOut && hadArmy && isPlayerAlive())
			armyAbility.sendCustomMessage("&2&l(!) &rYour &6&lBlaze Army &rdespawned");
	}

	@Override
	public void onDeath(PlayerDeathEvent e) {
		super.onDeath(e);
		endArmy(false);
	}

	@Override
	public void GameEnd() {
		endArmy(false);
	}


	@Override
	public ItemStack getAttackWeapon() {
		return weapon;
	}

	@Override
	public ClassType getType() {
		return ClassType.Blaze;
	}
}