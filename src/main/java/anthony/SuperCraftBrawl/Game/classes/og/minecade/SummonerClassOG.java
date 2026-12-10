package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.GameManager;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.all.SummonerClass;
import anthony.SuperCraftBrawl.Game.projectile.ItemProjectile;
import anthony.SuperCraftBrawl.Game.projectile.ProjectileOnHit;
import anthony.util.ItemHelper;
import org.bukkit.Bukkit;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;

import java.util.List;
import java.util.UUID;

/**
 * The Minecade Summoner: no Summons Call, but 3 spawn eggs of different mobs, 3 for Zombies, 2 for Skeletons and 1 for a
 * charged Creeper, with no action bar. The mobs are the normal Summoner's, at their normal speed, and the Creeper's blast
 * kills everyone within 15 blocks of it.
 */
public class SummonerClassOG extends SummonerClass {

	private static final int ZOMBIES = 3;
	private static final int SKELETONS = 2;
	private static final int CREEPERS = 1;
	private static final double KILL_RANGE = 15;
	/** Metadata on the Creeper that holds the id of the Summoner who summoned it. */
	private static final String OWNER_KEY = "scb_og_summoner_creeper";

	public SummonerClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	public void setItems(Inventory playerInv) {
		super.setItems(playerInv); // the Book of Wisdom
		playerInv.setItem(1, egg(EntityType.ZOMBIE, ZOMBIES, "&2&lUndead Summon", "Zombie"));
		playerInv.setItem(2, egg(EntityType.SKELETON, SKELETONS, "&f&lBone Summon", "Skeleton"));
		playerInv.setItem(3, egg(EntityType.CREEPER, CREEPERS, "&a&lBlast Summon", "charged Creeper"));
	}

	/** The egg's name must not have the name of a mob in it, or the Pokeball code of the game throws it as well. */
	private ItemStack egg(EntityType mob, int amount, String name, String mobName) {
		return ItemHelper.setDetails(ItemHelper.createMonsterEgg(mob, amount), name, "", "&7Throw it to summon a " + mobName);
	}

	/** The Zombies walk at the normal speed. */
	@Override
	protected boolean zombiesAreFast() {
		return false;
	}

	/** There is nothing to show: the eggs are what is left. */
	@Override
	public void tick(int gameTicks) {
	}

	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getItem();
		Action action = event.getAction();
		if (item == null || item.getType() != Material.MONSTER_EGG) return;
		if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

		event.setCancelled(true);
		if (!isPlayerAlive()) return;

		EntityType mob = EntityType.fromId(item.getDurability());
		if (mob != EntityType.ZOMBIE && mob != EntityType.SKELETON && mob != EntityType.CREEPER) return;

		if (item.getAmount() <= 1) player.getInventory().setItem(player.getInventory().getHeldItemSlot(), null);
		else item.setAmount(item.getAmount() - 1);

		ItemProjectile projectile = new ItemProjectile(instance, player, new ProjectileOnHit() {
			@Override
			public void onHit(Player hit) {
				Location hitLoc = this.getBaseProj().getEntity().getLocation();
				player.playSound(hitLoc, Sound.SUCCESSFUL_HIT, 1, 1);
				summon(mob, hitLoc);
			}
		}, new ItemStack(Material.MONSTER_EGG, 1, item.getDurability()));
		instance.getGameManager().getProjManager().shootProjectile(projectile, player.getEyeLocation(),
				player.getLocation().getDirection().multiply(2.0D));
	}

	private void summon(EntityType mob, Location at) {
		switch (mob) {
			case ZOMBIE:
				spawnZombie(at);
				break;
			case SKELETON:
				spawnSkeleton(at);
				break;
			default:
				Creeper creeper = spawnCreeper(at);
				creeper.setMetadata(OWNER_KEY, new FixedMetadataValue(instance.getGameManager().getMain(), player.getUniqueId().toString()));
				break;
		}
	}

	/**
	 * A Creeper blew up. If it was a Summoner's, everyone within 15 blocks of it on every axis dies, the Summoner too (only
	 * those who can't be hurt right now, with spawn protection or Bedrock's invincibility, are spared) and this returns
	 * true. Any other Creeper returns false.
	 */
	public static boolean blowUp(GameManager manager, Creeper creeper) {
		List<MetadataValue> owners = creeper.getMetadata(OWNER_KEY);
		if (owners.isEmpty()) return false;

		Player owner = Bukkit.getPlayer(UUID.fromString(owners.get(0).asString()));
		GameInstance game = owner == null ? null : manager.GetInstanceOfPlayer(owner);
		if (game == null) return true; // the Summoner has left

		// The explosion is cancelled (nothing of it would hurt anyone), so what it looks and sounds like is done here
		Location at = creeper.getLocation();
		creeper.getWorld().playEffect(at, Effect.EXPLOSION_HUGE, 1);
		creeper.getWorld().playSound(at, Sound.EXPLODE, 4, 1);

		for (Entity entity : creeper.getNearbyEntities(KILL_RANGE, KILL_RANGE, KILL_RANGE)) {
			if (!(entity instanceof Player)) continue;
			Player victim = (Player) entity;
			BaseClass victimClass = game.classes.get(victim);
			if (victimClass == null || victimClass.checkIfDead(victim, game)) continue;
			kill(owner, victim);
		}
		return true;
	}

	/**
	 * The hit goes through the damage event first, so spawn protection and Bedrock's invincibility still stop it, and the
	 * game's own handling of a death takes it from there. The kill is the Summoner's, unless it is their own death.
	 */
	private static void kill(Player owner, Player victim) {
		EntityDamageEvent event = victim == owner
				? new EntityDamageEvent(victim, DamageCause.CUSTOM, 1000.0)
				: new EntityDamageByEntityEvent(owner, victim, DamageCause.CUSTOM, 1000.0);
		Bukkit.getPluginManager().callEvent(event);
		if (event.isCancelled()) return;

		victim.setLastDamageCause(event);
		victim.setHealth(0);
	}
}
