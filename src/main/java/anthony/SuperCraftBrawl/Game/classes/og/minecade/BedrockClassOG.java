package anthony.SuperCraftBrawl.Game.classes.og.minecade;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.all.BedrockClass;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Invincibility lasts 10 seconds and can only be used once a life, and the lava falls on every player in the game. */
public class BedrockClassOG extends BedrockClass {

	private static final double INVINCIBILITY_SECONDS = 10;
	/** Longer than any life lasts: setItems starts it over each life. */
	private static final double ONE_USE_COOLDOWN_SECONDS = 3600;

	public BedrockClassOG(GameInstance instance, Player player) {
		super(instance, player);
	}

	@Override
	protected double getInvincibilityDuration() {
		return INVINCIBILITY_SECONDS;
	}

	@Override
	protected double getInvincibilityCooldown() {
		return ONE_USE_COOLDOWN_SECONDS;
	}

	@Override
	protected List<Player> getLavaTargets() {
		List<Player> targets = new ArrayList<>(instance.players);
		targets.remove(player);
		return targets;
	}

	@Override
	public void tick(int gameTicks) {
	}
}
