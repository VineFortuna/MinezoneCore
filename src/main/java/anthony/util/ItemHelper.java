package anthony.util;

import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.*;
import org.bukkit.material.Dye;
import org.bukkit.potion.Potion;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionType;

import java.util.*;
import java.util.stream.Collectors;

public class ItemHelper {

/* =================================================================================================================== */
/* Set item detail overloads.                                                                                          */
/* =================================================================================================================== */
	// TODO: add more descriptive names, ie, 'setDetailsWithAddon'.
	// TODO: 'addition' parameter is stupid, remove it and fix the usages.
	private static ItemStack setDetailsImpl(ItemStack item, int amount, short damage, String name, List<String> lore, boolean hideFlags, boolean isGlowing) {
		ItemMeta itemMeta = item.getItemMeta();

		if (lore != null) {
			List<String> coloredLore = lore.stream().map(ChatColorHelper::color).collect(Collectors.toList());
			itemMeta.setLore(coloredLore);
		}

		if (name != null) {
			itemMeta.setDisplayName(ChatColorHelper.color(name));
		}

		if (hideFlags) {
			itemMeta.addItemFlags(ItemFlag.values());
		} else {
			itemMeta.removeItemFlags(ItemFlag.values());
		}

		if (isGlowing) {
			setGlowing(item);
		}

		item.setAmount(amount);
		item.setDurability(damage);
		item.setItemMeta(itemMeta);
		return item;
	}

	public static ItemStack setDetails(ItemStack item, int amount, String name) {
		return setDetailsImpl(item, amount, (short) 0, name, null, false, false);
	}

	public static ItemStack setDetails(ItemStack item, int amount, String name, List<String> lore) {
		return setDetailsImpl(item, amount, (short) 0, name, lore, false, false);
	}

	public static ItemStack setDetails(ItemStack item, int amount, String name, List<String> lore, boolean hideFlags) {
		return setDetailsImpl(item, amount, (short) 0, name, lore, hideFlags, false);
	}

	public static ItemStack setDetails(ItemStack item, int amount, String name, List<String> lore, boolean hideFlags, boolean isGlowing) {
		return setDetailsImpl(item, amount, (short) 0, name, lore, hideFlags, isGlowing);
	}

	public static ItemStack setDetails(ItemStack item, int amount, short damage, String name) {
		return setDetailsImpl(item, amount, damage, name, null, false, false);
	}

	public static ItemStack setDetails(ItemStack item, int amount, short damage, String name, List<String> lore) {
		return setDetailsImpl(item, amount, damage, name, lore, false, false);
	}

	public static ItemStack setDetails(ItemStack item, int amount, short damage, String name, List<String> lore, boolean hideFlags) {
		return setDetailsImpl(item, amount, damage, name, lore, hideFlags, false);
	}

	public static ItemStack setDetails(ItemStack item, int amount, short damage, String name, List<String> lore, boolean hideFlags, boolean isGlowing) {
		return setDetailsImpl(item, amount,damage,  name, lore, hideFlags, isGlowing);
	}

/* =================================================================================================================== */
/* Create item detail overloads.                                                                                       */
/* =================================================================================================================== */
	// TODO: Replace with more descriptive names, ie 'createWithGlowing', or 'createWithFlags', etc.
	private static ItemStack createImpl(Material mat, int amount, short damage, String name, List<String> lore, boolean hideFlags, boolean isGlowing) {
		ItemStack item = new ItemStack(mat);
		setDetails(item, amount, damage, name, lore, hideFlags, isGlowing);
		return item;
	}

	public static ItemStack create(Material material) {
		return createImpl(material, 1, (short) 0, null, null, false, false);
	}

	public static ItemStack create(Material material, int amount, String name) {
		return createImpl(material, amount, (short) 0, name, null, false, false);
	}

	public static ItemStack create(Material material, int amount, String name, List<String> lore) {
		return createImpl(material, amount, (short) 0, name, lore, false, false);
	}

	public static ItemStack create(Material material, int amount, String name, List<String> lore, boolean hideFlags, boolean isGlowing) {
		return createImpl(material, amount, (short) 0, name, lore, hideFlags, isGlowing);
	}

	public static ItemStack create(Material material, int amount, short damage, String name) {
		return createImpl(material, amount, damage, name, null, false, false);
	}

	public static ItemStack create(Material material, int amount, short damage, String name, List<String> lore) {
		return createImpl(material, amount, damage, name, lore, false, false);
	}

	public static ItemStack create(Material material, int amount, short damage, String name, List<String> lore, boolean hideFlags, boolean isGlowing) {
		return createImpl(material, amount,damage,  name, lore, hideFlags, isGlowing);
	}

/* =================================================================================================================== */
/* Create monster egg item detail overloads.                                                                           */
/* =================================================================================================================== */
	@SuppressWarnings("deprecation")
	private static ItemStack createMonsterEggImpl(EntityType entityType, int amount, String name, List<String> lore) {
		return create(Material.MONSTER_EGG, amount, entityType.getTypeId(), name, lore);
	}

	public static ItemStack createMonsterEgg(EntityType entityType, int amount) {
		return createMonsterEggImpl(entityType, amount, null, null);
	}

	public static ItemStack createMonsterEgg(EntityType entityType, int amount, String name) {
		return createMonsterEggImpl(entityType, amount, name, null);
	}

	public static ItemStack createMonsterEgg(EntityType entityType, int amount, String name, List<String> lore) {
		return createMonsterEggImpl(entityType, amount, name, lore);
	}

/* =================================================================================================================== */
/* Create skull head item overloads.                                                                                   */
/* =================================================================================================================== */

	private static ItemStack createSkullHeadImpl(SkullType skullType, int amount, String name, List<String> lore) {
		return create(Material.SKULL_ITEM, amount, (short) skullType.ordinal(), name, lore);
    }

	public static ItemStack createSkullHead(SkullType skullType, int amount) {
		return createSkullHeadImpl(skullType, amount, null, null);
	}

	public static ItemStack createSkullHead(SkullType skullType, int amount, String name) {
        return createSkullHeadImpl(skullType, amount, name, null);
	}

	public static ItemStack createSkullHead(SkullType skullType, int amount, String name, List<String> lore) {
        return createSkullHeadImpl(skullType, amount, name, lore);
	}

/* =================================================================================================================== */
/* Create skull head item from owner overloads.                                                                        */
/* =================================================================================================================== */

	private static ItemStack createSkullHeadPlayerImpl(String owner, int amount, String name, List<String> lore) {
		ItemStack head = create(Material.SKULL_ITEM, amount, (short) SkullType.PLAYER.ordinal(), name, lore);
		SkullMeta headMeta = (SkullMeta) head.getItemMeta();
		headMeta.setOwner(owner);
		head.setItemMeta(headMeta);

		return head;
    }

	public static ItemStack createSkullHeadPlayer(String owner, int amount) {
        return createSkullHeadPlayerImpl(owner, amount, null, null);
    }

	public static ItemStack createSkullHeadPlayer(String owner, int amount, String name) {
        return createSkullHeadPlayerImpl(owner, amount, name, null);
	}

	public static ItemStack createSkullHeadPlayer(String owner, int amount, String name, List<String> lore) {
        return createSkullHeadPlayerImpl(owner, amount, name, lore);
	}

/* =================================================================================================================== */
/* Create dye from color overloads.                                                                                    */
/* =================================================================================================================== */

	private static ItemStack createDyeImpl(DyeColor color, int amount, String name, List<String> lore) {
		Dye dye = new Dye();
		dye.setColor(color);

		return create(dye.toItemStack().getType(), amount, name, lore);
	}

	public static ItemStack createDye(DyeColor color, int amount) {
		return createDyeImpl(color, amount, null, null);
	}

	public static ItemStack createDye(DyeColor color, int amount, String name) {
		return createDyeImpl(color, amount, name, null);
	}

	public static ItemStack createDye(DyeColor color, int amount, String name, List<String> lore) {
		return createDyeImpl(color, amount, name, lore);
	}

/* =================================================================================================================== */
/* Create leather armour overloads                                                                                     */
/* =================================================================================================================== */

	private static ItemStack createColoredArmourImpl(Material armourPiece, Color color, String name, List<String> lore) {
		ItemStack leatherArmourPiece = create(armourPiece, 1, name, lore);
		LeatherArmorMeta leatherArmorMeta = (LeatherArmorMeta) leatherArmourPiece.getItemMeta();
		leatherArmorMeta.setColor(color);
		leatherArmourPiece.setItemMeta(leatherArmorMeta);

		return leatherArmourPiece;
	}

	private static ItemStack createColoredArmourImpl(Material armourPiece, String hexCode, String name, List<String> lore) {
		ItemStack leatherArmourPiece = create(armourPiece, 1, name, lore);
		LeatherArmorMeta leatherArmorMeta = (LeatherArmorMeta) leatherArmourPiece.getItemMeta();
		leatherArmorMeta.setColor(hexToColor(hexCode));
		leatherArmourPiece.setItemMeta(leatherArmorMeta);

		return leatherArmourPiece;
	}

	public static ItemStack createColoredArmour(Material armorPiece, Color color) {
		return createColoredArmourImpl(armorPiece, color, null, null);
	}

	public static ItemStack createColoredArmour(Material armorPiece, Color color, String name) {
		return createColoredArmourImpl(armorPiece, color, name, null);
	}

	public static ItemStack createColoredArmour(Material armorPiece, Color color, String name, List<String> lore) {
		return createColoredArmourImpl(armorPiece, color, name, lore);
	}

	public static ItemStack createColoredArmour(Material armorPiece, String hexCode) {
		return createColoredArmourImpl(armorPiece, hexCode, null, null);

	}
	
	public static ItemStack createColoredArmour(Material armorPiece, String hexCode, String name) {
		return createColoredArmourImpl(armorPiece, hexCode, name, null);
	}

	public static ItemStack createColoredArmour(Material armourPiece, String hexCode, String name, List<String> lore) {
		return createColoredArmourImpl(armourPiece, hexCode, name, lore);
	}

/* =================================================================================================================== */
/* Create potion item from type.                                                                                       */
/* =================================================================================================================== */
	public static ItemStack createPotionItem(PotionType potionType, int amplifier, int durationSeconds, boolean splashable, boolean particles, boolean ambientParticles) {
		ItemStack potionItem = new ItemStack(Material.POTION);

		Potion potion = new Potion(potionType);
		potion.setSplash(splashable);

		PotionMeta potionMeta = (PotionMeta) potionItem.getItemMeta();

		potionMeta.addCustomEffect(new PotionEffect(potion.getType().getEffectType(), durationSeconds * 20, amplifier, ambientParticles, particles), true);
		potionItem.setItemMeta(potionMeta);
		potion.apply(potionItem);

		return potionItem;
	}

/* =================================================================================================================== */
/* Change the unbreakableness of an item.                                                                              */
/* =================================================================================================================== */
	private static ItemStack changeUnbreakableImpl(ItemStack item, boolean unbreakable) {
		ItemMeta itemMeta = item.getItemMeta();
		itemMeta.spigot().setUnbreakable(unbreakable);

		item.setItemMeta(itemMeta);
		return item;
	}
	public static ItemStack setUnbreakable(ItemStack item) {
		return changeUnbreakableImpl(item, true);
	}

	public static ItemStack setBreakable(ItemStack item) {
		return changeUnbreakableImpl(item, false);
	}

/* =================================================================================================================== */
/* Change the glowyness of an Item.                                                                                    */
/* =================================================================================================================== */
	private static ItemStack changeGlowingImpl(ItemStack item, boolean glowing) {
		ItemMeta meta = item.getItemMeta();

		if (glowing) {
			meta.addEnchant(Enchantment.DURABILITY, 1, true);
			meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
		} else {
			meta.removeEnchant(Enchantment.DURABILITY);
			meta.removeItemFlags(ItemFlag.HIDE_ENCHANTS);
		}

		item.setItemMeta(meta);
		return item;
	}

	public static ItemStack setGlowing(ItemStack item) {
		return changeGlowingImpl(item, true);
	}

	public static ItemStack unsetGlowing(ItemStack item) {
		return changeGlowingImpl(item, false);
	}

/* =================================================================================================================== */
/* Misc.                                                                                                               */
/* =================================================================================================================== */
	public static ItemStack addEnchant(ItemStack item, Enchantment type, int level) {
		item.addUnsafeEnchantment(type, level);
		return item;
	}

	// Convert hex code to Color
	private static Color hexToColor(String hexCode) {
		try {
			if (hexCode == null) return null;
			// Strip the # if present and parse directly to a 24-bit integer
			int rgb = Integer.parseInt(hexCode.replace("#", ""), 16);
			return Color.fromRGB(rgb);
		} catch (NumberFormatException e) {
			e.printStackTrace();
			return null;
		}
	}
}
