package com.jessetech.xwmscanner.map;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import xaero.map.WorldMap;
import xaero.map.element.MapElementRenderHandler;

/** Idempotently adds our element renderer after Xaero has built its handler. */
public final class OverlayRegistration {
    private static MapElementRenderHandler registeredOn;
    private static ScannerElementRenderer renderer;

    private OverlayRegistration() {
    }

    public static void ensureRegistered() {
        MapElementRenderHandler handler = WorldMap.mapElementRenderHandler;
        if (handler == null || handler == registeredOn) {
            return;
        }
        renderer = new ScannerElementRenderer();
        handler.add(renderer);
        registeredOn = handler;
    }

    public static ResourceKey<Level> currentMapDimension() {
        return renderer == null ? null : renderer.mapDimension();
    }
}
