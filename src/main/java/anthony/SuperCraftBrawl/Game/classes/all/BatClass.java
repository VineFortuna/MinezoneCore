package anthony.SuperCraftBrawl.Game.classes.all;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.Ability;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.util.ItemHelper;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Bat;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import xyz.xenondevs.particle.ParticleEffect;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public class BatClass extends BaseClass {

	// Bat Swarm
	private static final double SWARM_COOLDOWN = 10;
	/** Ticks between one bat coming out of the player and the next. */
	private static final int BAT_RELEASE_TICKS = 6;
	private static final int BAT_HITS = 3;
	/** Half a heart. */
	private static final double BAT_HIT_DAMAGE = 1.0;
	private static final int BAT_HIT_INTERVAL_TICKS = 10;
	private static final int BAT_BLINDNESS_TICKS = 4 * 20;
	/** Blocks per tick. */
	private static final double BAT_SPEED = 0.8;
	/** How close to the target's chest a bat has to be to bite. */
	private static final double BAT_BITE_RANGE = 1.6;
	/** A bat that hasn't finished by then gives up, so none is ever left flying around. */
	private static final int BAT_MAX_AGE_TICKS = 15 * 20;

	/** One bat of the swarm: the target it chases, where it is, and what it still has to do. */
	private static final class SwarmBat {
		final Bat entity;
		final UUID targetId;
		final Location position;
		int hitsLeft = BAT_HITS;
		int hitDelay = 0;
		int age = 0;
		double angle;

		SwarmBat(Bat entity, UUID targetId, double angle) {
			this.entity = entity;
			this.targetId = targetId;
			this.position = entity.getLocation();
			this.angle = angle;
		}
	}

	private final ItemStack weapon;
	private final Ability swarmAbility = new Ability("&5&lBat Swarm", SWARM_COOLDOWN, player);
	/** The bats flying right now. */
	private final List<SwarmBat> swarm = new ArrayList<>();
	/** The players a bat still has to come out for, one every BAT_RELEASE_TICKS. */
	private final List<UUID> pendingTargets = new ArrayList<>();
	private BukkitTask swarmTask;
	private int releaseTimer = 0;
	/** True only while a bite is being dealt, so doDamage knows to take the armor out of it. */
	private boolean biting = false;

	public BatClass(GameInstance instance, Player player) {
		super(instance, player);
		baseVerticalJump = 1.6;
		createArmor(
				null,
				"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOWU5OWRlZWY5MTlkYjY2YWMyYmQyOGQ2MzAyNzU2Y2NkNTdjN2Y4YjEyYjlkY2E4ZjQxYzNlMGEwNGFjMWNjIn19fQ==",
				null,
				6,
				"Bat"
		);

		weapon = ItemHelper.setUnbreakable(ItemHelper.addEnchant(ItemHelper.addEnchant(
				ItemHelper.setDetails(new ItemStack(Material.SHEARS),
						swarmAbility.getAbilityNameRightClickMessage(),
						"&7Send a bat out at every enemy that",
						"&7flies to them and attacks",
						"",
						"&7Bites: &a" + BAT_HITS + " &7for &a" + ItemHelper.formatDouble(BAT_HIT_DAMAGE / 2) + " &7hearts each",
						"&7Blindness: &a" + ItemHelper.formatDouble(BAT_BLINDNESS_TICKS / 20.0) + "&as &7on every bite",
						"&7Cooldown: &a" + ItemHelper.formatDouble(SWARM_COOLDOWN) + "&as"),
				Enchantment.DAMAGE_ALL, 3),
				Enchantment.KNOCKBACK, 1));
	}

	@Override
	public void setArmor(EntityEquipment playerEquip) {
		setArmorNew(playerEquip);
	}

	@Override
	public void setItems(Inventory playerInv) {
		clearSwarm();
		swarmAbility.getCooldownInstance().reset(); // Every life starts with it ready
		playerInv.setItem(0, this.getAttackWeapon());
		player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 999999999, 1, false, false));
		player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 999999999, 1, false, false));
		player.addPotionEffect(new PotionEffect(PotionEffectType.DAMAGE_RESISTANCE, 999999999, 0, false, false));
	}

	/*
	* This function runs every tick during the game to check if they don't have speed,
	* invisibility, or resistance. If not, gets re-applied. Some causes that make it
	* reset are pressure plates with effects
	 */
	@SuppressWarnings("unlikely-arg-type")
	@Override
	public void tick(int gameTicks) {
		if (!(player.getActivePotionEffects().contains(PotionEffectType.SPEED)))
			player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 999999999, 1, false, false));
		else if (!(player.getActivePotionEffects().contains(PotionEffectType.INVISIBILITY)))
			player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 999999999, 1, false, false));
		else if (!(player.getActivePotionEffects().contains(PotionEffectType.DAMAGE_RESISTANCE)))
			player.addPotionEffect(new PotionEffect(PotionEffectType.DAMAGE_RESISTANCE, 999999999, 0, false, false));

		if (isPlayerAlive()) swarmAbility.updateActionBar(player, this);
	}

	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getItem();
		Action action = event.getAction();

		if (item == null || player.getGameMode() == GameMode.SPECTATOR) return;
		if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
		if (!item.isSimilar(weapon)) return;

		useSwarmAbility();
	}

	// -----------------------------------------------------------------------
	//  Bat Swarm
	// -----------------------------------------------------------------------

	private void useSwarmAbility() {
		if (!swarmAbility.isReady()) {
			swarmAbility.sendPlayerRemainingCooldownChatMessage();
			return;
		}
		if (instance.getGameManager().spawnProt.containsKey(player)) return;

		// The nearest one gets the first bat
		List<Player> targets = new ArrayList<>();
		for (Player other : instance.players)
			if (isEnemy(other)) targets.add(other);
		if (targets.isEmpty()) {
			swarmAbility.sendCustomMessage("&c&l(!) &rNo players to send the bats at");
			return;
		}
		targets.sort((a, b) -> Double.compare(a.getLocation().distanceSquared(player.getLocation()),
				b.getLocation().distanceSquared(player.getLocation())));

		swarmAbility.use();
		for (Player target : targets) pendingTargets.add(target.getUniqueId());
		releaseTimer = 0; // The first bat comes out right away

		if (swarmTask == null) {
			swarmTask = instance.trackClassTask(Bukkit.getScheduler().runTaskTimer(
					instance.getGameManager().getMain(), this::swarmTick, 0, 1));
		}
	}

	/** Someone still playing in this game, who is not the Bat itself or on its duos team. */
	private boolean isEnemy(Player other) {
		return other != player
				&& instance.players.contains(other)
				&& other.isOnline()
				&& other.getWorld().equals(player.getWorld())
				&& !checkIfDead(other, instance)
				&& (instance.duosMap == null || !instance.team.get(other).equals(instance.team.get(player)));
	}

	/** Lets the next bat out when it is time, and moves and bites with the ones that are out. */
	private void swarmTick() {
		if (!isPlayerAlive()) {
			clearSwarm();
			return;
		}

		if (!pendingTargets.isEmpty() && releaseTimer-- <= 0) {
			releaseTimer = BAT_RELEASE_TICKS - 1;
			releaseBat(pendingTargets.remove(0));
		}

		for (Iterator<SwarmBat> it = swarm.iterator(); it.hasNext(); ) {
			SwarmBat bat = it.next();
			if (!updateBat(bat)) {
				removeBat(bat);
				it.remove();
			}
		}

		if (pendingTargets.isEmpty() && swarm.isEmpty()) stopSwarmTask();
	}

	private void releaseBat(UUID targetId) {
		Player target = Bukkit.getPlayer(targetId);
		if (target == null || !isEnemy(target)) return;

		Location start = player.getEyeLocation().add(player.getLocation().getDirection().multiply(0.5));
		Bat entity = start.getWorld().spawn(start, Bat.class);
		entity.setAwake(true);
		entity.setRemoveWhenFarAway(false);
		swarm.add(new SwarmBat(entity, targetId, Math.random() * Math.PI * 2));
		player.getWorld().playSound(start, Sound.BAT_TAKEOFF, 1f, 1f);
	}

	/** One tick of one bat. Returns false when it is done: out of bites, killed, or its target is gone. */
	private boolean updateBat(SwarmBat bat) {
		Player target = Bukkit.getPlayer(bat.targetId);
		if (bat.entity.isDead() || !bat.entity.isValid() || bat.age++ > BAT_MAX_AGE_TICKS
				|| target == null || !isEnemy(target) || bat.hitsLeft <= 0) return false;

		// It circles around the chest of its target, a little up and down, so it flutters instead of floating still
		bat.angle += 0.45;
		Location chest = target.getLocation().add(0, 1.0, 0);
		Vector desired = chest.toVector().add(new Vector(Math.cos(bat.angle) * 0.9, Math.sin(bat.angle * 2) * 0.3, Math.sin(bat.angle) * 0.9));

		Vector step = desired.clone().subtract(bat.position.toVector());
		double distance = step.length();
		if (distance > BAT_SPEED) step.multiply(BAT_SPEED / distance);
		Location next = bat.position.clone().add(step);
		if (next.getBlock().getType().isSolid()) {
			// A wall in the way: up and over it
			next = bat.position.clone().add(0, 0.6, 0);
			if (next.getBlock().getType().isSolid()) next = bat.position;
		}
		if (step.lengthSquared() > 1.0E-6) next.setDirection(step);
		bat.position.setX(next.getX());
		bat.position.setY(next.getY());
		bat.position.setZ(next.getZ());
		bat.position.setYaw(next.getYaw());
		bat.position.setPitch(next.getPitch());
		// Its own flying is overwritten every tick, the bat only goes where it is sent
		bat.entity.setAwake(true);
		bat.entity.teleport(bat.position);

		if (bat.hitDelay > 0) bat.hitDelay--;
		if (bat.hitDelay <= 0 && bat.position.distanceSquared(chest) <= BAT_BITE_RANGE * BAT_BITE_RANGE) {
			bite(target);
			bat.hitsLeft--;
			bat.hitDelay = BAT_HIT_INTERVAL_TICKS;
		}
		return bat.hitsLeft > 0;
	}

	/** Half a heart (the armor doesn't take any of it) and Blindness. Not through spawn protection or invincibility. */
	private void bite(Player target) {
		BaseClass targetClass = instance.classes.get(target);
		if (targetClass == null || targetClass.isDead || targetClass.bedrockInvincibility
				|| instance.getGameManager().spawnProt.containsKey(target)) return;

		// The bite is not a hit that knocks back, whatever direction the one who sent the bat is in
		Vector velocity = target.getVelocity();
		target.setNoDamageTicks(0); // A hit from a moment ago would otherwise swallow this one
		biting = true;
		try {
			target.damage(BAT_HIT_DAMAGE, player);
		} finally {
			biting = false;
		}
		target.setVelocity(velocity);

		target.getWorld().playSound(target.getLocation(), Sound.BAT_HURT, 1f, 1.2f);
		// Forced, or a Blindness that is still on would stay as it was
		if (!checkIfDead(target, instance))
			target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, BAT_BLINDNESS_TICKS, 0, false, false), true);
	}

	/** The bite goes through the game's own damage handling (spawn protection, teams, deaths), with the armor taken out of it. */
	@Override
	public void doDamage(EntityDamageByEntityEvent event) {
		if (!biting) return;
		if (event.isApplicable(DamageModifier.ARMOR)) event.setDamage(DamageModifier.ARMOR, 0);
		if (event.isApplicable(DamageModifier.MAGIC)) event.setDamage(DamageModifier.MAGIC, 0);
	}

	private void removeBat(SwarmBat bat) {
		if (bat.entity.isValid()) {
			ParticleEffect.SMOKE_NORMAL.display(bat.entity.getLocation());
			bat.entity.remove();
		}
	}

	private void stopSwarmTask() {
		if (swarmTask != null) swarmTask.cancel();
		swarmTask = null;
	}

	/** Every bat gone and nothing left to send, when the Bat dies or the game ends. */
	private void clearSwarm() {
		for (SwarmBat bat : swarm) removeBat(bat);
		swarm.clear();
		pendingTargets.clear();
		stopSwarmTask();
	}

	@Override
	public void onPlayerDied() {
		clearSwarm();
	}

	@Override
	public void GameEnd() {
		clearSwarm();
	}

	@Override
	public ClassType getType() {
		return ClassType.Bat;
	}

	@Override
	public void setNameTag() {
		// TODO Auto-generated method stub

	}

	@Override
	public ItemStack getAttackWeapon() {
		return weapon;
	}
}
