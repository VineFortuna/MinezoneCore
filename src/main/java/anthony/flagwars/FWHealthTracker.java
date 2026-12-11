package anthony.flagwars;

import anthony.util.HealthBarDisplay;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;

/**
 * Flag Wars only: every player in the match has their health shown above their name tag (see {@link HealthBarDisplay}).
 * Everyone in the match sees it, spectators and players waiting to respawn included. A player who is dead, waiting to
 * respawn or invisible (Invisibility Potion) has none.
 */
public class FWHealthTracker {

	private final FWGameInstance instance;
	private final HealthBarDisplay display = new HealthBarDisplay();
	private BukkitTask task;

	public FWHealthTracker(FWGameInstance instance) {
		this.instance = instance;
	}

	public void start() {
		if (task != null) return;
		task = Bukkit.getScheduler().runTaskTimer(instance.getManager().getMain(), this::tick, 1L, 1L);
	}

	/** Takes every stand away from everyone who has one. */
	public void stop() {
		if (task != null) {
			task.cancel();
			task = null;
		}
		display.clear();
	}

	private void tick() {
		if (instance.getState() != FWGameState.IN_PROGRESS) {
			if (!display.isEmpty()) display.clear();
			return;
		}

		List<Player> participants = instance.onlineParticipants();
		display.beginTick();
		for (Player target : participants) {
			if (isShown(target)) display.show(target, participants);
		}
		display.endTick();
	}

	/** In the match, alive and visible: a player waiting to respawn is in spectator mode. */
	private boolean isShown(Player player) {
		if (!player.isOnline() || player.isDead()) return false;
		if (instance.findTeamOf(player) == null) return false; // a spectator
		if (player.getGameMode() == GameMode.SPECTATOR) return false;
		return !player.hasPotionEffect(PotionEffectType.INVISIBILITY);
	}
}
