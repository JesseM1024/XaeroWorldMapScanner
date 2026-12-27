package com.jessetech.xwmscanner.map;

import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import xaero.map.element.render.ElementRenderer;
import xaero.map.element.render.ElementRenderInfo;
import xaero.map.element.render.ElementRenderLocation;
import xaero.map.graphics.renderer.multitexture.MultiTextureRenderTypeRendererProvider;

/**
 * Xaero World Map element renderer. One batch is opened in preRender, all
 * element geometry is appended in renderElement, and exactly one draw call is
 * made in postRender. Xaero calls this sequence for the main pass and again
 * for the previously hovered element (which is rendered on top).
 */
final class ScannerElementRenderer extends ElementRenderer {
    private final OverlayContext overlayContext;
    private BufferBuilder batch;

    ScannerElementRenderer() {
        this(new OverlayContext());
    }

    private ScannerElementRenderer(OverlayContext context) {
        super(context, new ScannerElementProvider(), new ScannerElementReader());
        this.overlayContext = context;
    }

    @Override
    public void preRender(ElementRenderInfo renderInfo, MultiBufferSource.BufferSource vanillaBufferSource,
                          MultiTextureRenderTypeRendererProvider rendererProvider, boolean shadow) {
        // Always refresh context, even while the overlay is disabled, so the
        // control panel can still report/filter the dimension currently viewed.
        this.overlayContext.updateFrom(renderInfo);
        this.batch = null;
        if (!shadow && OverlayState.isEnabled()) {
            this.batch = ShapeRenderer.beginBatch();
        }
    }

    @Override
    public void postRender(ElementRenderInfo renderInfo, MultiBufferSource.BufferSource vanillaBufferSource,
                           MultiTextureRenderTypeRendererProvider rendererProvider, boolean shadow) {
        if (this.batch != null) {
            ShapeRenderer.endBatch(this.batch);
            this.batch = null;
        }
    }

    @Override
    public void renderElementShadow(Object element, boolean hovered, float optionalScale, double partialX,
                                    double partialY, ElementRenderInfo renderInfo, GuiGraphics guiGraphics,
                                    MultiBufferSource.BufferSource vanillaBufferSource,
                                    MultiTextureRenderTypeRendererProvider rendererProvider) {
        // No shadow pass: coloured fields are already translucent.
    }

    @Override
    public boolean renderElement(Object element, boolean hovered, double optionalDepth, float optionalScale,
                                 double partialX, double partialY, ElementRenderInfo renderInfo,
                                 GuiGraphics guiGraphics, MultiBufferSource.BufferSource vanillaBufferSource,
                                 MultiTextureRenderTypeRendererProvider rendererProvider) {
        if (this.batch == null || !(element instanceof OverlayElement overlay)) {
            return false;
        }
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(partialX, partialY, 0.0);
        overlay.appendGeometry(this.batch, guiGraphics.pose().last().pose(), renderInfo,
                this.overlayContext, hovered);
        guiGraphics.pose().popPose();
        return true;
    }

    @Override
    public boolean shouldRender(ElementRenderLocation location, boolean shadow) {
        // Keep receiving preRender for map-dimension tracking while disabled.
        // Provider emits nothing and no batch is opened unless enabled.
        return !shadow && location == ElementRenderLocation.WORLD_MAP;
    }

    @Override
    public boolean shouldRenderHovered(boolean shadow) {
        return !shadow && OverlayState.isEnabled();
    }

    @Override
    public int getOrder() {
        // Below Xaero's claims (150), players (200) and waypoints (200).
        return 100;
    }

    ResourceKey<Level> mapDimension() {
        return this.overlayContext.mapDimension();
    }
}
