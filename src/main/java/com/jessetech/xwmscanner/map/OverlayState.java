package com.jessetech.xwmscanner.map;

import com.jessetech.xwmscanner.data.CoreSample;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Runtime switches and filters. Config supplies the initial values; the
 * map-screen scanner button and its collapsible panel change them at runtime.
 * Everything here is touched on the client thread only.
 */
public final class OverlayState {
    public static final int OIL_TIER_NONE = 1;
    public static final int OIL_TIER_LOW = 2;
    public static final int OIL_TIER_HIGH = 4;
    public static final int OIL_TIER_BOTTOMLESS = 8;
    public static final int OIL_TIER_ALL = OIL_TIER_NONE | OIL_TIER_LOW | OIL_TIER_HIGH | OIL_TIER_BOTTOMLESS;

    private static boolean enabled;
    private static boolean oil;
    private static boolean immersiveEngineering;
    private static boolean simulatedRemote;
    private static boolean dimBaseMap = true;
    private static boolean popupOpen;
    private static int oilTierMask = OIL_TIER_ALL;
    private static final Set<String> mineralFilter = new LinkedHashSet<>();

    private OverlayState() {
    }

    public static void initialize(boolean showOverlay, boolean showOil, boolean showImmersiveEngineering,
                                  boolean simulateDedicatedServer, boolean darkenBaseMap) {
        enabled = showOverlay;
        oil = showOil;
        immersiveEngineering = showImmersiveEngineering;
        simulatedRemote = simulateDedicatedServer;
        dimBaseMap = darkenBaseMap;
        popupOpen = false;
        oilTierMask = OIL_TIER_ALL;
        mineralFilter.clear();
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void toggleEnabled() {
        enabled = !enabled;
    }

    public static boolean isLayerEnabled(OverlayElement.Layer layer) {
        return layer == OverlayElement.Layer.OIL ? oil : immersiveEngineering;
    }

    public static boolean isOilEnabled() {
        return oil;
    }

    public static void toggleOil() {
        oil = !oil;
    }

    public static boolean isImmersiveEngineeringEnabled() {
        return immersiveEngineering;
    }

    public static void toggleImmersiveEngineering() {
        immersiveEngineering = !immersiveEngineering;
    }

    /** When true, no integrated-server scan is requested or accepted (simulates a remote server). */
    public static boolean isSimulatedRemote() {
        return simulatedRemote;
    }

    public static void toggleSimulatedRemote() {
        simulatedRemote = !simulatedRemote;
    }

    public static boolean isDimBaseMap() {
        return dimBaseMap;
    }

    public static void toggleDimBaseMap() {
        dimBaseMap = !dimBaseMap;
    }

    public static boolean isPopupOpen() {
        return popupOpen;
    }

    public static void togglePopup() {
        popupOpen = !popupOpen;
    }

    public static void setPopupOpen(boolean open) {
        popupOpen = open;
    }

    public static int oilTierMask() {
        return oilTierMask;
    }

    /**
     * Multi-select oil tiers. From the unfiltered state the first click picks
     * just that tier; further clicks add/remove tiers. Clearing the last tier
     * returns to "all" instead of leaving an unexplainable empty filter.
     */
    public static void toggleOilTier(int tierBit) {
        if ((tierBit & OIL_TIER_ALL) == 0 || Integer.bitCount(tierBit) != 1) {
            return;
        }
        if (oilTierMask == OIL_TIER_ALL) {
            oilTierMask = tierBit;
        } else {
            oilTierMask ^= tierBit;
            if (oilTierMask == 0) {
                oilTierMask = OIL_TIER_ALL;
            }
        }
    }

    public static void clearOilFilter() {
        oilTierMask = OIL_TIER_ALL;
    }

    public static Set<String> mineralFilter() {
        return Collections.unmodifiableSet(mineralFilter);
    }

    public static boolean isMineralFilterActive() {
        return !mineralFilter.isEmpty();
    }

    /**
     * Multi-select mineral types. An empty set means all mineral types; from
     * that state the first click selects just one type.
     */
    public static void toggleMineral(String translationKey) {
        if (mineralFilter.contains(translationKey)) {
            mineralFilter.remove(translationKey);
            return;
        }
        mineralFilter.add(translationKey);
    }

    public static void clearMineralFilter() {
        mineralFilter.clear();
    }

    /**
     * Applies the layer switches and mineral/oil filters but ignores the
     * master switch. Used by the panel statistics so they remain meaningful
     * while the rendering is still off.
     */
    public static boolean isFilteredIn(OverlayElement element) {
        if (!isLayerEnabled(element.layer())) {
            return false;
        }
        if (element instanceof OilChunkElement oilCell) {
            return (oilTierMask & oilCell.oilTier()) != 0;
        }
        if (element instanceof VeinFieldElement field) {
            return matchesMineral(field.mineralKey());
        }
        if (element instanceof VeinCenterElement center) {
            return matchesMineral(center.mineralKey());
        }
        if (element instanceof CoreSampleElement sampleElement) {
            if (mineralFilter.isEmpty()) {
                return true;
            }
            CoreSample sample = sampleElement.sample();
            for (CoreSample.SampleVein vein : sample.veins()) {
                if (mineralFilter.contains(vein.mineralKey())) {
                    return true;
                }
            }
            return false;
        }
        return false;
    }

    /** True when the master switch, layer switches and filters all admit this element. */
    public static boolean isElementVisible(OverlayElement element) {
        return enabled && isFilteredIn(element);
    }

    private static boolean matchesMineral(String translationKey) {
        return mineralFilter.isEmpty() || mineralFilter.contains(translationKey);
    }
}
