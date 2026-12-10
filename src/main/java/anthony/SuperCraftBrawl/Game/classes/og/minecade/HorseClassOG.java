package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.all.HorseClass;
import anthony.util.ItemHelper;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.concurrent.ThreadLocalRandom;

/** A Hay Bale (Sharpness III) and a Lead (Knockback II), and every life a random effect for as long as it lasts. */
public class HorseClassOG extends HorseClass {

	private static final int FOREVER_TICKS = 999999999;

	/** Speed IV, Jump Boost IV or Resistance II. */
	private static final PotionEffect[] LIFE_EFFECTS = {
			new PotionEffect(PotionEffectType.SPEED, FOREVER_TICKS, 3),
			new PotionEffect(PotionEffectType.JUMP, FOREVER_TICKS, 3),
			new PotionEffect(PotionEffectType.DAMAGE_RESISTANCE, FOREVER_TICKS, 1)};

	private final ItemStack hay = ItemHelper.addEnchant(ItemHelper.setDetails(new ItemStack(Material.HAY_BLOCK),
			"&6&lHay Bale"), Enchantment.DAMAGE_ALL, 3);
	private final ItemStack lead = ItemHelper.addEnchant(ItemHelper.setDetails(new ItemStack(Material.LEASH),
			"&f&lLead"), Enchantment.KNOCKBACK, 2);

	public HorseClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	public void setItems(Inventory inv) {
		inv.setItem(0, hay);
		inv.setItem(1, lead);

		PotionEffect effect = LIFE_EFFECTS[ThreadLocalRandom.current().nextInt(LIFE_EFFECTS.length)];
		player.addPotionEffect(effect, true);
	}

	@Override
	public ItemStack getAttackWeapon() {
		return hay;
	}

	@Override
	public void tick(int gameTicks) {
	}

	@Override
	public void killEvent(Player damagerPlayer) {
	}
}
