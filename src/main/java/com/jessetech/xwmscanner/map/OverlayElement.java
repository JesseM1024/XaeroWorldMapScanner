package com.jessetech.xwmscanner.map;

import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import xaero.map.element.render.ElementRenderInfo;

/**
 * One drawable map element. Xaero calls reader.getRenderX/Z to position it in
 * map coordinates, then invokes renderElement() in a pixel-sized local
 * coordinate system. Geometry sizes must therefore be multiplied by the
 * current map scale; hit testing uses the same pixel half-extent.
 *
 * <p>Geometry is appended to the renderer's shared batch, never uploaded per
 * element. {@code matrix} already includes the element origin and Xaero's
 * fractional pixel offset.</p>
 */
public interface OverlayElement {
    enum Layer {
        OIL,
        IMMERSIVE_ENGINEERING
    }

    ResourceKey<Level> dimension();

    Layer layer();

    double centerX();

    double centerZ();

    /** Half width/height of the hit box in screen pixels for the current frame. */
    double hitHalfPixels(OverlayContext context);

    /** Appends screen-pixel geometry to the shared batch. */
    void appendGeometry(BufferBuilder buffer, Matrix4f matrix, ElementRenderInfo info,
                        OverlayContext context, boolean hovered);

    /** Structured tooltip lines; the custom tooltip handles wrapping and spacing. */
    List<Component> tooltipLines(OverlayContext context);
}
