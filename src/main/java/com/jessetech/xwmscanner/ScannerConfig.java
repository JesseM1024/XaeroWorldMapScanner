package com.jessetech.xwmscanner;

import net.minecraftforge.common.ForgeConfigSpec;

/** Client config. These values are the initial state for the map-screen control panel. */
public final class ScannerConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.BooleanValue SHOW_OIL;
    public static final ForgeConfigSpec.BooleanValue SHOW_IMMERSIVE_ENGINEERING;
    public static final ForgeConfigSpec.BooleanValue SIMULATE_DEDICATED_SERVER;
    public static final ForgeConfigSpec.BooleanValue DIM_BASE_MAP;
    public static final ForgeConfigSpec.IntValue SCAN_MARGIN_CHUNKS;
    public static final ForgeConfigSpec.IntValue SCAN_INTERVAL_TICKS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("Xaero World Map Scanner (client only)").push("general");
        ENABLED = builder.comment("Start with the resource overlay enabled. The map-screen button can still toggle it at runtime.")
                .define("enabled", false);
        SHOW_OIL = builder.comment("Start with the Create: Diesel Generators oil layer enabled.")
                .define("showOil", false);
        SHOW_IMMERSIVE_ENGINEERING = builder.comment("Start with the Immersive Engineering mineral layer enabled.")
                .define("showImmersiveEngineering", false);
        SIMULATE_DEDICATED_SERVER = builder.comment("Start with integrated-server direct reading disabled, to simulate a dedicated server in single-player.")
                .define("simulateDedicatedServer", false);
        DIM_BASE_MAP = builder.comment("Darken the Xaero map with a translucent charcoal layer while a resource layer is being rendered.")
                .define("dimBaseMap", true);
        SCAN_MARGIN_CHUNKS = builder.comment("Extra chunks beyond the integrated server's view distance to query, capped at 32 chunks radius.")
                .defineInRange("scanMarginChunks", 1, 0, 8);
        SCAN_INTERVAL_TICKS = builder.comment("Refresh interval for integrated-server exact data while the map stays open; opening the map always refreshes.")
                .defineInRange("scanIntervalTicks", 600, 20, 1200);
        builder.pop();
        SPEC = builder.build();
    }

    private ScannerConfig() {
    }
}
