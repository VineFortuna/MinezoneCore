package anthony.SuperCraftBrawl.Game.classes.all;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.util.DamageHelper;
import anthony.SuperCraftBrawl.Game.GameManager;
import anthony.SuperCraftBrawl.Game.classes.Ability;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.Game.projectile.ItemProjectile;
import anthony.SuperCraftBrawl.Game.projectile.ProjectileOnHit;
import anthony.util.ItemHelper;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import xyz.xenondevs.particle.ParticleBuilder;
import xyz.xenondevs.particle.ParticleEffect;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

public class FishermanClass extends BaseClass {

    private final ItemStack weapon;
    private final ItemStack bucketItem;
    private final ItemStack waterBucketItem;
    private final Ability grappleAbility = new Ability("&3&lGrappling Hook", 8, player);
    private final Ability bucketAbility = new Ability("&3&lFish Bucket", player);
    private final PotionEffect poison = new PotionEffect(PotionEffectType.POISON, 6 * 20, 0, false, true);
    private final PotionEffect speed = new PotionEffect(PotionEffectType.SPEED, 5 * 20, 1, false, true);
    private static final int RANDOM_FISH_AMOUNT = 4;
    private static final int MINIMUM_HITS_AMOUNT = 4;
    private static final int POISON_PARTICLE_AMOUNT = 10;
    private static final double TACTICAL_FISH_RANGE = 2;

    private int hits;
    private final ArrayList<Item> activeExplodingFish = new ArrayList<>();
    private BukkitRunnable tacticalFishTask;
    private final Random random = new Random();

    private final ItemStack flyingFish = ItemHelper.setDetails(new ItemStack(Material.RAW_FISH),
            "&a&lFlying Fish &7(Right Click)",
            "&7Launch at enemies to fish slap",
            "&7them into the air");

    private final ItemStack explodingFish = ItemHelper.setDetails(new ItemStack(Material.RAW_FISH, 1, (short) 3),
            "&e&lTactical Fish &7(Right Click)",
            "&7Explodes when an enemy gets close, inflicting",
            "&2&o" + ItemHelper.getPotionEffectName(poison.getType()) + "&r &e" + (poison.getAmplifier() + 1)
                    + " &7for &e" + poison.getDuration() / 20 + "s",
            "",
            "&7Range: &a" + ItemHelper.formatDouble(TACTICAL_FISH_RANGE) + " &7blocks");

    private final ItemStack speedFish = ItemHelper.setDetails(new ItemStack(Material.RAW_FISH, 1, (short) 2),
            "&b&lTricky Fish &7(Right Click)",
            "&7Swim away with &b&o" + ItemHelper.getPotionEffectName(speed.getType()) + "&r &e" + (speed.getAmplifier() + 1)
                    + " &7for &e" + speed.getDuration() / 20 + "s");

    private final ItemStack healingFish = ItemHelper.setDetails(new ItemStack(Material.COOKED_FISH, 1, (short) 1),
            "&c&lHearty Fish &7(Right Click)",
            "&7Heals &e0.5 &c❤");

    public FishermanClass(GameInstance instance, Player player) {
        super(instance, player);
        createArmor(
                null,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOWY1ZDM4MTlhNjVkYjc5YzQ1ZmQwMDE0MWMwODgyZTQ3YWQyMzRjMGU1Zjg5OTJiZjRhZjE4Y2VkMGUxZWNkYyJ9fX0=",
                "6E504B",
                "8F4020",
                "452518",
                6,
                "Fisherman"
        );

        playerHead.addUnsafeEnchantment(Enchantment.DEPTH_STRIDER, 1);

        // Weapon
        weapon = ItemHelper.setDetails(
                new ItemStack(Material.FISHING_ROD),
                grappleAbility.getAbilityNameRightClickMessage(),
                "",
                "&7Hook onto a block to grapple towards it"
        );
        weapon.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 3);
        weapon.addUnsafeEnchantment(Enchantment.KNOCKBACK, 1);
        ItemHelper.setUnbreakable(weapon);

        // Empty bucket, its lore and amount follow the hits left
        bucketItem = new ItemStack(Material.BUCKET);
        updateBucketItem();

        // Filled bucket ability
        waterBucketItem = ItemHelper.setDetails(
                new ItemStack(Material.WATER_BUCKET),
                bucketAbility.getAbilityNameRightClickMessage(),
                "&7Receive &e" + RANDOM_FISH_AMOUNT + " &7random fish:",
                "&7▸ &a&oFlying Fish",
                "&7▸ &e&oTactical Fish",
                "&7▸ &b&oTricky Fish",
                "&7▸ &c&oHearty Fish"
        );
    }

    @Override
    public void tick(int gameTicks) {
        if (!isPlayerAlive()) return;
        grappleAbility.updateActionBar(player, this);
    }

    @Override
    public void setItems(Inventory playerInv) {
        hits = 0;
        updateBucketItem();
        grappleAbility.getCooldownInstance().reset();
        playerInv.setItem(0, weapon);
        playerInv.setItem(1, bucketItem);
    }

    @Override
    public void useItem(PlayerInteractEvent event) {
        ItemStack item = event.getPlayer().getItemInHand();
        Action action = event.getAction();
        boolean remove = false;

        if (item == null) return;
        if (player.getGameMode() == GameMode.SPECTATOR) return;
        if (action != Action.RIGHT_CLICK_BLOCK && action != Action.RIGHT_CLICK_AIR) return;

        if (item.isSimilar(bucketItem)) bucketAbility.sendCustomMessage("&c&l(!) &rCollect " + (MINIMUM_HITS_AMOUNT - hits) + " more fish!");

        if (item.isSimilar(waterBucketItem)) useFishBucket();

        if (item.isSimilar(healingFish)) {
            useHealingFish();
            remove = true;
        }

        if (item.isSimilar(speedFish)) {
            useSpeedFish();
            remove = true;
        }

        if (item.isSimilar(flyingFish)) {
            useFlyingFish();
            remove = true;
        }

        if (item.isSimilar(explodingFish)) {
            useExplodingFish();
            remove = true;
        }

        if (remove) {
            removeFish(event);
        }
    }

    @Override
    public void onFish(PlayerFishEvent event) {
        if (!grappleAbility.isReady()){
            event.setCancelled(true);
            return;
        }

        PlayerFishEvent.State state = event.getState();

        if (state == PlayerFishEvent.State.FAILED_ATTEMPT || state == PlayerFishEvent.State.IN_GROUND) {
            FishHook hook = event.getHook();
            Block block = hook.getLocation().getBlock();
            boolean grapple = false;
            if (block.getType() != Material.AIR) {
                grapple = true;
            } else {
                for (BlockFace face : BlockFace.values()) {
                    Block adjacentBlock = block.getRelative(face);
                    if (adjacentBlock.getType() != Material.AIR) {
                        grapple = true;
                        break;
                    }
                }
            }
            if (grapple) {
                Location d = event.getHook().getLocation();
                Vector v = d.toVector().subtract(player.getLocation().toVector()).normalize();
                player.setVelocity(v.multiply(2).add(new Vector(0, 0.8, 0)));
                player.getWorld().playSound(player.getLocation(), Sound.BAT_TAKEOFF, 1, 10);
                grappleAbility.use();
            }
        }
    }

    @Override
    public void doDamage(EntityDamageByEntityEvent event) {
        if (!isPlayerAlive()) return;
        if (!(event.getEntity() instanceof Player)) return;

        ItemStack heldItem = player.getInventory().getItem(player.getInventory().getHeldItemSlot());

        boolean isWeaponMelee =
                event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                        && heldItem != null
                        && heldItem.equals(weapon);

        if (!isWeaponMelee) return;
        addBucketHit();
    }

    @Override
    public void onPlayerDied() {
        removeAllTacticalFish();
    }

    private void addBucketHit() {
        if (hits < MINIMUM_HITS_AMOUNT) {
            hits++;
            if (hits == MINIMUM_HITS_AMOUNT) {
                bucketAbility.sendCustomMessage("&2&l(!) &rYour bucket is full of fish. Bring out the whole ocean!");
                player.getInventory().setItem(1, waterBucketItem);
                player.playSound(player.getLocation(), Sound.WATER, 1, 1);
            } else {
                updateBucketItem();
                player.getInventory().setItem(1, bucketItem);
            }
        }
    }

    private void updateBucketItem() {
        int hitsLeft = MINIMUM_HITS_AMOUNT - hits;
        ItemHelper.setDetails(
                bucketItem,
                "&c&lEmpty Bucket",
                "&7Hit enemies to collect fish",
                "",
                "&7Fills up after &e" + hitsLeft + " &7" + (hitsLeft == 1 ? "hit" : "hits")
        );
        bucketItem.setAmount(hitsLeft);
    }

    private void useFishBucket() {
        addFish();
        hits = 0;
        updateBucketItem();
        player.getInventory().setItem(1, bucketItem);
        player.playSound(player.getLocation(), Sound.SPLASH2, 1, 1);
    }

    private void addFish() {
        for (int i = 0; i < RANDOM_FISH_AMOUNT; i++) {
            int chance = random.nextInt(4) + 1;
            if (chance == 1)
                player.getInventory().addItem(flyingFish);
            else if (chance == 2)
                player.getInventory().addItem(speedFish);
            else if (chance == 3)
                player.getInventory().addItem(explodingFish);
            else
                player.getInventory().addItem(healingFish);
        }
    }

    private void useHealingFish() {
        double heal = Math.min(1, player.getMaxHealth() - player.getHealth());
        if (heal > 0) {
            player.setHealth(player.getHealth() + heal);
            player.playSound(player.getLocation(), Sound.EAT, 1, 1);
        } else {
            player.sendMessage(instance.getGameManager().getMain()
                    .color("&c&l(!) &rYou are already full of health!"));
            player.getInventory().addItem(healingFish);
        }
    }

    private void useSpeedFish() {
        int duration = 0;
        for (PotionEffect effect : player.getActivePotionEffects()) {
            if (effect.getType().equals(PotionEffectType.SPEED)) {
                duration = effect.getDuration();
                player.removePotionEffect(PotionEffectType.SPEED);
                break;
            }
        }
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, speed.getDuration() + duration, speed.getAmplifier(), false, true));
        player.playSound(player.getLocation(), Sound.EAT, 1, 1);
    }

    private void useFlyingFish() {
        if (player.getGameMode() != GameMode.SPECTATOR) {
            ItemProjectile proj = new ItemProjectile(instance, player, new ProjectileOnHit() {
                @Override
                public void onHit(Player hit) {
                    if (hit == null || hit.getGameMode() != GameMode.SPECTATOR) {
                        if (instance.duosMap != null)
                            if (instance.team.get(hit).equals(instance.team.get(player))) return;

                        if (hit != null) {
                            if (instance.getGameManager().spawnProt.containsKey(hit)) return;

                            player.playSound(hit.getLocation(), Sound.SUCCESSFUL_HIT, 1, 1);

                            Vector v = player.getLocation().getDirection();
                            DamageHelper.creditAttacker(hit, player, 5);
                            EntityDamageEvent damageEvent = new EntityDamageEvent(hit, EntityDamageEvent.DamageCause.PROJECTILE, 5);
                            instance.getGameManager().getMain().getServer().getPluginManager().callEvent(damageEvent);
                            hit.damage(5, player);
                            v.setY(0.9);
                            hit.setVelocity(v);

                            player.getWorld().playSound(hit.getLocation(), Sound.SPLASH, 1, 1);
                        }
                    }
                }
            }, new ItemStack(Material.RAW_FISH));
            instance.getGameManager().getProjManager().shootProjectile(proj, player.getEyeLocation(),
                    player.getLocation().getDirection().multiply(2.0D));
        }
    }

    private void useExplodingFish() {
        ItemProjectile proj = new ItemProjectile(instance, player, new ProjectileOnHit() {
            @Override
            public void onHit(Player hit) {
                Location hitLoc = this.getBaseProj().getEntity().getLocation();
                player.playSound(hitLoc, Sound.SUCCESSFUL_HIT, 1, 1);
                Item fish = player.getWorld().dropItem(hitLoc, explodingFish);
                fish.setPickupDelay(Integer.MAX_VALUE);
                // Like a lightning drop, explosions, fire and lava don't destroy it
                GameManager.protectDrop(fish);
                BukkitRunnable runnable = new BukkitRunnable() {
                    @Override
                    public void run() {
                        if (!isPlayerAlive()) {
                            fish.remove();
                            return;
                        }
                        activeExplodingFish.add(fish);
                        startTacticalFishTask();
                        player.getWorld().playEffect(fish.getLocation().add(0, 0.5, 0), Effect.VILLAGER_THUNDERCLOUD, 1);
                        player.getWorld().playSound(fish.getLocation(), Sound.FIRE_IGNITE, 1, 1);
                    }
                };
                runnable.runTaskLater(instance.getGameManager().getMain(), 15);
            }

        }, explodingFish);
        instance.getGameManager().getProjManager().shootProjectile(proj, player.getEyeLocation(),
                player.getLocation().getDirection().multiply(2.0D));
    }

    // The fish run on their own timer, so they still go off after a class swap (Tag Team, Class Switch)
    private void startTacticalFishTask() {
        if (tacticalFishTask != null) return;

        tacticalFishTask = new BukkitRunnable() {
            @Override
            public void run() {
                detonateTacticalFish();

                if (activeExplodingFish.isEmpty()) {
                    cancel();
                    tacticalFishTask = null;
                }
            }
        };
        tacticalFishTask.runTaskTimer(instance.getGameManager().getMain(), 2, 2);
    }

    private void detonateTacticalFish() {
        if (activeExplodingFish.isEmpty()) return;

        Iterator<Item> it = activeExplodingFish.iterator();
        while (it.hasNext()) {
            Item fish = it.next();
            if (!fish.isValid()) {
                it.remove();
                continue;
            }

            Location loc = fish.getLocation();
            boolean nearby = false;
            for (Player p : instance.players) {
                if (p == player || p.getWorld() != loc.getWorld()) continue;
                if (p.getLocation().distanceSquared(loc) > TACTICAL_FISH_RANGE * TACTICAL_FISH_RANGE) continue;
                if (checkIfDead(p, instance)) continue;
                if (instance.getGameManager().spawnProt.containsKey(p)) continue;
                if (instance.duosMap != null && instance.team.get(p).equals(instance.team.get(player))) continue;

                nearby = true;
                DamageHelper.creditAttacker(p, player, 5);
                EntityDamageEvent damageEvent = new EntityDamageEvent(p,
                        EntityDamageEvent.DamageCause.ENTITY_ATTACK, 5);
                instance.getGameManager().getMain().getServer().getPluginManager()
                        .callEvent(damageEvent);
                p.damage(5, player);
                p.addPotionEffect(poison);
                spawnPoisonParticles(p);
            }
            if (nearby) {
                player.getWorld().playSound(loc, Sound.EXPLODE, 1, 1);
                player.getWorld().playEffect(loc, Effect.EXPLOSION_LARGE, 1);
                player.playSound(player.getLocation(), Sound.SUCCESSFUL_HIT, 1, 1);
                fish.remove();
                it.remove();
            }
        }
    }

    // A single burst when the poison is applied, same look as Spider's Venom
    private void spawnPoisonParticles(Player poisoned) {
        Location loc = poisoned.getLocation().add(0, 0.6, 0);
        ParticleBuilder particleBuilder = new ParticleBuilder(ParticleEffect.REDSTONE);
        particleBuilder.setColor(Color.GREEN);
        particleBuilder.setOffset(0.1f, 0.1f, 0.1f);

        for (int i = 0; i < POISON_PARTICLE_AMOUNT; i++) {
            double radius = 0.3 + random.nextDouble() * 0.7;
            double angle = random.nextDouble() * 2 * Math.PI;

            float offsetX = (float) (radius * Math.cos(angle));
            float offsetZ = (float) (radius * Math.sin(angle));
            float offsetY = (float) (random.nextDouble() * 1.8);

            particleBuilder.setLocation(loc.clone().add(offsetX, offsetY, offsetZ));
            particleBuilder.display(instance.players);
        }
    }

    private void removeAllTacticalFish() {
        for (Item fish : activeExplodingFish) {
            fish.remove();
        }
        activeExplodingFish.clear();
    }

    private void removeFish(PlayerInteractEvent event) {
        event.setCancelled(true);
        int amount = event.getItem().getAmount();
        amount--;
        if (amount == 0)
            player.getInventory().remove(player.getItemInHand());
        else
            player.getItemInHand().setAmount(amount);
    }

    @Override
    public ClassType getType() {
        return ClassType.Fisherman;
    }

    @Override
    public ItemStack getAttackWeapon() {
       return weapon;
    }
}
