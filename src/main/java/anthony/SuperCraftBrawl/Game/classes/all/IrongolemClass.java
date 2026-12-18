package anthony.SuperCraftBrawl.Game.classes.all;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.Ability;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.util.ItemHelper;
import anthony.util.SoundManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public class IrongolemClass extends BaseClass {

	/** What a hit with the Rose of Elevation does, whatever armor the target has: 1 heart. */
	private static final double ROSE_DAMAGE = 2.0;
	/** How fast the hit player is sent up. */
	private static final double ROSE_LAUNCH_SPEED = 1.0;
	private static final double ROSE_COOLDOWN = 10;
	/** Hidden enchant on the ready rose, see the constructor. */
	private static final int ROSE_SHARPNESS = 2;

	/** Permanent Weakness, to balance. */
	private final PotionEffect weakness = new PotionEffect(PotionEffectType.WEAKNESS, 999999999, 1, false, false);

	private final Ability roseAbility = new Ability("&c&lRose of Elevation", ROSE_COOLDOWN, player);
	/** The rose while it can be used (enchanted), and while it is on cooldown (not enchanted). */
	private final ItemStack readyRose;
	private final ItemStack cooldownRose;
	/** Which of the two roses is in the inventory right now. */
	private boolean roseShownReady = true;

	public IrongolemClass(GameInstance instance, Player player) {
		super(instance, player);
		createArmor(
				null,
				"e3RleHR1cmVzOntTS0lOOnt1cmw6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOWQ2NTJjOTVmYzViZGY3ZWQwM2M1NjdlOTBmZjYyNWJlMDI4YWQ4NDg2M2QzMjcxZDZlNmMxYWEzMDhmMzEzZiJ9fX0=",
				"F5E3D4",
				"F5E3D4",
				"968173",
				6,
				"IronGolem"
		);

		cooldownRose = ItemHelper.setDetails(new ItemStack(Material.RED_ROSE, 1),
				roseAbility.getAbilityName(),
				"",
				"&7Hit a player to launch them up",
				"&7and deal &a" + ItemHelper.formatDouble(ROSE_DAMAGE / 2) + " &7hearts of damage",
				"",
				"&7Cooldown: &a" + ItemHelper.formatDouble(ROSE_COOLDOWN) + "&as");
		// The enchant is what makes it glow, and also what lets a hit through at all: with Weakness II a bare rose hit is
		// 0 damage, which the server skips completely, but an enchant bonus above 0 keeps it going. The damage itself is
		// set in doDamage
		readyRose = ItemHelper.addEnchant(cooldownRose.clone(), Enchantment.DAMAGE_ALL, ROSE_SHARPNESS);
		ItemMeta readyMeta = readyRose.getItemMeta();
		readyMeta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
		readyRose.setItemMeta(readyMeta);
	}

	@Override
	public void setArmor(EntityEquipment playerEquip) {
		setArmorNew(playerEquip);
	}

	@Override
	public void setItems(Inventory playerInv) {
		roseAbility.getCooldownInstance().reset(); // Every life starts with the rose ready
		roseShownReady = true;

		playerInv.setItem(0, this.getAttackWeapon());
		playerInv.setItem(1, readyRose);
		player.addPotionEffect(weakness);
	}

	@Override
	public void tick(int gameTicks) {
		if (!isPlayerAlive()) return;

		if (!player.hasPotionEffect(weakness.getType())) player.addPotionEffect(weakness);

		// Enchanted while it can be used
		if (roseAbility.isReady() != roseShownReady) showRose(roseAbility.isReady());

		roseAbility.updateActionBar(player, this);
	}

	/** Swaps the rose in the inventory for the enchanted one (ready) or the plain one (on cooldown). */
	private void showRose(boolean ready) {
		roseShownReady = ready;
		Inventory inv = player.getInventory();
		for (int slot = 0; slot < inv.getSize(); slot++) {
			ItemStack item = inv.getItem(slot);
			if (item != null && (item.isSimilar(readyRose) || item.isSimilar(cooldownRose))) {
				inv.setItem(slot, ready ? readyRose : cooldownRose);
				return;
			}
		}
	}

	/**
	 * A hit with the rose: 1.5 hearts, and the player is sent up. Every class has armor and a Protection enchant, which
	 * would take more than half of the damage away, so (like the Creeper's blast) the armor and enchants don't count.
	 */
	@Override
	public void doDamage(EntityDamageByEntityEvent event) {
		if (event.isCancelled() || !(event.getEntity() instanceof Player)) return;
		if (event.getCause() != DamageCause.ENTITY_ATTACK) return;
		if (player.getItemInHand().getType() != Material.RED_ROSE || !roseAbility.isReady()) return;

		Player victim = (Player) event.getEntity();
		roseAbility.use();
		showRose(false);

		event.setDamage(ROSE_DAMAGE); // First: it scales the other modifiers too
		if (event.isApplicable(DamageModifier.ARMOR)) event.setDamage(DamageModifier.ARMOR, 0);
		if (event.isApplicable(DamageModifier.MAGIC)) event.setDamage(DamageModifier.MAGIC, 0);

		SoundManager.playSoundToAll(player, victim.getLocation(), Sound.IRONGOLEM_HIT, 1, 1);

		// Next tick, since the hit's own knockback is applied after this event
		instance.trackClassTask(Bukkit.getScheduler().runTask(instance.getGameManager().getMain(), () -> {
			if (!victim.isOnline()) return;
			Vector velocity = victim.getVelocity();
			velocity.setY(ROSE_LAUNCH_SPEED);
			victim.setVelocity(velocity);
		}));
	}

	@Override
	public ClassType getType() {
		return ClassType.IronGolem;
	}

	@Override
	public void setNameTag() {

	}

	@Override
	public ItemStack getAttackWeapon() {
		ItemStack axe = ItemHelper.addEnchant(ItemHelper.setDetails(new ItemStack(Material.IRON_AXE),
				instance.color("&c&lPower Axe")), Enchantment.KNOCKBACK, 1);
		ItemMeta meta = axe.getItemMeta();
		meta.spigot().setUnbreakable(true);
		axe.setItemMeta(meta);
		return axe;
	}

}
