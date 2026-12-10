package anthony.SuperCraftBrawl.Game.classes.og.sethbling;

import anthony.util.PotionHelper;
import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.Game.classes.og.OGMode;
import anthony.SuperCraftBrawl.Game.classes.all.BlazeClass;
import anthony.SuperCraftBrawl.Game.classes.all.CactusClass;
import anthony.SuperCraftBrawl.Game.classes.all.CreeperClass;
import anthony.SuperCraftBrawl.Game.classes.all.EndermanClass;
import anthony.SuperCraftBrawl.Game.classes.all.EnderdragonClass;
import anthony.SuperCraftBrawl.Game.classes.all.GhastClass;
import anthony.SuperCraftBrawl.Game.classes.all.HerobrineClass;
import anthony.SuperCraftBrawl.Game.classes.all.IrongolemClass;
import anthony.SuperCraftBrawl.Game.classes.all.MagmaCubeClass;
import anthony.SuperCraftBrawl.Game.classes.all.PiglinBruteClass;
import anthony.SuperCraftBrawl.Game.classes.all.SilverfishClass;
import anthony.SuperCraftBrawl.Game.classes.all.SkeletonClass;
import anthony.SuperCraftBrawl.Game.classes.all.SlimeClass;
import anthony.SuperCraftBrawl.Game.classes.all.SpiderClass;
import anthony.SuperCraftBrawl.Game.classes.all.SquidClass;
import anthony.SuperCraftBrawl.Game.classes.all.WitherClass;
import anthony.util.ItemHelper;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.Effect;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.WitherSkull;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.Potion;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import org.bukkit.util.Vector;

import java.util.concurrent.ThreadLocalRandom;

/**
 * How the OG classes played in SethBling's Super Craft Bros (the SethBling OG mode, see {@link OGMode#SETHBLING}), not the
 * Minecade ones (those are in the minecade package). Used on the OG maps and by the SethBling OG preset. Each one extends the class it replaces and overrides only what was different, so the
 * rest (the look, the armor, the death and kill handling) stays the same. Mooshroom, Bat and Zombie played
 * the same, so they have no OG version.
 */
public final class OGClasses {

	private OGClasses() {
	}

	/** The OG version of this class, or null when it has none (it plays the same). */
	public static BaseClass create(ClassType type, GameInstance instance, Player player) {
		switch (type) {
			case EnderDragon: return new OGEnderDragon(instance, player);
			case Herobrine: return new OGHerobrine(instance, player);
			case Slime: return new OGSlime(instance, player);
			case Ghast: return new OGGhast(instance, player);
			case PiglinBrute: return new OGPiglinBrute(instance, player);
			case MagmaCube: return new OGMagmaCube(instance, player);
			case IronGolem: return new OGIronGolem(instance, player);
			case Skeleton: return new OGSkeleton(instance, player);
			case Spider: return new OGSpider(instance, player);
			case Creeper: return new OGCreeper(instance, player);
			case Cactus: return new OGCactus(instance, player);
			case Squid: return new OGSquid(instance, player);
			case Enderman: return new OGEnderman(instance, player);
			case Blaze: return new OGBlaze(instance, player);
			case Silverfish: return new OGSilverfish(instance, player);
			case Wither: return new OGWither(instance, player);
			default: return null;
		}
	}

	// Shared pieces

	/** A bow that never runs out of arrows (it needs one arrow in the inventory), with one more enchantment. */
	private static ItemStack infiniteBow(Enchantment enchantment) {
		ItemStack bow = ItemHelper.setDetails(new ItemStack(Material.BOW), "&f&lBow &7(Right click)", "", "&7Infinite arrows");
		bow.addUnsafeEnchantment(Enchantment.ARROW_INFINITE, 1);
		bow.addUnsafeEnchantment(enchantment, 1);
		ItemHelper.setUnbreakable(bow);
		ItemHelper.setHideFlags(bow, true);
		return bow;
	}

	/** Uses up one of the item in the player's hand. */
	private static void takeOne(Player player) {
		ItemStack held = player.getItemInHand();
		if (held.getAmount() <= 1) player.setItemInHand(null);
		else held.setAmount(held.getAmount() - 1);
	}

	private static boolean isClick(Action action) {
		return action != Action.PHYSICAL;
	}

	private static boolean isRightClick(Action action) {
		return action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK;
	}

	/** A hit with the held item, not a projectile or anything else. */
	private static boolean isMeleeOnPlayer(EntityDamageByEntityEvent event) {
		return event.getCause() == DamageCause.ENTITY_ATTACK && event.getEntity() instanceof Player;
	}

	// The classes

	/** Stone sword and 5 pearls: no Weakness, no pearl cooldown, and no crystal heal on a kill. */
	private static class OGEnderDragon extends EnderdragonClass {
		OGEnderDragon(GameInstance instance, Player player) {
			super(instance, player);
		}

		@Override
		public void setItems(Inventory inv) {
			inv.setItem(0, getAttackWeapon());
			inv.setItem(1, ItemHelper.setDetails(new ItemStack(Material.ENDER_PEARL, 5),
					"" + ChatColor.BLACK + ChatColor.BOLD + "Teleporters"));
		}

		@Override
		public void tick(int gameTicks) {
		}

		@Override
		public void killEvent(Player damagerPlayer) {
		}

		@Override
		public boolean hasPearlCooldown() {
			return false;
		}
	}

	/** The Diamond of Despair as it is, and 2 Potions of Invisibility to drink in the 3rd slot. */
	public static class OGHerobrine extends HerobrineClass {
		private static final int INVISIBILITY_TICKS = 3 * 60 * 20;

		public OGHerobrine(GameInstance instance, Player player) {
			super(instance, player);
		}

		@Override
		public void setItems(Inventory inv) {
			super.setItems(inv);
			inv.setItem(2, new Potion(PotionType.INVISIBILITY).toItemStack(2));
		}

		/** Drinking it gives Invisibility. It's done by hand so no empty bottle is left in the inventory. */
		@Override
		public void onConsumingItem(PlayerItemConsumeEvent event) {
			if (event.getItem().getType() != Material.POTION) return;
			event.setCancelled(true);
			takeOne(player);
			player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, INVISIBILITY_TICKS, 0));
		}
	}

	/** 10 Gooey Grenades, thrown with no cooldown and never regenerated. */
	public static class OGSlime extends SlimeClass {
		public OGSlime(GameInstance instance, Player player) {
			super(instance, player);
		}

		/** How many Gooey Grenades it starts each life with. */
		protected int getSlimeBallAmount() {
			return 10;
		}

		@Override
		public void setItems(Inventory inv) {
			ItemStack slimeBalls = getSlimeBall();
			slimeBalls.setAmount(getSlimeBallAmount());
			inv.setItem(0, getAttackWeapon());
			inv.setItem(1, slimeBalls);
		}

		@Override
		public void tick(int gameTicks) {
		}

		@Override
		public void useItem(PlayerInteractEvent event) {
			ItemStack item = event.getItem();
			if (item == null || item.getType() != Material.SLIME_BALL || !isClick(event.getAction())) return;
			if (player.getGameMode() == GameMode.SPECTATOR) return;
			event.setCancelled(true);
			takeOne(player);
			instance.getGameManager().shootProjectile(instance, player, 5.0,
					Material.SLIME_BALL, Sound.SLIME_ATTACK, 2, Effect.EXPLOSION_LARGE, 1);
		}
	}

	/** Infinite arrows: no limit, nothing to regain. */
	private static class OGGhast extends GhastClass {
		OGGhast(GameInstance instance, Player player) {
			super(instance, player);
		}

		@Override
		public void setItems(Inventory inv) {
			super.setItems(inv);
			inv.setItem(1, infiniteBow(Enchantment.ARROW_FIRE));
			inv.setItem(8, new ItemStack(Material.ARROW));
		}

		@Override
		protected void handleAddingArrow(int amountToAdd) {
		}
	}

	/** 10 Gold Balls, and a kill doesn't give any back. */
	public static class OGPiglinBrute extends PiglinBruteClass {
		public OGPiglinBrute(GameInstance instance, Player player) {
			super(instance, player);
		}

		@Override
		public void setItems(Inventory inv) {
			ItemStack goldBalls = getGoldBalls();
			goldBalls.setAmount(10);
			inv.setItem(0, getAttackWeapon());
			inv.setItem(1, goldBalls);
		}

		@Override
		public void tick(int gameTicks) {
		}

		@Override
		public void killEvent(Player damagerPlayer) {
		}
	}

	/** 7 Pokeballs with no cooldown, but every magma cube that spawns costs the thrower a heart. */
	private static class OGMagmaCube extends MagmaCubeClass {
		private static final double SPAWN_DAMAGE = 2.0; // 1 heart

		OGMagmaCube(GameInstance instance, Player player) {
			super(instance, player);
		}

		@Override
		protected int getCooldownMillis() {
			return 0;
		}

		@Override
		protected void onCubeSpawned() {
			player.damage(SPAWN_DAMAGE);
		}

		@Override
		public void tick(int gameTicks) {
		}
	}

	/** An iron axe, and a Rose of Elevation that isn't thrown: hitting a player with it launches them up. */
	public static class OGIronGolem extends IrongolemClass {
		private static final double ROSE_LAUNCH_SPEED = 1.0;

		protected final ItemStack axe = ItemHelper.setUnbreakable(ItemHelper.addEnchant(ItemHelper.addEnchant(
				ItemHelper.setDetails(new ItemStack(Material.IRON_AXE), "&c&lPower Axe"),
				Enchantment.DAMAGE_ALL, 2), Enchantment.KNOCKBACK, 1));
		protected final ItemStack rose = ItemHelper.setDetails(new ItemStack(Material.RED_ROSE),
				"&c&lRose of Elevation", "", "&7Hit a player with it to launch them up!");

		public OGIronGolem(GameInstance instance, Player player) {
			super(instance, player);
		}

		@Override
		public void setItems(Inventory inv) {
			inv.setItem(0, axe);
			inv.setItem(1, rose);
		}

		@Override
		public ItemStack getAttackWeapon() {
			return axe;
		}

		@Override
		public void tick(int gameTicks) {
		}

		@Override
		public void useItem(PlayerInteractEvent event) {
		}

		/** Next tick, since the hit's own knockback is applied after this event. */
		@Override
		public void doDamage(EntityDamageByEntityEvent event) {
			if (!isMeleeOnPlayer(event) || player.getItemInHand().getType() != Material.RED_ROSE) return;
			Player victim = (Player) event.getEntity();
			Bukkit.getScheduler().runTask(instance.getGameManager().getMain(), () -> {
				Vector velocity = victim.getVelocity();
				velocity.setY(ROSE_LAUNCH_SPEED);
				victim.setVelocity(velocity);
			});
		}
	}

	/** Infinite arrows: no limit, nothing to regain. */
	private static class OGSkeleton extends SkeletonClass {
		OGSkeleton(GameInstance instance, Player player) {
			super(instance, player);
		}

		@Override
		public void setItems(Inventory inv) {
			super.setItems(inv);
			inv.setItem(1, infiniteBow(Enchantment.ARROW_KNOCKBACK));
			inv.setItem(8, new ItemStack(Material.ARROW));
		}

		@Override
		protected void handleAddingArrow(int amountToAdd) {
		}
	}

	/** Permanent Speed III and just the Eye, which poisons on every hit. */
	public static class OGSpider extends SpiderClass {
		protected final ItemStack eye = ItemHelper.addEnchant(ItemHelper.setDetails(new ItemStack(Material.SPIDER_EYE),
				"&c&lEye", "", "&7Poisons enemies when you hit them"), Enchantment.DAMAGE_ALL, 2);

		public OGSpider(GameInstance instance, Player player) {
			super(instance, player);
		}

		@Override
		public void setItems(Inventory inv) {
			inv.setItem(0, eye);
			player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 999999999, 2));
		}

		@Override
		public ItemStack getAttackWeapon() {
			return eye;
		}

		@Override
		public void tick(int gameTicks) {
		}

		@Override
		public void useItem(PlayerInteractEvent event) {
		}

		@Override
		public void doDamage(EntityDamageByEntityEvent event) {
			if (isPlayerAlive() && isMeleeOnPlayer(event)) PotionHelper.give(((Player) event.getEntity()), poison);
		}
	}

	/** Creeper Essence, 64 damage potions, TNT with no cooldown and the Self Explode button. */
	public static class OGCreeper extends CreeperClass {
		private static final int POTION_AMOUNT = 64;

		public OGCreeper(GameInstance instance, Player player) {
			super(instance, player);
		}

		@Override
		public void setItems(Inventory inv) {
			super.setItems(inv);
			inv.getItem(1).setAmount(POTION_AMOUNT);
		}

		@Override
		public void tick(int gameTicks) {
		}

		/** The potions are thrown as they are, with no cooldown and no barrier replacing them. */
		@Override
		public void projectileLaunch(ProjectileLaunchEvent event) {
		}

		@Override
		public void useItem(PlayerInteractEvent event) {
			ItemStack item = event.getItem();
			if (item != null && item.getType() == Material.TNT) {
				if (isRightClick(event.getAction()) && player.getGameMode() != GameMode.SPECTATOR) spawnTnt();
				return;
			}
			super.useItem(event);
		}
	}

	/** Just a wooden sword with Sharpness I and Knockback I. */
	private static class OGCactus extends CactusClass {
		private final ItemStack sword = ItemHelper.addEnchant(super.getAttackWeapon().clone(), Enchantment.KNOCKBACK, 1);

		OGCactus(GameInstance instance, Player player) {
			super(instance, player);
		}

		@Override
		public void setItems(Inventory inv) {
			inv.setItem(0, sword);
		}

		@Override
		public ItemStack getAttackWeapon() {
			return sword;
		}
	}

	/** Just the Ink Sac, with a 1 in 4 chance to blind whoever it hits. */
	private static class OGSquid extends SquidClass {
		private static final int BLIND_ONE_IN = 4;

		private final ItemStack ink = ItemHelper.setDetails(super.getAttackWeapon().clone(), "&1&lInk Sac",
				"", "&7Hitting an enemy has a 1 in " + BLIND_ONE_IN + " chance", "&7to blind them");

		OGSquid(GameInstance instance, Player player) {
			super(instance, player);
		}

		@Override
		public void setItems(Inventory inv) {
			inv.setItem(0, ink);
		}

		@Override
		public ItemStack getAttackWeapon() {
			return ink;
		}

		@Override
		public void tick(int gameTicks) {
		}

		@Override
		public void doDamage(EntityDamageByEntityEvent event) {
			if (!isPlayerAlive() || !isMeleeOnPlayer(event)) return;
			if (ThreadLocalRandom.current().nextInt(BLIND_ONE_IN) == 0) {
				PotionHelper.give(((Player) event.getEntity()), blindness);
			}
		}
	}

	/** The Enderman Soul and 64 Teleporters, which have no cooldown (the block ability isn't given). */
	private static class OGEnderman extends EndermanClass {
		OGEnderman(GameInstance instance, Player player) {
			super(instance, player);
		}

		@Override
		public void setItems(Inventory inv) {
			inv.setItem(0, getAttackWeapon());
			inv.setItem(1, ItemHelper.setDetails(new ItemStack(Material.ENDER_PEARL, 64), "&5&lTeleporter &7(Right Click)"));
		}

		@Override
		public void tick(int gameTicks) {
		}

		@Override
		public void killEvent(Player damagerPlayer) {
		}
	}

	/** A Blaze Rod with no ability, and a bow that shoots the same arrows as the Ghast's. */
	private static class OGBlaze extends BlazeClass {
		private final ItemStack rod = ItemHelper.addEnchant(ItemHelper.addEnchant(ItemHelper.addEnchant(
				ItemHelper.setDetails(new ItemStack(Material.BLAZE_ROD), "&6&lBlaze Rod"),
				Enchantment.DAMAGE_ALL, 1), Enchantment.KNOCKBACK, 1), Enchantment.FIRE_ASPECT, 1);

		OGBlaze(GameInstance instance, Player player) {
			super(instance, player);
		}

		@Override
		public void setItems(Inventory inv) {
			inv.setItem(0, rod);
			inv.setItem(1, infiniteBow(Enchantment.ARROW_FIRE));
			inv.setItem(8, new ItemStack(Material.ARROW));
		}

		@Override
		public ItemStack getAttackWeapon() {
			return rod;
		}

		@Override
		public void tick(int gameTicks) {
		}

		/** Arrows fly as arrows, not the fireballs the Blaze's bow normally shoots. */
		@Override
		public void projectileLaunch(ProjectileLaunchEvent event) {
		}

		@Override
		public void useItem(PlayerInteractEvent event) {
		}

		@Override
		public void doDamage(EntityDamageByEntityEvent event) {
			if (event.getDamager().getType() == EntityType.ARROW) GhastClass.lowerArrowDamage(event);
		}
	}

	/** An iron hoe and 4 Silverfish Pokeballs (thrown by the game, like any named spawn egg). */
	public static class OGSilverfish extends SilverfishClass {
		private final ItemStack hoe = ItemHelper.setUnbreakable(ItemHelper.addEnchant(ItemHelper.addEnchant(
				ItemHelper.setDetails(new ItemStack(Material.IRON_HOE), "&7&lChitin Bite"),
				Enchantment.DAMAGE_ALL, 3), Enchantment.KNOCKBACK, 1));

		public OGSilverfish(GameInstance instance, Player player) {
			super(instance, player);
		}

		@Override
		public void setItems(Inventory inv) {
			super.setItems(inv); // it also clears the mobs left from the last life
			inv.setItem(0, hoe);
			inv.setItem(1, ItemHelper.createMonsterEgg(EntityType.SILVERFISH, 4, "&7&lSilverfish Pokeball"));
		}

		@Override
		public ItemStack getAttackWeapon() {
			return hoe;
		}

		@Override
		public void tick(int gameTicks) {
		}
	}

	/** The Wither Star as it is, skulls that never run out (no cooldown), and 64 splash Potions of Wither. */
	private static class OGWither extends WitherClass {
		private static final int POTION_AMOUNT = 64;

		private final ItemStack potions = createWitherPotions();

		OGWither(GameInstance instance, Player player) {
			super(instance, player);
		}

		/** A splash potion whose only effect is the Wither the class applies everywhere else. */
		private ItemStack createWitherPotions() {
			ItemStack potion = new ItemStack(Material.POTION, POTION_AMOUNT, (short) 16384); // 16384 = splash
			PotionMeta meta = (PotionMeta) potion.getItemMeta();
			meta.addCustomEffect(wither, true);
			potion.setItemMeta(meta);
			return ItemHelper.setDetails(potion, "&8&lPotion of Wither");
		}

		@Override
		public void setItems(Inventory inv) {
			super.setItems(inv);
			inv.setItem(2, potions);
		}

		@Override
		public void tick(int gameTicks) {
		}

		/** Every arrow the bow shoots is a skull instead. */
		@Override
		public void projectileLaunch(ProjectileLaunchEvent event) {
			if (event.getEntityType() != EntityType.ARROW) return;
			event.setCancelled(true);
			player.launchProjectile(WitherSkull.class).setIsIncendiary(false);
		}
	}
}
