package anthony.SuperCraftBrawl.Game.classes.all;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.SuperCraftBrawl.Game.classes.ClassType;
import anthony.SuperCraftBrawl.Game.projectile.ItemProjectile;
import anthony.SuperCraftBrawl.Game.projectile.ProjectileOnHit;
import anthony.util.ItemHelper;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class SlimeClass extends BaseClass {

	/** How long the Gooey Grenade takes to come back. */
	private static final int GRENADE_COOLDOWN_MILLIS = 8000;
	private int cooldownSec;

	public SlimeClass(GameInstance instance, Player player) {
		super(instance, player);
		baseVerticalJump = 1.2;
		createArmor(
				null,
				"e3RleHR1cmVzOntTS0lOOnt1cmw6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOWI1ODk5MDBmNDkwNzM3ZjU1OGQ5NzJhZGViYjQ0YjFhZjk2N2ZlOGQwMzJmMTc4NTU4ZDkzNzcxY2E3YzUzZSJ9fX0=",
				"79D963",
				6,
				"Slime"
		);
	}

	@Override
	public void setArmor(EntityEquipment playerEquip) {
		setArmorNew(playerEquip);
	}

	@Override
	public void tick(int gameTicks) {
		if (instance.classes.containsKey(player) && instance.classes.get(player).getType() == ClassType.Slime
				&& instance.classes.get(player).getLives() > 0) {
			this.cooldownSec = (GRENADE_COOLDOWN_MILLIS - slimeBall.getTime()) / 1000 + 1;

			if (slimeBall.getTime() < GRENADE_COOLDOWN_MILLIS) {
				String msg = instance.getGameManager().getMain()
						.color("&a&lGooey Grenade &rregenerates in: &e" + cooldownSec + "s");
				getActionBarManager().setActionBar(player, "slimeball.cooldown", msg, 2);
			} else {
				String msg = instance.getGameManager().getMain().color("&rYou can use &a&lGooey Grenade");
				getActionBarManager().setActionBar(player, "slimeball.cooldown", msg, 2);
			}
		}
	}

	public ItemStack getSlimeBall() {
		return ItemHelper.setDetails(new ItemStack(Material.SLIME_BALL, 1),
				"" + ChatColor.RESET + ChatColor.GREEN + ChatColor.BOLD + "Gooey Grenade &7(Right Click)");
	}

	@Override
	public void setItems(Inventory playerInv) {
		slimeBall.startTime = System.currentTimeMillis() - 100000;
		playerInv.setItem(0, this.getAttackWeapon());
		ItemStack slime = getSlimeBall();
		slime.setAmount(1);
		playerInv.setItem(1, slime);
	}

	@Override
	public void useItem(PlayerInteractEvent event) {
		ItemStack item = event.getItem();
		if (item != null && item.getType() == Material.SLIME_BALL
				&& (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK
						|| event.getAction() == Action.LEFT_CLICK_AIR
						|| event.getAction() == Action.LEFT_CLICK_BLOCK)) {
			if (player.getGameMode() != GameMode.SPECTATOR) {
				if (slimeBall.getTime() < GRENADE_COOLDOWN_MILLIS) {
					int seconds = (GRENADE_COOLDOWN_MILLIS - slimeBall.getTime()) / 1000 + 1;
					event.setCancelled(true);
					player.sendMessage("" + ChatColor.BOLD + "(!) " + ChatColor.RESET
							+ "Your goo is still regenerating for " + ChatColor.YELLOW + seconds + " more seconds ");
				} else {
					slimeBall.restart();
                    instance.getGameManager().shootProjectile(instance, player, 5.0,
                            Material.SLIME_BALL, Sound.SLIME_ATTACK, 2, Effect.EXPLOSION_LARGE, 1);
				}
				event.setCancelled(true);
			}
		}
	}

	@Override
	public ClassType getType() {
		return ClassType.Slime;
	}

	@Override
	public void setNameTag() {
		// TODO Auto-generated method stub

	}

	@Override
	public ItemStack getAttackWeapon() {
		ItemStack item = ItemHelper.setUnbreakable(
				ItemHelper.setDetails(new ItemStack(Material.WOOD_SWORD),
						"" + ChatColor.RESET + ChatColor.GREEN + ChatColor.BOLD + "Gooey Sword"));
		return item;
	}
}