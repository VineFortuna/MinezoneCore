package anthony.SuperCraftBrawl.cosmetics.fx;

/** Colors for dust particles. */
public final class Colors {

    private Colors() {
    }

    /** Soft confetti colors. */
    public static final int[][] CONFETTI = {
            {255, 90, 90}, {255, 170, 60}, {255, 235, 80}, {110, 230, 110},
            {90, 200, 255}, {170, 120, 255}, {255, 130, 220}
    };

    /** A color from hue (0-1, wrapping around), saturation and brightness (0-1), as {red, green, blue} 0-255. */
    public static int[] hsb(double hue, double saturation, double brightness) {
        double h = (hue - Math.floor(hue)) * 6.0;
        int sector = (int) h;
        double f = h - sector;
        double p = brightness * (1 - saturation);
        double q = brightness * (1 - saturation * f);
        double t = brightness * (1 - saturation * (1 - f));

        double r, g, b;
        switch (sector) {
            case 0: r = brightness; g = t; b = p; break;
            case 1: r = q; g = brightness; b = p; break;
            case 2: r = p; g = brightness; b = t; break;
            case 3: r = p; g = q; b = brightness; break;
            case 4: r = t; g = p; b = brightness; break;
            default: r = brightness; g = p; b = q; break;
        }
        return new int[]{(int) Math.round(r * 255), (int) Math.round(g * 255), (int) Math.round(b * 255)};
    }
}
