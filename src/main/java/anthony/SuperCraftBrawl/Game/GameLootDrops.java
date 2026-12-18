package anthony.SuperCraftBrawl.Game;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.util.ItemHelper;
import net.minecraft.server.v1_8_R3.EntityItem;

public enum GameLootDrops {

	// COMMON:
	SLOWNESS(Rarity.COMMON), SLOWBALLS(Rarity.COMMON), BLOOPER(Rarity.COMMON), ZOMBIE_EGG(Rarity.COMMON),
	SKELE_EGG(Rarity.COMMON), MILK(Rarity.COMMON), SLIME_EGG(Rarity.COMMON), SILVERFISH_EGG(Rarity.COMMON),

	// UNCOMMON:
	NUKE(Rarity.UNCOMMON), SPEED2(Rarity.UNCOMMON), INSTAGIB(Rarity.UNCOMMON), BAZOOKA(Rarity.UNCOMMON),
	WITCH_EGG(Rarity.UNCOMMON), CREEPER_EGG(Rarity.UNCOMMON), FIRE_FLOWER(Rarity.UNCOMMON),
	CAVE_SPIDER_EGG(Rarity.UNCOMMON), SNOWBALL_LAUNCHER(Rarity.UNCOMMON),

	// RARE:
	HEALTH2(Rarity.RARE), BROOMS(Rarity.RARE), HAMMER(Rarity.RARE), ENDER_PEARL(Rarity.RARE),
	GOLDEN_APPLE(Rarity.RARE),
	PRESENT(Rarity.UNCOMMON), // Christmas, opens into 2 more items (it stays here so the order of the drops doesn't change)

	// LEGENDARY:
	BOMB(Rarity.LEGENDARY), NOTCH_APPLE(Rarity.LEGENDARY), EXTRA_LIFE(Rarity.LEGENDARY);

	// The Snowball Launcher's item amount is its uses left
	public static final int SNOWBALL_LAUNCHER_USES = 3;

	// What a Slowball gives to the player it hits, whoever threw it
	public static final PotionEffect SLOWBALL_EFFECT = new PotionEffect(PotionEffectType.SLOW, 3 * 20, 2);
	// The Present's name (colored &c&l on the item) - what isPresent matches
	private static final String PRESENT_NAME = "Present";

	// The BOMB is an Instant Damage splash potion with this absurd amplifier - what isBomb matches
	private static final int BOMB_AMPLIFIER = 1000;

	/** Whether a thrown splash potion is the BOMB loot drop. */
	public static boolean isBomb(ThrownPotion potion) {
		for (PotionEffect effect : potion.getEffects()) {
			if (effect.getType().equals(PotionEffectType.HARM) && effect.getAmplifier() >= BOMB_AMPLIFIER)
				return true;
		}
		return false;
	}

	private static final Random RANDOM = new Random();

	private Rarity r;

	GameLootDrops(Rarity r) {
		this.r = r;
	}

	public Rarity getRarity() {
		return this.r;
	}

	/*
	 * A random lightning drop out of the enabled ones (all of them when none are enabled). A rarity is rolled
	 * first, out of the rarities that have an enabled item, so disabling a whole rarity doesn't stop drops.
	 */
	public static GameLootDrops getDrop(Set<GameLootDrops> enabled) {
		if (enabled.isEmpty()) enabled = EnumSet.allOf(GameLootDrops.class);

		Map<Rarity, List<GameLootDrops>> byRarity = new EnumMap<>(Rarity.class);
		for (GameLootDrops drop : enabled) {
			byRarity.computeIfAbsent(drop.r, k -> new ArrayList<>()).add(drop);
		}

		int total = 0;
		for (Rarity rarity : byRarity.keySet()) total += rarity.getChance();

		int roll = RANDOM.nextInt(total);
		for (Map.Entry<Rarity, List<GameLootDrops>> entry : byRarity.entrySet()) {
			roll -= entry.getKey().getChance();
			if (roll < 0) {
				List<GameLootDrops> drops = entry.getValue();
				return drops.get(RANDOM.nextInt(drops.size()));
			}
		}
		return values()[0]; // unreachable: roll < total
	}

	/** Whether this is the Christmas Present (a single-use item that opens into 2 more drops, see openPresent). */
	public static boolean isPresent(ItemStack item) {
		if (item == null || item.getType() != Material.TRAPPED_CHEST) return false;
		if (!item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) return false;
		// Exact name: the Present class' own Defensive Gift is a trapped chest too
		return ChatColor.stripColor(item.getItemMeta().getDisplayName()).equals(PRESENT_NAME);
	}

	/*
	 * What opening a Present gives: one COMMON/UNCOMMON drop and one RARE/LEGENDARY drop, each rolled like a normal
	 * drop (so Common is likelier than Uncommon, Rare than Legendary). They come out of the enabled items, and never
	 * another Present.
	 */
	public static ItemStack[] openPresent(Set<GameLootDrops> enabled) {
		return openPresent(enabled, EnumSet.noneOf(GameLootDrops.class));
	}

	/** Like openPresent, but never gives the excluded drops (the Grinch's fake Present has no fake Witch Pokeball). */
	public static ItemStack[] openPresent(Set<GameLootDrops> enabled, Set<GameLootDrops> excluded) {
		return new ItemStack[] {
				getPresentDrop(enabled, excluded, Rarity.COMMON, Rarity.UNCOMMON).getItem(),
				getPresentDrop(enabled, excluded, Rarity.RARE, Rarity.LEGENDARY).getItem()
		};
	}

	private static GameLootDrops getPresentDrop(Set<GameLootDrops> enabled, Set<GameLootDrops> excluded, Rarity first,
			Rarity second) {
		Set<GameLootDrops> pool = EnumSet.noneOf(GameLootDrops.class);
		Set<GameLootDrops> everything = EnumSet.noneOf(GameLootDrops.class);

		for (GameLootDrops drop : values()) {
			if (drop == PRESENT || excluded.contains(drop) || (drop.r != first && drop.r != second)) continue;
			everything.add(drop);
			if (enabled.isEmpty() || enabled.contains(drop)) pool.add(drop);
		}

		// None of these rarities is enabled: like getDrop, the settings don't stop the item from being given
		return getDrop(pool.isEmpty() ? everything : pool);
	}

    /** How long a lightning drop (real or the Grinch's fake) lies on the ground before it despawns: 10 minutes. */
    public static final int DESPAWN_AFTER_TICKS = 10 * 60 * 20;

    private static final Field ITEM_AGE = findItemAge();

    private static Field findItemAge() {
        try {
            Field field = EntityItem.class.getDeclaredField("age");
            field.setAccessible(true);
            return field;
        } catch (Throwable t) {
            return null; // the drop keeps the server's own despawn time then
        }
    }

    /**
     * Makes this dropped item despawn after {@link #DESPAWN_AFTER_TICKS} instead of the server's own time (5 minutes
     * unless item-despawn-rate was changed). The server removes an item when its age reaches its despawn rate, so
     * the age is started that far below zero: it is still the server that removes it, with nothing here that could
     * be left running, and it is the same length whatever the rate is set to.
     */
    public static void setDespawnTime(Item item) {
        if (ITEM_AGE == null || item == null) return;
        try {
            EntityItem handle = (EntityItem) ((CraftEntity) item).getHandle();
            ITEM_AGE.setInt(handle, handle.world.spigotConfig.itemDespawnRate - DESPAWN_AFTER_TICKS);
        } catch (Throwable ignored) {
            // The drop keeps the server's own despawn time
        }
    }

    public static boolean isLootDropItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return false;
        if (!item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) return false;

        String itemName = ChatColor.stripColor(item.getItemMeta().getDisplayName());

        for (GameLootDrops drop : GameLootDrops.values()) {
            ItemStack dropItem = drop.getItem();

            if (dropItem == null) continue;
            if (!dropItem.hasItemMeta() || !dropItem.getItemMeta().hasDisplayName()) continue;

            String dropName = ChatColor.stripColor(dropItem.getItemMeta().getDisplayName());

            if (item.getType() == dropItem.getType()
                    && item.getDurability() == dropItem.getDurability()
                    && itemName.equalsIgnoreCase(dropName)) {
                return true;
            }
        }

        return false;
    }

    /** Which lightning drop this item is (matched like isLootDropItem), or null if it isn't one. */
    public static GameLootDrops fromItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return null;
        if (!item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) return null;

        String itemName = ChatColor.stripColor(item.getItemMeta().getDisplayName());

        for (GameLootDrops drop : GameLootDrops.values()) {
            ItemStack dropItem = drop.getItem();
            if (dropItem == null || !dropItem.hasItemMeta() || !dropItem.getItemMeta().hasDisplayName()) continue;

            if (item.getType() == dropItem.getType()
                    && item.getDurability() == dropItem.getDurability()
                    && itemName.equalsIgnoreCase(ChatColor.stripColor(dropItem.getItemMeta().getDisplayName()))) {
                return drop;
            }
        }
        return null;
    }

    /** Whether this item's amount is more than a slot normally holds (the Snowball Launcher: 3 uses on a 1-stack item). */
    public static boolean isOversizedStack(ItemStack item) {
        return item != null && item.getAmount() > item.getMaxStackSize();
    }

    /*
     * Gives a drop to the player, false if they have no room. addItem would split an oversized stack into several
     * single items (the Snowball Launcher's uses are its amount), so those go whole into the first free slot.
     */
    public static boolean giveToPlayer(Player player, ItemStack item) {
        PlayerInventory inventory = player.getInventory();
        if (!isOversizedStack(item)) return inventory.addItem(item).isEmpty();

        for (int slot = 0; slot < 36; slot++) { // the hotbar, then the rest of the inventory (not the armor slots)
            if (inventory.getItem(slot) == null) {
                inventory.setItem(slot, item);
                return true;
            }
        }
        return false;
    }

	public ItemStack getItem() {
	    ItemStack item = null;

	    switch (this) {
	        // ===== COMMON =====
	        case SLOWNESS:
	            item = ItemHelper.createPotionItem(PotionType.SLOWNESS, 1, 15, true, true, true);
	            ItemHelper.setDetails(item, "&8&lSLOWNESS II &7(15 sec)", "", "&7&lCOMMON");
	            ItemHelper.showPotionEffects(item);
	            break;

	        case SLOWBALLS:
	            item = ItemHelper.setDetails(new ItemStack(Material.SNOW_BALL, 8),
	                    "&f&lSLOWBALLS",
	                    "&7Apply &3&o" + ItemHelper.getPotionEffectName(SLOWBALL_EFFECT.getType()) + "&r &e"
	                    + (SLOWBALL_EFFECT.getAmplifier() + 1) + " &7for &e" + SLOWBALL_EFFECT.getDuration() / 20 + "s",
	                    "", "&7&lCOMMON");
	            break;

	        case BLOOPER:
	            item = ItemHelper.setDetails(new ItemStack(Material.RABBIT_FOOT),
	                    "&e&lBLOOPER",
	                    "&7Give Blindness or Nausea to an enemy", "", "&7&lCOMMON");
	            break;

	        case ZOMBIE_EGG:
	            item = ItemHelper.createMonsterEgg(EntityType.ZOMBIE, 1);
	            ItemHelper.setDetails(item, "&2&lZOMBIE POKEBALL", "&7Spawns an armored Zombie", "", "&7&lCOMMON");
	            break;

	        case SKELE_EGG:
	            item = ItemHelper.createMonsterEgg(EntityType.SKELETON, 1);
	            ItemHelper.setDetails(item, "&7&lSKELETON POKEBALL", "&7Spawns a Skeleton with Punch 2", "", "&7&lCOMMON");
	            break;

	        case MILK:
	            item = ItemHelper.setDetails(new ItemStack(Material.MILK_BUCKET),
	                    "&f&lMILK",
	                    "&7Removes fire and all negative effects", "", "&7&lCOMMON");
	            break;
	            
	        case SLIME_EGG:
	        	item = ItemHelper.createMonsterEgg(EntityType.SLIME, 1);
	            ItemHelper.setDetails(item, "&2&lSLIME POKEBALL", "&7Spawns a big Slime", "", "&7&lCOMMON");
	            break;

			case SILVERFISH_EGG:
				item = ItemHelper.createMonsterEgg(EntityType.SILVERFISH, 1);
				ItemHelper.setDetails(item, "&7&lSILVERFISH POKEBALL", "&7Spawns 3 Silverfish", "", "&7&lCOMMON");
				break;

	        // ===== UNCOMMON =====
			case NUKE:
				item = ItemHelper.setDetails(new ItemStack(Material.TNT),
						"&4&lNUKE",
						"&7Spawn TNTs where you're looking",
						"",
						"&2&lUNCOMMON");
				ItemHelper.setGlowing(item, true);
				break;

	        case SPEED2:
	            item = ItemHelper.createPotionItem(PotionType.SPEED, 1, 30, true, true, true);
	            ItemHelper.setDetails(item, "&b&lSPEED II &7(30 sec)", "", "&2&lUNCOMMON");
	            ItemHelper.showPotionEffects(item);
	            break;

	        case INSTAGIB:
	            item = ItemHelper.setDetails(new ItemStack(Material.GOLD_HOE, 5, (short) 1),
	                    "&e&lINSTAGIB",
	                    "&7Do damage and send your enemies to the sky!", "", "&2&lUNCOMMON");
	            break;

	        case BAZOOKA:
	            item = ItemHelper.setDetails(new ItemStack(Material.DIAMOND_HOE, 3, (short) 1),
	                    "&b&lBAZOOKA",
	                    "&7Explode the area it lands", "", "&2&lUNCOMMON");
	            ItemHelper.setHideFlags(item, true);
	            break;

	        case WITCH_EGG:
	            item = ItemHelper.createMonsterEgg(EntityType.WITCH, 1);
	            ItemHelper.setDetails(item, "&5&lWITCH POKEBALL", "&7Spawns a Witch to help you", "", "&2&lUNCOMMON");
	            break;

	        case CREEPER_EGG:
	            item = ItemHelper.createMonsterEgg(EntityType.CREEPER, 1);
	            ItemHelper.setDetails(item,
	                    "&a&lCREEPER POKEBALL",
	                    "&7Spawns a Creeper",
	                    "&7Be careful!", "", "&2&lUNCOMMON");
	            break;
	            
	        case FIRE_FLOWER:
	        	 item = ItemHelper.setDetails(new ItemStack(Material.RED_ROSE, 3),
		                    "&c&lFIRE &e&lFLOWER",
		                    "&7Throw a fire flower at an enemy to set", "&7them on fire!", "", "&2&lUNCOMMON");
	        	 break;

			case CAVE_SPIDER_EGG:
				item = ItemHelper.createMonsterEgg(EntityType.CAVE_SPIDER, 1);
				ItemHelper.setDetails(item, "&c&lCAVE SPIDER POKEBALL", "&7Spawns a Cave Spider",
						"", "&2&lUNCOMMON");
				break;

			case SNOWBALL_LAUNCHER:
				item = ItemHelper.setDetails(new ItemStack(Material.IRON_BARDING, SNOWBALL_LAUNCHER_USES),
						"&f&lSNOWBALL LAUNCHER",
						"&7Fire a burst of 3 snowballs that", "&7launch enemies back and up!", "", "&2&lUNCOMMON");
				break;

	        // ===== RARE =====
	        case HEALTH2:
	            item = ItemHelper.createPotionItem(PotionType.INSTANT_HEAL, 1, 0, true, true, true);
	            ItemHelper.setDetails(item, "&c&lHEALING II", "", "&9&lRARE");
	            ItemHelper.showPotionEffects(item);
	            break;

	        case BROOMS:
	            item = ItemHelper.setDetails(new ItemStack(Material.WHEAT, 4),
	                    "&5&lBROOM",
	                    "&7Sends you up and saves you from the void", "", "&9&lRARE");
	            break;

	        case HAMMER:
	            item = ItemHelper.setDetails(new ItemStack(Material.IRON_SWORD, 1, (short) 250),
	                    "&d&lHAMMER", "", "&9&lRARE");
	            item.addUnsafeEnchantment(Enchantment.KNOCKBACK, 10);
	            break;

	        case ENDER_PEARL:
	            item = ItemHelper.setDetails(new ItemStack(Material.ENDER_PEARL),
	                    "&5&lENDER PEARL", "", "&9&lRARE");
	            break;

	        case GOLDEN_APPLE:
	            item = ItemHelper.setDetails(new ItemStack(Material.GOLDEN_APPLE),
	                    "&6&lGOLDEN APPLE", "", "&9&lRARE");
	            break;

	        case PRESENT:
	            item = ItemHelper.setDetails(new ItemStack(Material.TRAPPED_CHEST),
	                    "&c&l" + PRESENT_NAME,
	                    "&7Receive 2 items:",
	                    "&7- 1 Common or &2Uncommon",
	                    "&7- 1 &9Rare &7or &6Legendary",
	                    "", "&2&lUNCOMMON");
	            break;

	        // ===== LEGENDARY =====
	        case BOMB:
	            item = ItemHelper.createPotionItem(PotionType.INSTANT_DAMAGE, BOMB_AMPLIFIER, 0, true, true, true);
	            ItemHelper.setDetails(item, "&4&lBOMB", "&7Be careful!", "&7Instantly kills... anyone", "", "&6&lLEGENDARY");
	            ItemHelper.hidePotionEffects(item);
	            break;

	        case NOTCH_APPLE:
	            item = ItemHelper.setDetails(new ItemStack(Material.GOLDEN_APPLE, 1, (short) 1),
	                    "&d&lNOTCH APPLE", "", "&6&lLEGENDARY");
	            break;

	        case EXTRA_LIFE:
	            item = ItemHelper.setDetails(new ItemStack(Material.PRISMARINE_SHARD),
	                    "&3&lEXTRA LIFE",
	                    "&7Receive an extra life", "", "&6&lLEGENDARY");
	            break;

	        default:
	            throw new IllegalStateException("getItem() not implemented for " + this.name());
	    }

	    return item;
	}

	// Shown as Common / Uncommon / Rare / Legendary (the item lore names). Chances are out of 100.
	public enum Rarity {
		COMMON("Common", "&7", 50), UNCOMMON("Uncommon", "&2", 35), RARE("Rare", "&9", 12),
		LEGENDARY("Legendary", "&6", 3);

		private final String name;
		private final String color;
		private final int chance;

		Rarity(String name, String color, int chance) {
			this.name = name;
			this.color = color;
			this.chance = chance;
		}

		public String getName() {
			return name;
		}

		public String getColor() {
			return color;
		}

		public int getChance() {
			return chance;
		}
	}
}
