package anthony.SuperCraftBrawl.cosmetics.fx;

/**
 * One timed visual: a win effect, a gadget's effect, a death effect. It is asked what to do on every
 * tick, and says when it's finished.
 */
public interface Show {

    /**
     * Called once per tick, starting at tick 1.
     *
     * @return true when the show is over
     */
    boolean tick(int tick, FxStage stage);

    /**
     * Called once when the show ends, however it ends (finished, cut short, owner left), to undo anything
     * it changed outside the stage, like the weather. Floating items are removed by the stage itself.
     */
    default void end(FxStage stage) {
    }
}
