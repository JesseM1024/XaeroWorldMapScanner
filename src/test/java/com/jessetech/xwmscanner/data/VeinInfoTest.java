package com.jessetech.xwmscanner.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VeinInfoTest {
    @Test
    void saturationFollowsImmersiveEngineeringFalloff() {
        assertEquals(1.0, VeinInfo.saturationAt(0, 0, 20, 0, 0), 1.0E-12);
        assertEquals(0.84375, VeinInfo.saturationAt(0, 0, 20, 10, 0), 1.0E-12);
        assertEquals(0.0, VeinInfo.saturationAt(0, 0, 20, 20, 0), 1.0E-12);
        assertEquals(0.0, VeinInfo.saturationAt(0, 0, 20, 21, 0), 1.0E-12);
    }

    @Test
    void mineralColorsAreStableAndOpaqueRgb() {
        VeinInfo vein = new VeinInfo("immersiveengineering:mineral/copper",
                MineralKeys.translationKeyFromId("immersiveengineering:mineral/copper"),
                10, -20, 25, 4, VeinInfo.Source.SERVER_EXACT);
        int color = vein.colorRgb();
        assertTrue((color & 0xFF000000) == 0);
        assertEquals(color, new VeinInfo("other-id", vein.translationKey(), 0, 0, 12, 0,
                VeinInfo.Source.SURVEY_ESTIMATED).colorRgb());
    }
}
