package anthony.SuperCraftBrawl.cosmetics.all;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.cosmetics.ChestCosmetic;
import anthony.SuperCraftBrawl.christmas.ReindeerFlight;
import anthony.SuperCraftBrawl.cosmetics.Cosmetic;
import anthony.SuperCraftBrawl.cosmetics.CosmeticCategory;
import anthony.SuperCraftBrawl.cosmetics.CosmeticType;
import anthony.SuperCraftBrawl.cosmetics.CosmeticRegistry;
import anthony.SuperCraftBrawl.mysterychest.ChestRarity;
import anthony.util.ItemHelper;
import anthony.util.PathfinderGoalFollowPlayer;
import anthony.util.PathfinderHelper;
import net.md_5.bungee.api.ChatColor;
import net.minecraft.server.v1_8_R3.EntityInsentient;
import net.minecraft.server.v1_8_R3.EntityLiving;
import net.minecraft.server.v1_8_R3.PathfinderGoalSelector;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftLivingEntity;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Bat;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Horse;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Ocelot;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowman;
import org.bukkit.entity.Wolf;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PetCosmetics {

    private static final String RUDOLPH_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZWJkNDZiMzhiMjFiMzQyY2FmOTE3YWQ5Y2E0MmFmYjY4Mzg4YTU1OTFiY2M5YWRlZDFlOGUzNDZlMTg4OTAifX19";

    private PetCosmetics() {
    }

    public static void registerAll(Core main, CosmeticRegistry registry) {
        registry.register(snowman(main));
        registry.register(rudolph(main));

        // Won from MysteryChests
        registry.register(chick(main));
        registry.register(kitten(main));
        registry.register(mooshroomCalf(main));
        registry.register(spiritFoal(main));
        registry.register(babyPig(main));
        registry.register(bat(main));
        registry.register(babyWolf(main));
    }

    private static Cosmetic babyPig(Core main) {
        return new ChestPet(main, "baby_pig_pet", "Baby Pig Pet", "Piglet", ChestRarity.COMMON, EntityType.PIG,
                "&7A pink piglet that snorts", "&7along behind you.") {
        };
    }

    private static Cosmetic babyWolf(Core main) {
        return new ChestPet(main, "baby_wolf_pet", "Baby Wolf Pet", "Pup", ChestRarity.RARE, EntityType.WOLF,
                "&7A fluffy wolf pup that", "&7pads along at your heels.") {
            @Override
            protected void customize(LivingEntity pet) {
                Wolf wolf = (Wolf) pet;
                wolf.setAngry(false);
                wolf.setSitting(false);
            }
        };
    }

    private static Cosmetic bat(Core main) {
        return new ChestBat(main, "bat_pet", "Bat Pet", ChestRarity.UNCOMMON,
                "&7A little bat that flutters in", "&7circles around your head.");
    }

    /**
     * A bat that flutters around its owner. Bats ignore pathfinding, so this one is moved by hand every
     * tick: it never wanders off or hangs from a ceiling. Like the other pets it's only in the lobby,
     * and every entry is removed when it's unequipped, when the owner quits, and as soon as the bat or
     * the lobby is gone.
     */
    private static final class ChestBat extends ChestCosmetic {
        private final Map<UUID, Bat> bats = new HashMap<>();

        ChestBat(Core main, String id, String displayName, ChestRarity rarity, String... description) {
            super(main, CosmeticType.PET, id, displayName, rarity, ItemHelper.createMonsterEgg(EntityType.BAT, 1), description);
        }

        @Override
        public void onEquip(Player player) {
            removeBat(player);

            Bat bat = (Bat) player.getWorld().spawnEntity(player.getLocation().add(0, 2, 0), EntityType.BAT);
            bat.setAwake(true);
            bat.setCanPickupItems(false);
            bat.setCustomName(main.color("&c" + player.getName() + "'s " + getChestRarity().color + "Bat"));
            bats.put(player.getUniqueId(), bat);
        }

        @Override
        public void onUnequip(Player player) {
            removeBat(player);
        }

        @Override
        public long getTickPeriod() {
            return 1L;
        }

        @Override
        public void tick(Player player) {
            Bat bat = bats.get(player.getUniqueId());
            if (bat == null) return;

            if (!bat.isValid() || player.getWorld() != bat.getWorld() || !main.isInLobby(player)) {
                removeBat(player);
                return;
            }

            // A slow loop around the owner's head, bobbing a little
            int ticks = player.getTicksLived();
            double angle = ticks * 0.12;
            Location target = player.getLocation().add(Math.cos(angle) * 1.2, 2.1 + 0.25 * Math.sin(ticks * 0.2),
                    Math.sin(angle) * 1.2);
            target.setYaw((float) Math.toDegrees(angle) + 180f);

            bat.setAwake(true);
            bat.teleport(target);
            bat.setVelocity(new Vector(0, 0, 0));
        }

        private void removeBat(Player player) {
            Bat bat = bats.remove(player.getUniqueId());
            if (bat == null) return;
            try {
                bat.remove();
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * A baby animal that trots after its owner around the lobby. Same follow behavior as the
     * snowman. Each instance is one cosmetic, so its map only ever holds the owners who currently
     * have it equipped; entries are removed on unequip, on quit (CosmeticManager unequips everything
     * then), and as soon as the pet or the lobby is gone.
     */
    private abstract static class ChestPet extends ChestCosmetic {
        private final Map<UUID, LivingEntity> pets = new HashMap<>();
        private final EntityType entityType;
        private final String petName;

        ChestPet(Core main, String id, String displayName, String petName, ChestRarity rarity, EntityType entityType,
                 String... description) {
            super(main, CosmeticType.PET, id, displayName, rarity, ItemHelper.createMonsterEgg(entityType, 1), description);
            this.entityType = entityType;
            this.petName = petName;
        }

        /** Dress up the freshly spawned pet (a color, a coat, ...). It's already a baby by now. */
        protected void customize(LivingEntity pet) {
        }

        @Override
        public void onEquip(Player player) {
            removePet(player);

            Location spawnLoc = player.getLocation().add(1, 0, 1);
            LivingEntity pet = (LivingEntity) player.getWorld().spawnEntity(spawnLoc, entityType);
            if (pet instanceof Ageable) {
                ((Ageable) pet).setBaby();
                ((Ageable) pet).setAgeLock(true);
            }
            pet.setCanPickupItems(false);
            customize(pet);
            pet.setCustomName(main.color("&c" + player.getName() + "'s " + getChestRarity().color + petName));
            pets.put(player.getUniqueId(), pet);

            EntityLiving targetPlayer = ((CraftLivingEntity) player).getHandle();
            PathfinderHelper.clearPathfinderGoals(pet);
            clearTargetGoals(pet);
            PathfinderHelper.addPathfinderGoal(pet, 1, new PathfinderGoalFollowPlayer(
                    (EntityInsentient) ((CraftLivingEntity) pet).getHandle(), targetPlayer, 1.75, 5.0, 6.0));
        }

        @Override
        public void onUnequip(Player player) {
            removePet(player);
        }

        @Override
        public long getTickPeriod() {
            return 20L;
        }

        @Override
        public void tick(Player player) {
            LivingEntity pet = pets.get(player.getUniqueId());
            if (pet == null) return;

            if (!pet.isValid() || player.getWorld() != pet.getWorld() || !main.isInLobby(player)) {
                removePet(player);
                return;
            }

            // Too far behind (or stuck): hop back next to the owner
            Location playerLoc = player.getLocation();
            if (playerLoc.distance(pet.getLocation()) > 15) {
                Location behind = playerLoc.clone().add(playerLoc.getDirection().multiply(-2));
                behind.setY(Math.min(playerLoc.getWorld().getHighestBlockYAt(behind), playerLoc.getY() + 10));
                pet.teleport(behind);
            }
        }

        /** Takes away what the pet would pick as a target (a wolf going after sheep and looking angry, for one). */
        private static void clearTargetGoals(LivingEntity pet) {
            try {
                EntityInsentient nms = (EntityInsentient) ((CraftLivingEntity) pet).getHandle();
                Field field = EntityInsentient.class.getDeclaredField("targetSelector");
                field.setAccessible(true);
                ((PathfinderGoalSelector) field.get(nms)).a();
            } catch (Exception e) {
                // leave the pet as it is: it still follows its owner, it just keeps its default targets
            }
        }

        private void removePet(Player player) {
            LivingEntity pet = pets.remove(player.getUniqueId());
            if (pet == null) return;
            try {
                pet.remove();
            } catch (Throwable ignored) {
            }
        }
    }

    private static Cosmetic chick(Core main) {
        return new ChestPet(main, "chick_pet", "Chick Pet", "Chick", ChestRarity.COMMON, EntityType.CHICKEN,
                "&7A tiny fluffy chick that", "&7peeps along behind you.") {
        };
    }

    private static Cosmetic kitten(Core main) {
        return new ChestPet(main, "kitten_pet", "Kitten Pet", "Kitten", ChestRarity.UNCOMMON, EntityType.OCELOT,
                "&7A curious kitten that", "&7never leaves your side.") {
            @Override
            protected void customize(LivingEntity pet) {
                ((Ocelot) pet).setCatType(Ocelot.Type.SIAMESE_CAT);
            }
        };
    }

    private static Cosmetic mooshroomCalf(Core main) {
        return new ChestPet(main, "mooshroom_calf_pet", "Mooshroom Calf Pet", "Mooshroom Calf", ChestRarity.RARE,
                EntityType.MUSHROOM_COW, "&7A baby mooshroom straight", "&7out of a mushroom island.") {
        };
    }

    private static Cosmetic spiritFoal(Core main) {
        return new ChestPet(main, "spirit_foal_pet", "Spirit Foal Pet", "Spirit Foal", ChestRarity.LEGENDARY,
                EntityType.HORSE, "&7A ghostly skeleton foal that", "&7gallops after you.") {
            @Override
            protected void customize(LivingEntity pet) {
                ((Horse) pet).setVariant(Horse.Variant.SKELETON_HORSE);
            }
        };
    }

    /**
     * The Rudolph Pet, unlocked by finding 8 Christmas presents. Equipping it spawns an idle Reindeer next
     * to the player instead of mounting them automatically - right-clicking it is what starts the flight
     * (exactly like Santa's Reindeer), and only the owner can ride it.
     */
    private static Cosmetic rudolph(Core main) {
        final Map<UUID, Horse> idlePets = new HashMap<>();          // owner uuid -> their standing Reindeer
        final Map<UUID, ReindeerFlight> flights = new HashMap<>();  // owner uuid -> their active flight
        final Map<UUID, UUID> ownerByHorse = new ConcurrentHashMap<>(); // horse uuid -> owner uuid

        main.getServer().getPluginManager().registerEvents(new Listener() {
            @EventHandler(ignoreCancelled = true)
            public void onClickReindeer(PlayerInteractEntityEvent event) {
                if (!(event.getRightClicked() instanceof Horse)) return;
                UUID ownerId = ownerByHorse.get(event.getRightClicked().getUniqueId());
                if (ownerId == null) return; // not one of our reindeer

                event.setCancelled(true); // never let vanilla mount/open its inventory
                Player clicker = event.getPlayer();

                if (!clicker.getUniqueId().equals(ownerId)) {
                    clicker.sendMessage(main.color("&c&l(!) &rThis isn't your Reindeer!"));
                    return;
                }
                if (flights.containsKey(ownerId)) return; // already riding it

                Horse idle = idlePets.remove(ownerId);
                if (idle != null) {
                    ownerByHorse.remove(idle.getUniqueId());
                    idle.remove();
                }

                ReindeerFlight flight = new ReindeerFlight(clicker, 0,
                        () -> clicker.isOnline() && main.isInLobby(clicker));
                flights.put(ownerId, flight);
                flight.start(main);
            }
        }, main);

        return new Cosmetic("rudolph", CosmeticType.PET, CosmeticCategory.HOLIDAY, "Rudolph Pet",
                "Christmas 2026 Exclusive") {
            public ItemStack getIcon(Player player) {
                int found = main.getChristmasManager() != null
                        ? main.getChristmasManager().getFoundCount(player.getUniqueId()) : 0;
                return withRequirementLore(ItemHelper.createSkullTexture(RUDOLPH_TEXTURE, main.color("&c&lRudolph Pet"), "",
                        main.color("&7Progress: &e" + Math.min(found, 8) + "&7/8 presents")));
            }

            public boolean isUnlocked(Player player) {
                int found = main.getChristmasManager() != null
                        ? main.getChristmasManager().getFoundCount(player.getUniqueId()) : 0;
                return found >= 8;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou need to find &e8 presents &rto use the &c&lRudolph Pet&r.");
            }

            public void onEquip(Player player) {
                UUID uuid = player.getUniqueId();

                Horse existingIdle = idlePets.remove(uuid);
                if (existingIdle != null) {
                    ownerByHorse.remove(existingIdle.getUniqueId());
                    existingIdle.remove();
                }
                ReindeerFlight existingFlight = flights.remove(uuid);
                if (existingFlight != null) existingFlight.end();

                Horse idle = spawnIdleReindeer(player);
                idlePets.put(uuid, idle);
                ownerByHorse.put(idle.getUniqueId(), uuid);
            }

            public void onUnequip(Player player) {
                UUID uuid = player.getUniqueId();

                Horse idle = idlePets.remove(uuid);
                if (idle != null) {
                    ownerByHorse.remove(idle.getUniqueId());
                    idle.remove();
                }
                ReindeerFlight flight = flights.remove(uuid);
                if (flight != null) flight.end();
            }

            @Override
            public long getTickPeriod() {
                return 20L;
            }

            @Override
            public void tick(Player player) {
                UUID uuid = player.getUniqueId();
                Horse idle = idlePets.get(uuid);
                if (idle == null) return;

                if (!idle.isValid() || !main.isInLobby(player)) {
                    ownerByHorse.remove(idle.getUniqueId());
                    idle.remove();
                    idlePets.remove(uuid);
                }
            }
        };
    }

    /** Spawns an idle (unmounted) Reindeer beside the player - styled the same as Santa's. */
    private static Horse spawnIdleReindeer(Player player) {
        Horse horse = (Horse) player.getWorld().spawnEntity(player.getLocation().add(1, 0, 1), EntityType.HORSE);
        horse.setTamed(true);
        horse.setAdult();
        horse.setVariant(Horse.Variant.HORSE);
        horse.setColor(Horse.Color.DARK_BROWN);
        horse.setStyle(Horse.Style.NONE);
        horse.setCustomName(ChatColor.RED + player.getName() + "'s " + ChatColor.YELLOW + "Reindeer");
        horse.setOwner(player);
        horse.getInventory().setSaddle(new ItemStack(Material.SADDLE));
        return horse;
    }

    private static Cosmetic snowman(Core main) {
        final Map<UUID, Snowman> pets = new HashMap<>();

        return new Cosmetic("snowman", CosmeticType.PET, CosmeticCategory.HOLIDAY, "Snowman Pet",
                "Christmas 2024 Exclusive") {
            public ItemStack getIcon(Player player) {
                return withRequirementLore(ItemHelper.setDetails(ItemHelper.create(Material.MONSTER_EGG), "&bSnowman Pet"));
            }

            public boolean isUnlocked(Player player) {
                return main.getDataManager().getPlayerData(player).snowmanPet == 1;
            }

            public String getUnlockMessage(Player player) {
                return main.color("&c&l(!) &rYou have not unlocked this yet!");
            }

            public void onEquip(Player player) {
                Snowman existing = pets.remove(player.getUniqueId());
                if (existing != null) {
                    try {
                        existing.remove();
                    } catch (Throwable ignored) {
                    }
                }

                Location spawnLoc = player.getLocation().add(1, 0, 1);
                Snowman snowman = player.getWorld().spawn(spawnLoc, Snowman.class);
                snowman.setCustomName(ChatColor.RED + player.getName() + "'s " + ChatColor.YELLOW + "Snowman");
                pets.put(player.getUniqueId(), snowman);

                EntityLiving targetPlayer = ((CraftLivingEntity) player).getHandle();
                PathfinderHelper.clearPathfinderGoals(snowman);
                PathfinderHelper.addPathfinderGoal(snowman, 1, new PathfinderGoalFollowPlayer(
                        (EntityInsentient) ((CraftLivingEntity) snowman).getHandle(), targetPlayer, 1.75, 5.0, 6.0));
            }

            public void onUnequip(Player player) {
                Snowman snowman = pets.remove(player.getUniqueId());
                if (snowman != null) {
                    try {
                        snowman.remove();
                    } catch (Throwable ignored) {
                    }
                }
            }

            @Override
            public long getTickPeriod() {
                return 20L;
            }

            @Override
            public void tick(Player player) {
                Snowman snowman = pets.get(player.getUniqueId());
                if (snowman == null) return;

                if (!snowman.isValid() || player.getWorld() != snowman.getWorld() || !main.isInLobby(player)) {
                    try {
                        snowman.remove();
                    } catch (Throwable ignored) {
                    }
                    pets.remove(player.getUniqueId());
                    return;
                }

                Location playerLoc = player.getLocation();
                double distance = playerLoc.distance(snowman.getLocation());
                if (distance > 15) {
                    Location behind = playerLoc.clone().add(playerLoc.getDirection().multiply(-2));
                    behind.setY(Math.min(playerLoc.getWorld().getHighestBlockYAt(behind), playerLoc.getY() + 10));
                    snowman.teleport(behind);
                }
            }
        };
    }
}