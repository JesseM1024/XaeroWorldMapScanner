package com.jessetech.xwmscanner.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OverlayStateTest {
    @BeforeEach
    void resetState() {
        OverlayState.initialize(false, false, false, false, true);
    }

    @Test
    void freshStateHasRenderingOffAndNoActiveFilters() {
        assertFalse(OverlayState.isEnabled());
        assertFalse(OverlayState.isOilEnabled());
        assertFalse(OverlayState.isImmersiveEngineeringEnabled());
        assertFalse(OverlayState.isSimulatedRemote());
        assertFalse(OverlayState.isPopupOpen());
        assertTrue(OverlayState.isDimBaseMap());
        assertFalse(OverlayState.isMineralFilterActive());
        assertTrue(OverlayState.mineralFilter().isEmpty());
        assertEquals(OverlayState.OIL_TIER_ALL, OverlayState.oilTierMask());
    }

    @Test
    void oilTierMultiSelectAndResetBehavePredictably() {
        OverlayState.toggleOilTier(OverlayState.OIL_TIER_LOW);
        assertEquals(OverlayState.OIL_TIER_LOW, OverlayState.oilTierMask());
        OverlayState.toggleOilTier(OverlayState.OIL_TIER_HIGH);
        assertEquals(OverlayState.OIL_TIER_LOW | OverlayState.OIL_TIER_HIGH, OverlayState.oilTierMask());
        // Removing the final selected tier falls back to "all", never an empty map.
        OverlayState.toggleOilTier(OverlayState.OIL_TIER_LOW);
        OverlayState.toggleOilTier(OverlayState.OIL_TIER_HIGH);
        assertEquals(OverlayState.OIL_TIER_ALL, OverlayState.oilTierMask());
        // Invalid bit sets are ignored.
        OverlayState.toggleOilTier(0);
        OverlayState.toggleOilTier(OverlayState.OIL_TIER_LOW | OverlayState.OIL_TIER_HIGH);
        assertEquals(OverlayState.OIL_TIER_ALL, OverlayState.oilTierMask());
        OverlayState.toggleOilTier(OverlayState.OIL_TIER_NONE);
        OverlayState.clearOilFilter();
        assertEquals(OverlayState.OIL_TIER_ALL, OverlayState.oilTierMask());
    }

    @Test
    void mineralSelectionIsMultiSelectAndEmptyMeansAll() {
        String copper = "desc.immersiveengineering.info.mineral.copper";
        String iron = "desc.immersiveengineering.info.mineral.iron";
        OverlayState.toggleMineral(copper);
        assertTrue(OverlayState.isMineralFilterActive());
        assertEquals(Set.of(copper), OverlayState.mineralFilter());
        OverlayState.toggleMineral(iron);
        assertEquals(Set.of(copper, iron), OverlayState.mineralFilter());
        OverlayState.toggleMineral(copper);
        OverlayState.toggleMineral(iron);
        assertFalse(OverlayState.isMineralFilterActive());
        OverlayState.toggleMineral(copper);
        OverlayState.clearMineralFilter();
        assertFalse(OverlayState.isMineralFilterActive());
    }

    @Test
    void simulationAndPopupTogglesAreRuntimeOnlyAndInitializeResetsThem() {
        OverlayState.toggleSimulatedRemote();
        OverlayState.toggleDimBaseMap();
        OverlayState.togglePopup();
        OverlayState.toggleEnabled();
        OverlayState.toggleOil();
        OverlayState.toggleImmersiveEngineering();
        assertTrue(OverlayState.isSimulatedRemote());
        assertFalse(OverlayState.isDimBaseMap());
        assertTrue(OverlayState.isPopupOpen());
        assertTrue(OverlayState.isEnabled());
        assertTrue(OverlayState.isOilEnabled());
        assertTrue(OverlayState.isImmersiveEngineeringEnabled());

        OverlayState.setPopupOpen(false);
        assertFalse(OverlayState.isPopupOpen());
        OverlayState.initialize(true, true, false, true, false);
        assertTrue(OverlayState.isEnabled());
        assertTrue(OverlayState.isOilEnabled());
        assertFalse(OverlayState.isImmersiveEngineeringEnabled());
        assertTrue(OverlayState.isSimulatedRemote());
        assertFalse(OverlayState.isDimBaseMap());
        assertFalse(OverlayState.isPopupOpen());
    }
}
