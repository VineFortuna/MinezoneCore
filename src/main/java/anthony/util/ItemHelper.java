package anthony.util;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.*;
import org.bukkit.material.Dye;
import org.bukkit.potion.Potion;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.bukkit.potion.PotionEffectType.*;

public class ItemHelper {
	public static ItemStack setDetails(ItemStack item, String name, String...lore) {
		List<String> coloredLore = new ArrayList<>();

		if (lore != null) {
			for (String line : lore) {
				coloredLore.add(ChatColorHelper.color(line));
			}
		}

		return setDetails(item, name, coloredLore);
	}

	public static ItemStack setDetails(ItemStack item, String name, List<String> lore) {
		return setDetails(item, name, lore, (String) null);
	}

	public static ItemStack setDetails(ItemStack item, String name, List<String> lore, String... addon) {
		ItemMeta im = item.getItemMeta();
		im.setDisplayName(ChatColorHelper.color(name));
		if(addon != null){
			if(addon.length >= 2 || addon[0] != null) lore.addAll(Arrays.asList(addon));
		}
		im.setLore(lore);
		item.setItemMeta(im);
		return item;
	}

	/** The lore line that says what a kill gives, with the item in singular or plural to match the amount. */
	public static String gainOnKillLine(int amount, String singular, String plural) {
		return "&7Gain &e" + amount + " &7" + (amount == 1 ? singular : plural) + " on kill";
	}

	public static ItemStack addEnchant(ItemStack item, Enchantment type, int level) {
		item.addUnsafeEnchantment(type, level);
		return item;
	}

	// killercreepr
	public static ItemStack create(Material mat) {
		return new ItemStack(mat);
	}

	public static ItemStack create(Material mat, String name) {
		ItemStack item = create(mat);
		ItemMeta meta = item.getItemMeta();
		if (meta == null)
			return item;

		meta.setDisplayName(ChatColorHelper.color(name));
		item.setItemMeta(meta);
		return item;
	}

	public static ItemStack create(Material mat, String name, int amount) {
		ItemStack item = create(mat, name);

		item.setAmount(amount);
		return item;
	}

	public static ItemStack create(Material mat, String name, List<String> lore) {
		ItemStack item = create(mat, name);
		ItemMeta meta = item.getItemMeta();
		if (meta == null)
			return item;
		meta.setLore(ChatColorHelper.colorList(lore));
		item.setItemMeta(meta);
		return item;
	}

	public static ItemStack create(Material mat, String name, String loreLine1) {
		ItemStack item = create(mat, name);
		ItemMeta meta = item.getItemMeta();
		if (meta == null)
			return item;
		List<String> loreList = new ArrayList<>();

		loreList.add(ChatColorHelper.color(loreLine1));

		meta.setLore(loreList);
		item.setItemMeta(meta);
		return item;
	}

	public static ItemStack create(Material mat, String name, String loreLine1, String loreLine2) {
		ItemStack item = create(mat, name);
		ItemMeta meta = item.getItemMeta();
		if (meta == null)
			return item;
		List<String> loreList = new ArrayList<>();

		loreList.add(ChatColorHelper.color(loreLine1));
		loreList.add(ChatColorHelper.color(loreLine2));

		meta.setLore(loreList);
		item.setItemMeta(meta);
		return item;
	}

	public static ItemStack create(Material mat, String name, List<String> lore, int amount) {
		ItemStack item = create(mat, name, lore);

		item.setAmount(amount);

		return item;
	}

	public static ItemStack create(Material mat, String name, List<String> lore, boolean hideFlags) {
		ItemStack item = create(mat, name, lore);
		ItemMeta meta = item.getItemMeta();
		if (meta == null)
			return item;
		if (hideFlags)
			meta.addItemFlags(ItemFlag.values());
		else
			meta.removeItemFlags(ItemFlag.values());
		item.setItemMeta(meta);
		return item;
	}

	public static ItemStack create(Material mat, String name, List<String> lore, boolean hideFlags, boolean isGlowing) {
		ItemStack item = create(mat, name, lore, hideFlags);
		return setGlowing(item, isGlowing);
	}

	// Natowski
//	public static ItemStack createStainedClay() {
//		return new ItemStack(Material.STAINED_CLAY, (short) id)
//	}


	public static ItemStack createMonsterEgg(EntityType entityType, int amount) {
		return new ItemStack(Material.MONSTER_EGG, amount, entityType.getTypeId());
	}

	public static ItemStack createMonsterEgg(EntityType entityType, int amount, String displayName) {
		ItemStack itemStack = createMonsterEgg(entityType, amount);
		ItemMeta itemMeta = itemStack.getItemMeta();

		itemMeta.setDisplayName(ChatColorHelper.color(displayName));
		itemStack.setItemMeta(itemMeta);

		return itemStack;
	}

	public static ItemStack createSkullHead(int amount, SkullType skullType) {
		return new ItemStack(Material.SKULL_ITEM, 1, (short) skullType.ordinal());
	}

	public static ItemStack createSkullHead(int amount, SkullType skullType, String displayName) {
		ItemStack itemStack = createSkullHead(amount, skullType);
		SkullMeta skullMeta = (SkullMeta) itemStack.getItemMeta();

		skullMeta.setDisplayName(ChatColorHelper.color(displayName));
		itemStack.setItemMeta(skullMeta);

		return itemStack;
	}

	public static ItemStack createSkullHead(int amount, SkullType skullType, String displayName, List<String> lore) {
		ItemStack itemStack = createSkullHead(amount, skullType, displayName);
		SkullMeta skullMeta = (SkullMeta) itemStack.getItemMeta();

		skullMeta.setDisplayName(ChatColorHelper.color(displayName));
		skullMeta.setLore(ChatColorHelper.colorList(lore));
		itemStack.setItemMeta(skullMeta);

		return itemStack;
	}

	public static ItemStack createSkullHeadPlayer(int amount, String owner) {
		ItemStack itemStack = new ItemStack(Material.SKULL_ITEM, amount, (short) SkullType.PLAYER.ordinal());
		SkullMeta skullMeta = (SkullMeta) itemStack.getItemMeta();

		skullMeta.setOwner(owner);
		itemStack.setItemMeta(skullMeta);

		return itemStack;
	}

	public static ItemStack createSkullHeadPlayer(int amount, String owner, String displayName) {
		ItemStack itemStack = createSkullHeadPlayer(amount, owner);
		SkullMeta skullMeta = (SkullMeta) itemStack.getItemMeta();

		skullMeta.setDisplayName(ChatColorHelper.color(displayName));
		itemStack.setItemMeta(skullMeta);

		return itemStack;
	}

	public static ItemStack createSkullHeadPlayer(int amount, String owner, String displayName, List<String> lore) {
		ItemStack itemStack = createSkullHeadPlayer(amount, owner, displayName);
		SkullMeta skullMeta = (SkullMeta) itemStack.getItemMeta();

		skullMeta.setLore(ChatColorHelper.colorList(lore));
		itemStack.setItemMeta(skullMeta);

		return itemStack;
	}
	
	public static ItemStack createSkullTexture(String textureUrl) {
		ItemStack itemStack = new ItemStack(Material.SKULL_ITEM, 1, (short) 3);
		SkullMeta skullMeta = (SkullMeta) itemStack.getItemMeta();
		GameProfile profile = new GameProfile(UUID.randomUUID(), null);
		profile.getProperties().put("textures", new Property("textures", textureUrl));
		Field profileField = null;
		try {
			profileField = skullMeta.getClass().getDeclaredField("profile");
			profileField.setAccessible(true);
			profileField.set(skullMeta, profile);
		} catch (NoSuchFieldException | IllegalArgumentException | IllegalAccessException e) {
			e.printStackTrace();
		}
		itemStack.setItemMeta(skullMeta);
		return itemStack;
	}
	
	public static ItemStack createSkullTexture(String textureUrl, String displayName) {
		return setDetails(createSkullTexture(textureUrl), displayName);
	}
	public static ItemStack createSkullTexture(String textureUrl, String displayName, String... lore) {
		return setDetails(createSkullTexture(textureUrl), displayName, lore);
	}

	public static ItemStack createDye(DyeColor color) {
		Dye dye = new Dye();
		dye.setColor(color);

		return dye.toItemStack();
	}

	public static ItemStack createDye(DyeColor color, int amount) {
		ItemStack dyeItem = createDye(color);

		dyeItem.setAmount(amount);

		return dyeItem;
	}

	public static ItemStack createDye(DyeColor color, int amount, String displayName) {
		ItemStack dyeItem = createDye(color, amount);
		ItemMeta dyeItemMeta = dyeItem.getItemMeta();

		dyeItemMeta.setDisplayName(ChatColorHelper.color(displayName));
		dyeItem.setItemMeta(dyeItemMeta);

		return dyeItem;
	}

	public static ItemStack createDye(DyeColor color, int amount, String displayName, List<String> lore) {
		ItemStack dyeItem = createDye(color, amount, displayName);
		ItemMeta dyeItemMeta = dyeItem.getItemMeta();

		dyeItemMeta.setLore(ChatColorHelper.colorList(lore));
		dyeItem.setItemMeta(dyeItemMeta);

		return dyeItem;
	}

	public static ItemStack createColoredArmor(Material armorPiece, Color color) {
		ItemStack leatherArmor = new ItemStack(armorPiece);
		LeatherArmorMeta leatherArmorMeta = (LeatherArmorMeta) leatherArmor.getItemMeta();

		leatherArmorMeta.setColor(color);
		leatherArmor.setItemMeta(leatherArmorMeta);

		return leatherArmor;
	}

	public static ItemStack createColoredArmor(Material armorPiece, Color color, String displayName) {
		ItemStack leatherArmor = createColoredArmor(armorPiece, color);
		LeatherArmorMeta leatherArmorMeta = (LeatherArmorMeta) leatherArmor.getItemMeta();

		leatherArmorMeta.setDisplayName(ChatColorHelper.color(displayName));
		leatherArmor.setItemMeta(leatherArmorMeta);

		return leatherArmor;
	}

	public static ItemStack createColoredArmor(Material armorPiece, Color color, String displayName, List<String> lore) {
		ItemStack leatherArmor = createColoredArmor(armorPiece, color, displayName);
		LeatherArmorMeta leatherArmorMeta = (LeatherArmorMeta) leatherArmor.getItemMeta();

		leatherArmorMeta.setLore(ChatColorHelper.colorList(lore));
		leatherArmor.setItemMeta(leatherArmorMeta);

		return leatherArmor;
	}

	public static ItemStack createColoredArmor(Material armorPiece, String hexCode) {
		ItemStack leatherArmor = new ItemStack(armorPiece);
		LeatherArmorMeta leatherArmorMeta = (LeatherArmorMeta) leatherArmor.getItemMeta();

		if (hexCode != null) {
			Color color = hexToColor(hexCode);

			if (color != null) {
				leatherArmorMeta.setColor(color);
				leatherArmor.setItemMeta(leatherArmorMeta);
			}
		}

		return leatherArmor;
	}
	
	public static ItemStack createColoredArmor(Material armorPiece, String hexCode, String displayName) {
		ItemStack leatherArmor = new ItemStack(armorPiece);
		
		if (hexCode != null) {
			Color color = hexToColor(hexCode);
			
			if (color != null) {
				leatherArmor = createColoredArmor(armorPiece, color, displayName);
			}
		}
		
		return leatherArmor;
	}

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

	public static ItemStack createPotionItem(PotionEffect effect, boolean splashable, boolean overrideSameEffect) {
		ItemStack potionItem = new ItemStack(Material.POTION, 1);
		PotionMeta potionMeta = (PotionMeta) potionItem.getItemMeta();

		potionMeta.addCustomEffect(effect, overrideSameEffect);
		potionItem.setItemMeta(potionMeta);

		Potion pot = new Potion(getPotionTypeFromEffect(effect));
		if (splashable) pot.setSplash(true);
		pot.apply(potionItem);


		return potionItem;
	}

	private static PotionType getPotionTypeFromEffect(PotionEffect effect) {
        PotionEffectType type = effect.getType();
        if (type.equals(JUMP)) {return PotionType.JUMP;
        } else if (type.equals(SPEED)) {return PotionType.SPEED;
        } else if (type.equals(REGENERATION)) {return PotionType.REGEN;
        } else if (type.equals(FIRE_RESISTANCE)) {return PotionType.FIRE_RESISTANCE;
        } else if (type.equals(INCREASE_DAMAGE)) {return PotionType.STRENGTH;
        } else if (type.equals(DAMAGE_RESISTANCE)) {return PotionType.NIGHT_VISION;
		}
        return PotionType.WATER; // Fallback to water if no matching type is found
    }

	public static String getRomanNumeral(int number) {
		switch (number) {
			case 1: return "I";
			case 2: return "II";
			case 3: return "III";
			case 4: return "IV";
			case 5: return "V";
			case 6: return "VI";
			case 7: return "VII";
			case 8: return "VIII";
			case 9: return "IX";
			case 10: return "X";
			default: return "" + number; // Fallback for numbers > 10
		}
	}

	/** The name Minecraft shows for an effect ("Slowness", where the API says SLOW). */
	public static String getPotionEffectName(PotionEffectType type) {
		switch (type.getName()) {
			case "SLOW": return "Slowness";
			case "SLOW_DIGGING": return "Mining Fatigue";
			case "FAST_DIGGING": return "Haste";
			case "INCREASE_DAMAGE": return "Strength";
			case "JUMP": return "Jump Boost";
			case "CONFUSION": return "Nausea";
			case "DAMAGE_RESISTANCE": return "Resistance";
			case "HARM": return "Instant Damage";
			case "HEAL": return "Instant Health";
			default:
				StringBuilder name = new StringBuilder();
				for (String word : type.getName().toLowerCase().split("_")) {
					if (word.isEmpty()) continue;
					if (name.length() > 0) name.append(' ');
					name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
				}
				return name.toString();
		}
	}

	/** Effects the client shows in red. Everything else is blue, like in the vanilla potion tooltip. */
	private static boolean isHarmfulPotionEffect(PotionEffectType type) {
		switch (type.getName()) {
			case "SLOW":
			case "SLOW_DIGGING":
			case "HARM":
			case "CONFUSION":
			case "BLINDNESS":
			case "HUNGER":
			case "WEAKNESS":
			case "POISON":
			case "WITHER":
				return true;
			default:
				return false;
		}
	}

	/**
	 * The line a potion tooltip has for an effect, styled like vanilla: "Speed II (0:30)", blue when the
	 * effect is helpful and red when it is harmful. Level I and instant effects have no duration or level
	 * shown, and so do levels above X (the Bomb's Instant Damage 1001 would only read as noise).
	 */
	public static String getPotionEffectLine(PotionEffect effect) {
		StringBuilder line = new StringBuilder(isHarmfulPotionEffect(effect.getType()) ? "&c" : "&9");
		line.append(getPotionEffectName(effect.getType()));

		if (effect.getAmplifier() >= 1 && effect.getAmplifier() <= 9)
			line.append(' ').append(getRomanNumeral(effect.getAmplifier() + 1));

		int seconds = effect.getDuration() / 20;
		if (effect.getDuration() > 20)
			line.append(String.format(" (%d:%02d)", seconds / 60, seconds % 60));

		return ChatColorHelper.color(line.toString());
	}

	/** Hides the effect info the client builds by itself on a potion, with nothing written in its place. */
	public static ItemStack hidePotionEffects(ItemStack potion) {
		ItemMeta meta = potion.getItemMeta();
		meta.addItemFlags(ItemFlag.HIDE_POTION_EFFECTS);
		potion.setItemMeta(meta);
		return potion;
	}

	/**
	 * Hides the effect info the client builds by itself on a potion and writes it as lore instead, above the
	 * lore the item already has. Newer clients show the item's own effect and the one of its base potion
	 * type next to each other, so the same effect would be listed twice.
	 */
	public static ItemStack showPotionEffects(ItemStack potion, PotionEffect... effects) {
		ItemMeta meta = potion.getItemMeta();
		meta.addItemFlags(ItemFlag.HIDE_POTION_EFFECTS);

		List<String> lore = new ArrayList<>();
		for (PotionEffect effect : effects)
			lore.add(getPotionEffectLine(effect));
		if (meta.hasLore())
			lore.addAll(meta.getLore());

		meta.setLore(lore);
		potion.setItemMeta(meta);
		return potion;
	}

	/** Same as the other overload, for the custom effects the potion already carries. */
	public static ItemStack showPotionEffects(ItemStack potion) {
		PotionMeta meta = (PotionMeta) potion.getItemMeta();
		return showPotionEffects(potion, meta.getCustomEffects().toArray(new PotionEffect[0]));
	}

	public static ItemStack setUnbreakable(ItemStack item) {
		ItemMeta meta = item.getItemMeta();
		meta.spigot().setUnbreakable(true);
		item.setItemMeta(meta);

		return item;
	}

	public static ItemStack setBreakable(ItemStack item) {
		ItemMeta meta = item.getItemMeta();
		meta.spigot().setUnbreakable(false);
		item.setItemMeta(meta);

		return item;
	}

	public static ItemStack setGlowing(ItemStack item, boolean glowing) {
		if (item == null)
			return null;
		ItemMeta meta = item.getItemMeta();
		if (meta == null)
			return item;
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

	public static ItemStack setHideFlags(ItemStack item, boolean hide) {
		if (item == null)
			return null;
		ItemMeta meta = item.getItemMeta();
		if (meta == null)
			return item;
		if (hide) {
			meta.addItemFlags(ItemFlag.values());
		} else {
			meta.removeItemFlags(ItemFlag.values());
		}
		item.setItemMeta(meta);
		return item;
	}

	/**
	 * Hides the vanilla "Effect Name (m:ss)" tooltip line(s) a potion shows by default - for spots
	 * (like the Flag Wars shop) where the item's own lore already states its effect and duration,
	 * so the vanilla line would just be redundant.
	 */
	public static ItemStack hidePotionEffectLore(ItemStack item) {
		if (item == null)
			return null;
		ItemMeta meta = item.getItemMeta();
		if (meta == null)
			return item;
		meta.addItemFlags(ItemFlag.HIDE_POTION_EFFECTS);
		item.setItemMeta(meta);
		return item;
	}

	public static ItemStack setLore(ItemStack item, List<String> lore) {
		if (item == null)
			return null;
		ItemMeta meta = item.getItemMeta();
		if (meta == null)
			return item;
		meta.setLore(lore);
		item.setItemMeta(meta);
		return item;
	}

	public static ItemStack setColor(ItemStack item, Color color) {
		if (isAirOrNull(item))
			return item;
		ItemMeta meta = item.getItemMeta();
		if (meta instanceof LeatherArmorMeta) {
			LeatherArmorMeta m = (LeatherArmorMeta) meta;
			m.setColor(color);
		} else if (meta instanceof FireworkEffectMeta) {
			FireworkEffectMeta m = (FireworkEffectMeta) meta;
			m.setEffect(FireworkEffect.builder().withColor(color).build());
		}
		item.setItemMeta(meta);
		return item;
	}

	public static void addRightClickMessage(ItemStack item) {
		ItemMeta itemMeta = item.getItemMeta();

		if (itemMeta.hasDisplayName()) {
			String name = itemMeta.getDisplayName();
			itemMeta.setDisplayName(ChatColorHelper.color( name + " &7(Right Click)"));
			item.setItemMeta(itemMeta);
		}
	}

	public static boolean isAirOrNull(ItemStack item) {
		return item == null || item.getType() == Material.AIR;
	}

	public static boolean isType(ItemStack item, Material mat) {
		return !isAirOrNull(item) && item.getType() == mat;
	}

	public static ItemStack getNextPageItem() {
		return ItemHelper.createSkullTexture(
				"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMTliZjMyOTJlMTI2YTEwNWI1NGViYTcxM2FhMWIxNTJkNTQxYTFkODkzODgyOWM1NjM2NGQxNzhlZDIyYmYifX19",
				"&7Next Page"
		);
	}
	public static ItemStack getPreviousPageItem() {
		return ItemHelper.createSkullTexture(
				"eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYmQ2OWUwNmU1ZGFkZmQ4NGU1ZjNkMWMyMTA2M2YyNTUzYjJmYTk0NWVlMWQ0ZDcxNTJmZGM1NDI1YmMxMmE5In19fQ==",
				"&7Previous Page"
		);
	}
	public static ItemStack getGoBackItem() {
		return ItemHelper.setDetails(new ItemStack(Material.ARROW), "&7Go back");
	}
	public static ItemStack getGlassFiller() {
		return ItemHelper.setDetails(new ItemStack(Material.STAINED_GLASS_PANE, 1, (short) 7), " ");
	}

    public enum StainedClayColor {
		WHITE(0),
		ORANGE(1),
		MAGENTA(2),
		LIGHT_BLUE(3),
		YELLOW(4),
		LIME(5),
		PINK(6),
		GRAY(7),
		LIGHT_GRAY(8),
		CYAN(9),
		PURPLE(10),
		BLUE(11),
		BROWN(12),
		GREEN(13),
		RED(14),
		BLACK(15);

		private final int colorCode;

		StainedClayColor(int colorCode) {
			this.colorCode = colorCode;
		}

		public int getColorCode() {
			return colorCode;
		}
	}

	// Convert hex code to Color
	private static Color hexToColor(String hexCode) {
		try {
			// Remove # if present
			if (hexCode.startsWith("#")) {
				hexCode = hexCode.substring(1);
			}

			// Parse hexadecimal to integer
			int rgb = Integer.parseInt(hexCode, 16);

			// Extract individual color components
			int r = (rgb >> 16) & 0xFF;
			int g = (rgb >> 8) & 0xFF;
			int b = rgb & 0xFF;

			return Color.fromRGB(r, g, b);
		} catch (NumberFormatException e) {
			// Handle invalid hex code
			e.printStackTrace();
			return null;
		}
	}

	/**
	 * Format a double for display.
	 * Converts the double to an integer if it's a whole number.
	 *
	 * @param value The double to be formatted.
	 * @return A formatted string representation of the double value.
	 */
	private static final UUID ATTACK_DAMAGE_MODIFIER_UUID = UUID.fromString("4c7a1f5e-2d3b-4e8a-9f6c-1b2d3e4f5a6b");

	/**
	 * Replaces the item's attack damage bonus by writing its AttributeModifiers NBT, as 1.8 has no Attribute API.
	 * The amount is added on top of the player's base damage of 1, like the +4 a wooden sword gives by default
	 * (5 damage in total). The item is changed in place, and Bukkit's ItemMeta keeps the modifier through later
	 * name, lore and enchant changes.
	 */
	public static ItemStack setAttackDamage(ItemStack item, double amount) {
		net.minecraft.server.v1_8_R3.ItemStack nmsItem = org.bukkit.craftbukkit.v1_8_R3.inventory.CraftItemStack.asNMSCopy(item);
		net.minecraft.server.v1_8_R3.NBTTagCompound tag =
				nmsItem.hasTag() ? nmsItem.getTag() : new net.minecraft.server.v1_8_R3.NBTTagCompound();

		net.minecraft.server.v1_8_R3.NBTTagCompound modifier = new net.minecraft.server.v1_8_R3.NBTTagCompound();
		modifier.setString("AttributeName", "generic.attackDamage");
		modifier.setString("Name", "generic.attackDamage");
		modifier.setDouble("Amount", amount);
		modifier.setInt("Operation", 0);
		modifier.setLong("UUIDMost", ATTACK_DAMAGE_MODIFIER_UUID.getMostSignificantBits());
		modifier.setLong("UUIDLeast", ATTACK_DAMAGE_MODIFIER_UUID.getLeastSignificantBits());

		net.minecraft.server.v1_8_R3.NBTTagList modifiers = new net.minecraft.server.v1_8_R3.NBTTagList();
		modifiers.add(modifier);
		tag.set("AttributeModifiers", modifiers);
		nmsItem.setTag(tag);

		item.setItemMeta(org.bukkit.craftbukkit.v1_8_R3.inventory.CraftItemStack.getItemMeta(nmsItem));
		return item;
	}

	public static String formatDouble(double value) {
		return (value % 1 == 0) ? String.valueOf((int) value) : String.valueOf(value);
	}

	/**
	 * The Flag Wars icon: a banner with a blue base. Every GUI and NPC that shows Flag Wars uses this one, so the
	 * flag is always the same blue (a plain banner has no base color set and shows up black).
	 */
	public static ItemStack createFlagWarsBanner() {
		ItemStack banner = new ItemStack(Material.BANNER);
		BannerMeta meta = (BannerMeta) banner.getItemMeta();
		meta.setBaseColor(DyeColor.BLUE);
		banner.setItemMeta(meta);
		return banner;
	}
}
