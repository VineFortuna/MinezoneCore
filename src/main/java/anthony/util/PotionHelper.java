package anthony.util;

import org.bukkit.craftbukkit.v1_8_R3.entity.CraftLivingEntity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;

import java.lang.reflect.Field;
import java.util.List;

/** Handing out potion effects without losing them. */
public final class PotionHelper {

	/** The server's list of effect changes made while an entity's effects were being ticked, and whether that is happening. */
	private static Field pendingChanges;
	private static Field tickingEffects;

	static {
		try {
			Class<?> living = net.minecraft.server.v1_8_R3.EntityLiving.class;
			pendingChanges = living.getDeclaredField("effectsToProcess");
			tickingEffects = living.getDeclaredField("isTickingEffects");
			pendingChanges.setAccessible(true);
			tickingEffects.setAccessible(true);
		} catch (ReflectiveOperationException | RuntimeException e) {
			pendingChanges = null; // a different server version: nothing to repair
			tickingEffects = null;
		}
	}

	private PotionHelper() {
	}

	/**
	 * Empties the server's list of pending effect changes of this entity. This server version never empties it itself: an
	 * effect added or removed while the entity's effects are being ticked (say, a death caused by the Wither effect, which
	 * removes all of them) is put on that list and then done again every tick from then on, so Wither could never be
	 * given to that player again, until they left. A no-op when nothing is on the list or their effects are being ticked.
	 */
	public static void repairEffects(LivingEntity entity) {
		if (pendingChanges == null) return;
		try {
			Object handle = ((CraftLivingEntity) entity).getHandle();
			if (tickingEffects.getBoolean(handle)) return;
			((List<?>) pendingChanges.get(handle)).clear();
		} catch (ReflectiveOperationException | RuntimeException e) {
			pendingChanges = null; // not again
		}
	}

	/**
	 * Gives the effect to the target. A plain addPotionEffect does nothing at all when the target already has that kind of
	 * effect (even one with a tick left), so a hit that should apply it, Wither say, was lost whenever they were still
	 * withering from the last one. This replaces what they have when the new effect is stronger or lasts longer, and
	 * leaves it when what they have is as strong and lasts as long (or is stronger).
	 *
	 * @return whether the effect was given
	 */
	public static boolean give(LivingEntity target, PotionEffect effect) {
		for (PotionEffect active : target.getActivePotionEffects()) {
			if (!active.getType().equals(effect.getType())) continue;

			boolean weaker = effect.getAmplifier() < active.getAmplifier();
			boolean noLonger = effect.getAmplifier() == active.getAmplifier() && effect.getDuration() <= active.getDuration();
			if (weaker || noLonger) return false;
		}
		return target.addPotionEffect(effect, true);
	}
}
