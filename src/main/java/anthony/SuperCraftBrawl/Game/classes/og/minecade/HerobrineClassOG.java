package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.og.sethbling.OGClasses.OGHerobrine;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The SethBling OG Herobrine (2 Invisibility potions in the 3rd slot), but the Diamond of Despair is used up by its first cast. */
public class HerobrineClassOG extends OGHerobrine {

	public HerobrineClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	protected void onDespairCast() {
		player.getInventory().remove(Material.DIAMOND);
	}

	@Override
	public void tick(int gameTicks) {
	}
}
