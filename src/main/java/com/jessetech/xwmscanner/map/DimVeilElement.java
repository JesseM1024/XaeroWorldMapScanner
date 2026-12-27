package com.jessetech.xwmscanner.map;

import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import xaero.map.element.render.ElementRenderInfo;

/**
 * One synthetic, non-interactive element that darkens the Xaero base map with
 * translucent charcoal while a resource layer is drawn. It is emitted before
 * the real elements so only the original map is subdued: our coloured oil
 * cells and mineral circles remain bright and readable on top.
 */
final class DimVeilElement implements OverlayElement {
    static final int VEIL_COLOR = 0x7010151C;

    private final ResourceKey<Level> dimension;
    private final double cameraX;
    private final double cameraZ;

    DimVeilElement(ResourceKey<Level> dimension, double cameraX, double cameraZ) {
        this.dimension = dimension;
        this.cameraX = cameraX;
        this.cameraZ = cameraZ;
    }

    @Override
    public ResourceKey<Level> dimension() {
        return this.dimension;
    }

    @Override
    public Layer layer() {
        return Layer.OIL;
    }

    @Override
    public double centerX() {
        return this.cameraX;
    }

    @Override
    public double centerZ() {
        return this.cameraZ;
    }

    @Override
    public double hitHalfPixels(OverlayContext context) {
        return 0.0;
    }

    @Override
    public void appendGeometry(BufferBuilder buffer, Matrix4f matrix, ElementRenderInfo info,
                               OverlayContext context, boolean hovered) {
        ShapeRenderer.appendViewportVeil(buffer, matrix,
                (float) (context.viewportWidth() / 2.0 + 4.0),
                (float) (context.viewportHeight() / 2.0 + 4.0), VEIL_COLOR);
    }

    @Override
    public List<Component> tooltipLines(OverlayContext context) {
        return List.of();
    }
}
