package com.jessetech.xwmscanner.map;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import xaero.map.element.render.ElementRenderInfo;

/** State shared by the Xaero element renderer, provider and reader callbacks. */
public final class OverlayContext {
    ResourceKey<Level> mapDimension;
    double coordinateFactor = 1.0;
    double scale = 1.0;
    double cameraMapX;
    double cameraMapZ;
    double viewportWidth;
    double viewportHeight;
    double hoverWorldX;
    double hoverWorldZ;

    void updateFrom(ElementRenderInfo info) {
        this.mapDimension = info.mapDimension;
        this.scale = info.scale;
        this.cameraMapX = info.renderPos.x;
        this.cameraMapZ = info.renderPos.z;
        this.viewportWidth = Math.max(1, Minecraft.getInstance().getWindow().getWidth());
        this.viewportHeight = Math.max(1, Minecraft.getInstance().getWindow().getHeight());
        if (info.renderEntityDimension != null && info.renderEntityDimension.equals(info.mapDimension)) {
            this.coordinateFactor = 1.0;
        } else {
            double factor = info.backgroundCoordinateScale / info.renderEntityDimensionScale;
            this.coordinateFactor = Double.isFinite(factor) && factor > 0.0 ? factor : 1.0;
        }
    }

    void recordHover(double mouseMapX, double mouseMapZ) {
        // GuiMap passes mouse coordinates already expressed in the displayed
        // map dimension's block coordinate space.
        this.hoverWorldX = mouseMapX;
        this.hoverWorldZ = mouseMapZ;
    }

    public ResourceKey<Level> mapDimension() {
        return this.mapDimension;
    }

    public double coordinateFactor() {
        return this.coordinateFactor;
    }

    public double scale() {
        return this.scale;
    }

    double cameraMapX() {
        return this.cameraMapX;
    }

    double cameraMapZ() {
        return this.cameraMapZ;
    }

    double viewportWidth() {
        return this.viewportWidth;
    }

    double viewportHeight() {
        return this.viewportHeight;
    }

    public double hoverWorldX() {
        return this.hoverWorldX;
    }

    public double hoverWorldZ() {
        return this.hoverWorldZ;
    }
}
