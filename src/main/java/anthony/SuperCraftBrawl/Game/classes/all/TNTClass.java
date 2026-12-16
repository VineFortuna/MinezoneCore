package anthony.SuperCraftBrawl.Game.classes.all;

import anthony.SuperCraftBrawl.Game.ActionBarManager;
import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.Ability;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.util.ChatColorHelper;
import anthony.util.ItemHelper;
import anthony.util.SoundManager;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class TNTClass extends BaseClass {

    private static final double TNT_COOLDOWN = 10;
    /** The nearest enemy this many blocks around the player gets the TNT... */
    private static final double TNT_RANGE = 15;
    /** ...and this many blocks up and down. */
    private static final double TNT_RANGE_VERTICAL = 25;
    private static final int TNT_SPAWN_HEIGHT = 5;
    private static final int TNT_FUSE_TICKS = 30;
    /** Weakness I for the whole game. */
    private static final PotionEffect WEAKNESS = new PotionEffect(PotionEffectType.WEAKNESS, 999999999, 0, false, false);
    /** Marks the TNTs of this class, so only their explosions are weakened (see GameManager). */
    public static final String TNT_BLAST_META = "TNTClassBlast";
    /** The most damage a blast does, with a player right in it: 4 hearts. */
    private static final double TNT_MAX_DAMAGE = 8.0;
    /** The yield of a TNT, which is what Minecraft's blast damage is based on. */
    private static final double TNT_POWER = 4.0;
    /**
     * Minecraft's blast damage is (int) ((impact * impact + impact) / 2 * 8 * power + 1), where impact is 1 at the
     * center of the blast, falling to 0 at 2 * power blocks away (times how much of the player is in the open).
     * At the center that is the most it does.
     */
    private static final double VANILLA_MAX_DAMAGE = (int) (8 * TNT_POWER + 1);

    private final Ability tntAbility = new Ability("&4&lTNT", TNT_COOLDOWN, player);
    private final ItemStack weapon;
    private final ItemStack tntItem;
    /** What the action bar says about the target, kept between the few times a second it is looked for. */
    private String targetText;

    public TNTClass(GameInstance instance, Player player) {
        super(instance, player);
        createArmor(
                null,
                "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNTU3M2Q3MDQ2ZDZlMDgxOTgzOTBhYTU2YzhmODY3OGMxNmQ0NDA3YWY5ZjIxNGJmMDI5MWYzYzdkYjFmMzc5YSJ9fX0=",
                "B83816",
                6,
                "Tnt"
        );

        weapon = ItemHelper.setDetails(
                ItemHelper.setUnbreakable(ItemHelper.addEnchant(new ItemStack(Material.WOOD_SWORD), Enchantment.KNOCKBACK, 1)),
                "&c&lTNT's Sword"
        );

        tntItem = ItemHelper.setDetails(
                new ItemStack(Material.TNT),
                tntAbility.getAbilityNameRightClickMessage(),
                "&7Spawn a TNT on the closest enemy",
                "",
                "&7Range: &a" + ItemHelper.formatDouble(TNT_RANGE) + " &7blocks"
        );
    }

    @Override
    public void setArmor(EntityEquipment playerEquip) {
        setArmorNew(playerEquip);
    }

    @Override
    public void setItems(Inventory playerInv) {
        tntAbility.getCooldownInstance().reset();

        playerInv.setItem(0, weapon);
        playerInv.setItem(1, tntItem);
        player.addPotionEffect(WEAKNESS, true);
    }

    @Override
    public void tick(int gameTicks) {
        if (!isPlayerAlive()) return;

        // Weakness I all game; gets put back if something removes it (a pressure plate, milk)
        if (!player.hasPotionEffect(PotionEffectType.WEAKNESS)) player.addPotionEffect(WEAKNESS);

        // The target is looked for a few times a second, the action bar itself is set every tick
        if (gameTicks % 4 == 0 || targetText == null) updateTargetText();

        // The TNT cooldown, then the target. One message, so the two always stay in this order
        String cooldown = new ActionBarManager.AbilityActionBar(this, getActionBarManager())
                .createAbilityMessage(tntAbility, null, false);
        getActionBarManager().setActionBar(player, "tnt.bar",
                cooldown + org.bukkit.ChatColor.DARK_GRAY + " ┃ " + targetText, 2);
    }

    @Override
    public void useItem(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        Action action = event.getAction();

        if (item == null || !item.isSimilar(tntItem)) return;
        if (player.getGameMode() == GameMode.SPECTATOR) return;

        // The TNT is never placed as a block
        event.setCancelled(true);

        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        // Right click: the TNT, on the closest enemy
        if (!tntAbility.isReady()) {
            long seconds = tntAbility.getCooldownInstance().getRemainingCooldownSeconds();
            tntAbility.sendCustomMessage("&c&l(!) &rYour " + tntAbility.getAbilityName()
                    + "&r is still regenerating for &a" + seconds + "s");
            return;
        }

        Player hit = currentTarget();
        if (hit == null) {
            tntAbility.sendCustomMessage("&c&l(!) &rNo nearby players have been found!");
            return;
        }

        TNTPrimed tnt = hit.getWorld().spawn(hit.getLocation().add(0, TNT_SPAWN_HEIGHT, 0), TNTPrimed.class);
        tnt.setFuseTicks(TNT_FUSE_TICKS);
        tnt.setMetadata(TNT_BLAST_META, new FixedMetadataValue(instance.getGameManager().getMain(), true));
        // Everyone hears it where it is, so they can see it coming
        SoundManager.playSoundToAll(player, hit.getLocation(), Sound.FUSE, 1, 1);
        // ...and the user hears it too, even when the target is too far for that one to reach them
        SoundManager.playSoundToPlayer(player, Sound.FUSE, 1, 1);

        tntAbility.sendCustomMessage("&e&l(!) &rSpawning a TNT at &e" + hit.getName() + "'s &rlocation");
        tntAbility.use();
    }

    /**
     * Makes a blast of one of these TNTs weaker, the way Minecraft already scales it by distance: whatever fraction
     * of the most it can do the blast would do, it does that fraction of TNT_MAX_DAMAGE. The armor is not taken off
     * of it again (the max is the max), while Resistance and Absorption still work on the new damage.
     */
    public static void weakenBlast(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof TNTPrimed) || !event.getDamager().hasMetadata(TNT_BLAST_META)) return;
        if (!(event.getEntity() instanceof Player)) return;

        double vanilla = event.getDamage(DamageModifier.BASE);
        double base = Math.min(vanilla, VANILLA_MAX_DAMAGE) / VANILLA_MAX_DAMAGE * TNT_MAX_DAMAGE;
        event.setDamage(DamageModifier.BASE, base);

        if (event.isApplicable(DamageModifier.ARMOR)) event.setDamage(DamageModifier.ARMOR, 0);
        if (event.isApplicable(DamageModifier.MAGIC)) event.setDamage(DamageModifier.MAGIC, 0);

        double remaining = base;
        // Sword blocking was worked out from the full blast, so it has to be worked out again from the weakened one
        // (left alone it would take off more than the whole hit). Minecraft's block: the damage becomes (1 + damage) / 2.
        if (event.isApplicable(DamageModifier.BLOCKING) && event.getDamage(DamageModifier.BLOCKING) != 0) {
            double blocked = base - (1.0 + base) * 0.5;
            event.setDamage(DamageModifier.BLOCKING, -blocked);
            remaining -= blocked;
        }
        if (event.isApplicable(DamageModifier.RESISTANCE)) {
            double resistance = 0;
            for (PotionEffect effect : ((Player) event.getEntity()).getActivePotionEffects())
                if (effect.getType().equals(PotionEffectType.DAMAGE_RESISTANCE))
                    resistance = Math.min(1.0, (effect.getAmplifier() + 1) * 0.2);
            event.setDamage(DamageModifier.RESISTANCE, -remaining * resistance);
            remaining -= remaining * resistance;
        }
        if (event.isApplicable(DamageModifier.ABSORPTION))
            event.setDamage(DamageModifier.ABSORPTION, Math.max(event.getDamage(DamageModifier.ABSORPTION), -remaining));

        // Safety: the server heals a player by the amount a hit goes below zero, so a blast never gets to
        double finalDamage = event.getFinalDamage();
        if (finalDamage < 0) event.setDamage(DamageModifier.BASE, event.getDamage(DamageModifier.BASE) - finalDamage);
    }

    /** The closest enemy in range, or null if there is none. */
    private Player currentTarget() {
        List<Player> enemies = enemiesInRange();
        return enemies.isEmpty() ? null : enemies.get(0);
    }

    private void updateTargetText() {
        Player current = currentTarget();
        targetText = current == null
                ? ChatColorHelper.color("&cNo players in range!")
                : ChatColorHelper.color("&fTarget: &a" + current.getName());
    }

    /** The players in range who can be hit, the closest first. */
    private List<Player> enemiesInRange() {
        List<Player> enemies = new ArrayList<>();

        for (Entity entity : player.getNearbyEntities(TNT_RANGE, TNT_RANGE_VERTICAL, TNT_RANGE)) {
            if (!(entity instanceof Player)) continue;
            Player other = (Player) entity;

            if (!instance.classes.containsKey(other)) continue;
            if (instance.classes.get(other).getLives() <= 0) continue;
            if (other.getGameMode() == GameMode.SPECTATOR) continue;
            if (instance.duosMap != null && instance.team.get(other).equals(instance.team.get(player))) continue;

            enemies.add(other);
        }

        final org.bukkit.Location here = player.getLocation();
        Collections.sort(enemies, new Comparator<Player>() {
            @Override
            public int compare(Player a, Player b) {
                return Double.compare(here.distanceSquared(a.getLocation()), here.distanceSquared(b.getLocation()));
            }
        });
        return enemies;
    }

    @Override
    public ClassType getType() {
        return ClassType.TNT;
    }

    @Override
    public void setNameTag() {}

    @Override
    public ItemStack getAttackWeapon() {
        return weapon;
    }
}
