package anthony.util;

import org.bukkit.util.Vector;

/** Where a straight path crosses a box, for things that move too fast to be checked at one point per tick. */
public final class SegmentBox {

    private SegmentBox() {}

    /**
     * Where along the path from one point to another (0 is the start, 1 the end) it first touches the box, or -1 if it
     * doesn't. A path that starts inside the box touches it at 0.
     */
    public static double firstTouch(Vector from, Vector to, Vector min, Vector max) {
        double[] start = {from.getX(), from.getY(), from.getZ()};
        double[] end = {to.getX(), to.getY(), to.getZ()};
        double[] low = {min.getX(), min.getY(), min.getZ()};
        double[] high = {max.getX(), max.getY(), max.getZ()};

        double enter = 0;
        double exit = 1;
        for (int axis = 0; axis < 3; axis++) {
            double delta = end[axis] - start[axis];

            if (Math.abs(delta) < 1.0E-9) {
                // Not moving along this axis: it has to be between the sides the whole way
                if (start[axis] < low[axis] || start[axis] > high[axis]) return -1;
                continue;
            }

            double t1 = (low[axis] - start[axis]) / delta;
            double t2 = (high[axis] - start[axis]) / delta;
            if (t1 > t2) {
                double swap = t1;
                t1 = t2;
                t2 = swap;
            }

            enter = Math.max(enter, t1);
            exit = Math.min(exit, t2);
            if (enter > exit) return -1;
        }
        return enter;
    }
}
