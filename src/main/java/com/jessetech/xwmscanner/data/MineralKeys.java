package com.jessetech.xwmscanner.data;

/** The mineral part of a core sample item's synchronized NBT. */
public final class MineralKeys {
    public static final String MINERAL_TRANSLATION_PREFIX = "desc.immersiveengineering.info.mineral.";

    private MineralKeys() {
    }

    public static String translationKeyFromId(String mineralId) {
        if (mineralId == null || mineralId.isBlank()) {
            return MINERAL_TRANSLATION_PREFIX + "unknown";
        }
        String path = mineralId;
        int colon = path.indexOf(':');
        if (colon >= 0) {
            path = path.substring(colon + 1);
        }
        int slash = path.lastIndexOf('/');
        if (slash >= 0) {
            path = path.substring(slash + 1);
        }
        return MINERAL_TRANSLATION_PREFIX + path;
    }
}
