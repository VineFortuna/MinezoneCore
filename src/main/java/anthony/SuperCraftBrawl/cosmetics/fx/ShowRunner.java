package anthony.SuperCraftBrawl.cosmetics.fx;

import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.function.BooleanSupplier;

/**
 * Plays a {@link Show} one tick at a time. It always ends: when the show says so, when the owner is no
 * longer around, after a maximum number of ticks, or if the show throws. However it ends, the stage is
 * closed (every floating item removed) and the show's {@link Show#end} is called, exactly once.
 */
public final class ShowRunner extends BukkitRunnable {

    private final Plugin plugin;
    private final WorldStage stage;
    private final Show show;
    private final int maxTicks;
    private final BooleanSupplier stillWanted;
    private int tick = 0;
    private boolean ended = false;
    private boolean scheduled = false;

    /**
     * @param stillWanted checked every tick; when it turns false the show is cut short (for example the
     *                    player who owns it left the world)
     */
    public ShowRunner(Plugin plugin, WorldStage stage, Show show, int maxTicks, BooleanSupplier stillWanted) {
        this.plugin = plugin;
        this.stage = stage;
        this.show = show;
        this.maxTicks = maxTicks;
        this.stillWanted = stillWanted;
    }

    /** Starts it. The returned task can be handed to something that cancels tasks when it is done with them. */
    public BukkitTask begin() {
        BukkitTask task = runTaskTimer(plugin, 1L, 1L);
        scheduled = true;
        return task;
    }

    @Override
    public void run() {
        if (ended)
            return;

        try {
            if (!stillWanted.getAsBoolean() || ++tick > maxTicks || show.tick(tick, stage))
                end();
        } catch (Throwable t) {
            plugin.getLogger().warning("[Cosmetics] A show failed at tick " + tick + ": " + t);
            t.printStackTrace();
            end();
        }
    }

    /** Stops it right now (also what the end of the show calls). Safe to call more than once. */
    public void end() {
        if (ended)
            return;
        ended = true;

        if (scheduled)
            cancel();
        try {
            show.end(stage);
        } catch (Throwable t) {
            plugin.getLogger().warning("[Cosmetics] A show failed to clean up: " + t);
        }
        stage.close();
    }
}
