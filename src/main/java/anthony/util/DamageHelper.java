package anthony.util;

import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

public final class DamageHelper {

	private DamageHelper() {
	}

	/**
	 * Makes the attacker the one who gets the kill if the victim dies from the hit that follows. Projectiles and loot
	 * drops announce their damage with a plain EntityDamageEvent, which has no attacker and kills the victim on its own
	 * when it is lethal, so without this the kill went to whoever hit the victim before. It is recorded the way a hit
	 * from the attacker is, which is also what the damage(amount, attacker) call right after it records.
	 */
	public static void creditAttacker(Player victim, Player attacker, double damage) {
		if (victim == attacker) return;
		victim.setLastDamageCause(new EntityDamageByEntityEvent(attacker, victim, DamageCause.ENTITY_ATTACK, damage));
	}
}
