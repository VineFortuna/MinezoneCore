package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.all.EnderdragonClass;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Stone sword, 5 pearls with no cooldown and Weakness II all game, and no crystal heal on a kill. */
public class EnderDragonClassOG extends EnderdragonClass {

	public EnderDragonClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	public boolean hasPearlCooldown() {
		return false;
	}

	@Override
	public void tick(int gameTicks) {
		if (!player.hasPotionEffect(PotionEffectType.WEAKNESS)) {
			player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 999999999, 1));
		}
	}

	@Override
	public void killEvent(Player damagerPlayer) {
	}
}
