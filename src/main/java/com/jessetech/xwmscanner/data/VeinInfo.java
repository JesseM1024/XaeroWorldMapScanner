package com.jessetech.xwmscanner.data;

import java.awt.Color;

/**
 * A continuous circular mineral vein. Immersive Engineering mineral deposits
 * are NOT chunk-aligned: they have a world-column center and an integer radius
 * between 12 and 43 blocks. The saturation falloff below mirrors IE 10.2.0's
 * MineralVein#getFailChance and is used for the colour gradient and hover data.
 */
public record VeinInfo(String mineralId, String translationKey, int centerX, int centerZ,
                       int radius, int depletion, Source source) {
    public enum Source {
        /** Read from the integrated server's authoritative vein list. */
        SERVER_EXACT,
        /** Center is from survey_tools NBT, radius inferred from a core sample. */
        SURVEY_ESTIMATED
    }

    public static double saturationAt(int centerX, int centerZ, int radius, double blockX, double blockZ) {
        if (radius <= 0) {
            return 0.0;
        }
        double dx = blockX - centerX;
        double dz = blockZ - centerZ;
        double normalizedSquared = (dx * dx + dz * dz) / ((double) radius * (double) radius);
        if (normalizedSquared >= 1.0) {
            return 0.0;
        }
        double failChance = normalizedSquared * normalizedSquared * (-2.0 * normalizedSquared + 3.0);
        return 1.0 - failChance;
    }

    public double saturationAt(double blockX, double blockZ) {
        return saturationAt(this.centerX, this.centerZ, this.radius, blockX, blockZ);
    }

    public int colorRgb() {
        // Stable across runs, and the same translation key is used by core
        // samples so exact/estimated/sample markers of one mineral match.
        return colorRgb(this.translationKey);
    }

    /** Stable display colour for a mineral translation key (also used by filter chips). */
    public static int colorRgb(String translationKey) {
        float hue = (Math.floorMod(translationKey.hashCode(), 360)) / 360.0F;
        return Color.HSBtoRGB(hue, 0.62F, 0.94F) & 0x00FFFFFF;
    }
}
