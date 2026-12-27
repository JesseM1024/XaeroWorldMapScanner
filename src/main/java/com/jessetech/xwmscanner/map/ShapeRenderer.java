package com.jessetech.xwmscanner.map;

import com.jessetech.xwmscanner.data.OilInfo;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

/**
 * Batched geometry for one Xaero element-render pass.
 *
 * <p>All geometry is appended to the one POSITION_COLOR buffer that
 * {@link ScannerElementRenderer} opens before iterating elements and flushes
 * once after its loop. Previously every circle issued two draw calls
 * (thousands per frame when zoomed out).</p>
 *
 * <p>Coordinates below are in Xaero element-local pixels. Every vertex is
 * still transformed through the per-element matrix (which also includes
 * Xaero's GUI-scale/map-scale compensation); never add local offsets directly
 * to a matrix-transformed origin or the geometry comes out multiplied by the
 * GUI scale.</p>
 */
final class ShapeRenderer {
    private static final int TRIG_STEPS = 64;
    private static final float TAU = (float) (Math.PI * 2.0);
    private static final float[] COS = new float[TRIG_STEPS + 1];
    private static final float[] SIN = new float[TRIG_STEPS + 1];
    private static final float[] RINGS_FULL = {0.0F, 0.35F, 0.65F, 0.85F, 1.0F};
    private static final float[] RINGS_MEDIUM = {0.0F, 0.65F, 1.0F};
    private static final float[] RINGS_SMALL = {0.0F, 1.0F};

    static {
        for (int i = 0; i <= TRIG_STEPS; i++) {
            float angle = TAU * i / TRIG_STEPS;
            COS[i] = (float) Math.cos(angle);
            SIN[i] = (float) Math.sin(angle);
        }
    }

    private ShapeRenderer() {
    }

    /** Starts one shared coloured-triangle batch for all elements in this pass. */
    static BufferBuilder beginBatch() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        return buffer;
    }

    /** Uploads the accumulated geometry in a single draw call and restores state. */
    static void endBatch(BufferBuilder buffer) {
        try {
            BufferBuilder.RenderedBuffer rendered = buffer.end();
            if (rendered.isEmpty()) {
                rendered.release();
            } else {
                BufferUploader.drawWithShader(rendered);
            }
        } finally {
            RenderSystem.enableCull();
            RenderSystem.enableBlend();
        }
    }

    static float centerHalfPixels(double mapScale) {
        // The square is deliberately a few local pixels wide at every zoom,
        // so the exact world-column center remains easy to spot.
        return Math.max(7.0F, Math.min(11.0F, (float) mapScale * 1.6F));
    }

    static double centerHitHalfPixels(double mapScale) {
        return centerHalfPixels(mapScale) + 3.0D;
    }

    static double sampleHalfPixels(double mapScale) {
        return Math.max(3.5D, Math.min(7.0D, mapScale * 2.2D));
    }

    static int argb(int alpha, int rgb) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0x00FFFFFF);
    }

    // ---------------------------------------------------------------------
    // Element geometry: local pixels, transformed by the element matrix
    // ---------------------------------------------------------------------

    static void appendOilCell(BufferBuilder buffer, Matrix4f matrix, int halfPixels, OilInfo oil,
                              int threshold, int infiniteThreshold, boolean hovered) {
        float half = halfPixels;
        int rgb = oil.primaryColor(threshold, infiniteThreshold);
        int fillAlpha = oil.fillAlpha(infiniteThreshold);
        if (fillAlpha > 0) {
            appendRectRaw(buffer, matrix, -half, -half, half, half, argb(fillAlpha, rgb));
        }

        if (oil.isNoOil()) {
            appendBorderRaw(buffer, matrix, -half, -half, half, half,
                    argb(hovered ? 230 : 125, rgb), hovered ? 2 : 1);
            float dot = Math.max(1, Math.min(3, halfPixels / 3));
            appendRectRaw(buffer, matrix, -dot, -dot, dot, dot, argb(150, rgb));
        } else if (!oil.isExact()) {
            // The bright centre square distinguishes a scanner's category
            // sample from an exact integrated-server value for the whole chunk.
            float dot = Math.max(1, Math.min(4, halfPixels / 3));
            appendRectRaw(buffer, matrix, -dot, -dot, dot, dot, argb(220, rgb));
            appendBorderRaw(buffer, matrix, -half, -half, half, half,
                    argb(hovered ? 235 : 135, rgb), hovered ? 2 : 1);
        } else {
            appendBorderRaw(buffer, matrix, -half, -half, half, half,
                    argb(hovered ? 245 : 150, rgb), hovered ? 2 : 1);
        }

        if (hovered) {
            appendBorderRaw(buffer, matrix, -half, -half, half, half, 0xD0FFFFFF, 1);
        }
    }

    static void appendVeinField(BufferBuilder buffer, Matrix4f matrix, float radiusPixels, int rgb,
                                int maxAlpha, boolean hovered, float centerHalfPixels) {
        if (radiusPixels > 0.2F) {
            // Hovered circles get the smoothest geometry and full IE-like
            // falloff bands. Non-hovered ones use fewer vertices; vertex alpha
            // still interpolates across every triangle, so even a single band
            // remains a smooth radial gradient.
            float[] rings = hovered ? RINGS_FULL
                    : radiusPixels < 32.0F ? RINGS_SMALL : RINGS_MEDIUM;
            int segments = segmentsForVein(radiusPixels, hovered);
            appendVeinFill(buffer, matrix, radiusPixels, rgb, maxAlpha, rings, segments);

            float thickness = hovered ? 2.0F : 1.2F;
            appendRing(buffer, matrix, radiusPixels, thickness, segments,
                    hovered ? 0xEEFFFFFF : argb(190, rgb));
        }
        // Even when the field itself collapses to sub-pixel size at the
        // farthest zoom, its exact center square remains visible and clickable.
        appendCenterSquareRaw(buffer, matrix, centerHalfPixels, rgb, hovered);
    }

    /** Exact surveyed center when no reliable radius is known. */
    static void appendCenterMarker(BufferBuilder buffer, Matrix4f matrix, float halfPixels,
                                   int rgb, boolean hovered) {
        appendCenterSquareRaw(buffer, matrix, halfPixels, rgb, hovered);
    }

    /** A core-sample observation point; deliberately round, not a vein boundary. */
    static void appendSampleDot(BufferBuilder buffer, Matrix4f matrix, float radiusPixels,
                                int rgb, boolean hovered) {
        int segments = segmentsFor(radiusPixels);
        appendRing(buffer, matrix, radiusPixels + 0.8F, hovered ? 1.8F : 1.2F, segments,
                hovered ? 0xF0FFFFFF : 0xDE11161D);
        appendDisc(buffer, matrix, radiusPixels, segments, argb(232, rgb));
        appendDisc(buffer, matrix, Math.max(1.2F, radiusPixels * 0.33F), segments, 0xFFF7FAFC);
    }

    /** Viewport-sized dim layer, in the same local pixel units as other elements. */
    static void appendViewportVeil(BufferBuilder buffer, Matrix4f matrix,
                                   float halfWidth, float halfHeight, int argb) {
        appendRectRaw(buffer, matrix, -halfWidth, -halfHeight, halfWidth, halfHeight, argb);
    }

    // ---------------------------------------------------------------------
    // Raw local-space geometry
    // ---------------------------------------------------------------------

    private static int segmentsFor(float radiusPixels) {
        if (radiusPixels < 2.5F) {
            return 8;
        }
        if (radiusPixels < 6.0F) {
            return 16;
        }
        if (radiusPixels < 28.0F) {
            return 32;
        }
        return 64;
    }

    private static int segmentsForVein(float radiusPixels, boolean hovered) {
        if (hovered) {
            return radiusPixels < 4.0F ? 32 : 64;
        }
        if (radiusPixels < 1.5F) {
            return 8;
        }
        if (radiusPixels < 8.0F) {
            return 16;
        }
        return 32;
    }

    private static void appendVeinFill(BufferBuilder buffer, Matrix4f matrix, float radius,
                                       int rgb, int maxAlpha, float[] rings, int segments) {
        int step = TRIG_STEPS / segments;
        for (int ring = 0; ring < rings.length - 1; ring++) {
            float innerD = rings[ring];
            float outerD = rings[ring + 1];
            int innerAlpha = alphaAt(innerD, maxAlpha);
            int outerAlpha = alphaAt(outerD, maxAlpha);
            float r0 = radius * innerD;
            float r1 = radius * outerD;
            for (int segment = 0; segment < segments; segment++) {
                int i = segment * step;
                int j = ((segment + 1) % segments) * step;
                float c0 = COS[i];
                float s0 = SIN[i];
                float c1 = COS[j];
                float s1 = SIN[j];

                vertex(buffer, matrix, r0 * c0, r0 * s0, rgb, innerAlpha);
                vertex(buffer, matrix, r1 * c0, r1 * s0, rgb, outerAlpha);
                vertex(buffer, matrix, r0 * c1, r0 * s1, rgb, innerAlpha);

                vertex(buffer, matrix, r0 * c1, r0 * s1, rgb, innerAlpha);
                vertex(buffer, matrix, r1 * c0, r1 * s0, rgb, outerAlpha);
                vertex(buffer, matrix, r1 * c1, r1 * s1, rgb, outerAlpha);
            }
        }
    }

    private static void appendRing(BufferBuilder buffer, Matrix4f matrix,
                                   float radius, float thickness, int segments, int argb) {
        float inner = Math.max(0.0F, radius - thickness);
        float outer = radius + thickness * 0.35F;
        int step = TRIG_STEPS / segments;
        int rgb = argb & 0x00FFFFFF;
        int alpha = (argb >>> 24) & 0xFF;
        for (int segment = 0; segment < segments; segment++) {
            int i = segment * step;
            int j = ((segment + 1) % segments) * step;
            float c0 = COS[i];
            float s0 = SIN[i];
            float c1 = COS[j];
            float s1 = SIN[j];

            vertex(buffer, matrix, inner * c0, inner * s0, rgb, alpha);
            vertex(buffer, matrix, outer * c0, outer * s0, rgb, alpha);
            vertex(buffer, matrix, inner * c1, inner * s1, rgb, alpha);

            vertex(buffer, matrix, inner * c1, inner * s1, rgb, alpha);
            vertex(buffer, matrix, outer * c0, outer * s0, rgb, alpha);
            vertex(buffer, matrix, outer * c1, outer * s1, rgb, alpha);
        }
    }

    private static void appendDisc(BufferBuilder buffer, Matrix4f matrix,
                                   float radius, int segments, int argb) {
        int step = TRIG_STEPS / segments;
        int rgb = argb & 0x00FFFFFF;
        int alpha = (argb >>> 24) & 0xFF;
        for (int segment = 0; segment < segments; segment++) {
            int i = segment * step;
            int j = ((segment + 1) % segments) * step;
            vertex(buffer, matrix, 0.0F, 0.0F, rgb, alpha);
            vertex(buffer, matrix, radius * COS[i], radius * SIN[i], rgb, alpha);
            vertex(buffer, matrix, radius * COS[j], radius * SIN[j], rgb, alpha);
        }
    }

    private static void appendCenterSquareRaw(BufferBuilder buffer, Matrix4f matrix,
                                              float half, int rgb, boolean hovered) {
        float outer = half + 1.0F;
        appendRectRaw(buffer, matrix, -outer, -outer, outer, outer,
                hovered ? 0xF6FFFFFF : 0xE60C1116);
        appendRectRaw(buffer, matrix, -half, -half, half, half, argb(250, rgb));
        float core = Math.max(0.8F, half * 0.28F);
        appendRectRaw(buffer, matrix, -core, -core, core, core, 0xFFF8FAFC);
    }

    private static void appendBorderRaw(BufferBuilder buffer, Matrix4f matrix,
                                        float left, float top, float right, float bottom,
                                        int argb, int thickness) {
        float t = Math.max(1, thickness);
        appendRectRaw(buffer, matrix, left, top, right, top + t, argb);
        appendRectRaw(buffer, matrix, left, bottom - t, right, bottom, argb);
        appendRectRaw(buffer, matrix, left, top + t, left + t, bottom - t, argb);
        appendRectRaw(buffer, matrix, right - t, top + t, right, bottom - t, argb);
    }

    private static void appendRectRaw(BufferBuilder buffer, Matrix4f matrix,
                                      float left, float top, float right, float bottom, int argb) {
        int rgb = argb & 0x00FFFFFF;
        int alpha = (argb >>> 24) & 0xFF;
        vertex(buffer, matrix, left, top, rgb, alpha);
        vertex(buffer, matrix, left, bottom, rgb, alpha);
        vertex(buffer, matrix, right, bottom, rgb, alpha);
        vertex(buffer, matrix, left, top, rgb, alpha);
        vertex(buffer, matrix, right, bottom, rgb, alpha);
        vertex(buffer, matrix, right, top, rgb, alpha);
    }

    private static int alphaAt(float normalizedDistance, int maxAlpha) {
        float clamped = Math.max(0.0F, Math.min(1.0F, normalizedDistance));
        float saturation = 1.0F - clamped * clamped * (3.0F - 2.0F * clamped);
        return Math.round(maxAlpha * saturation);
    }

    private static void vertex(BufferBuilder buffer, Matrix4f matrix,
                               float localX, float localY, int rgb, int alpha) {
        buffer.vertex(matrix, localX, localY, 0.0F)
                .color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF,
                        Math.max(0, Math.min(255, alpha)))
                .endVertex();
    }
}
