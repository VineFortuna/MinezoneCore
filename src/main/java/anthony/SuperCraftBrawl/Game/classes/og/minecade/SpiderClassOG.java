package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.og.sethbling.OGClasses.OGSpider;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;

/** The SethBling OG Spider, with Sharpness III on its Eye. */
public class SpiderClassOG extends OGSpider {

	public SpiderClassOG(GameInstance instance, Player player) {
		super(instance, player);
		eye.addUnsafeEnchantment(Enchantment.DAMAGE_ALL, 3);
	}
}
