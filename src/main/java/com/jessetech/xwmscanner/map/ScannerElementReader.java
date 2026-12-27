package com.jessetech.xwmscanner.map;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import xaero.lib.client.gui.widget.Tooltip;
import xaero.map.element.render.ElementReader;
import xaero.map.element.render.ElementRenderLocation;

/** Adapts OverlayElement geometry and tooltips to Xaero's element API. */
final class ScannerElementReader extends ElementReader {
    @Override
    public boolean isHidden(Object element, Object context) {
        if (!(element instanceof OverlayElement overlay) || !(context instanceof OverlayContext overlayContext)) {
            return true;
        }
        ResourceKey<Level> mapDimension = overlayContext.mapDimension();
        return mapDimension == null || !overlay.dimension().equals(mapDimension);
    }

    @Override
    public double getRenderX(Object element, Object context, float partialTicks) {
        return ((OverlayElement) element).centerX() * ((OverlayContext) context).coordinateFactor();
    }

    @Override
    public double getRenderZ(Object element, Object context, float partialTicks) {
        return ((OverlayElement) element).centerZ() * ((OverlayContext) context).coordinateFactor();
    }

    @Override
    public int getInteractionBoxLeft(Object element, Object context, float partialTicks) {
        return -halfPixels(element, context);
    }

    @Override
    public int getInteractionBoxRight(Object element, Object context, float partialTicks) {
        return halfPixels(element, context);
    }

    @Override
    public int getInteractionBoxTop(Object element, Object context, float partialTicks) {
        return -halfPixels(element, context);
    }

    @Override
    public int getInteractionBoxBottom(Object element, Object context, float partialTicks) {
        return halfPixels(element, context);
    }

    @Override
    public int getRenderBoxLeft(Object element, Object context, float partialTicks) {
        return -halfPixels(element, context);
    }

    @Override
    public int getRenderBoxRight(Object element, Object context, float partialTicks) {
        return halfPixels(element, context);
    }

    @Override
    public int getRenderBoxTop(Object element, Object context, float partialTicks) {
        return -halfPixels(element, context);
    }

    @Override
    public int getRenderBoxBottom(Object element, Object context, float partialTicks) {
        return halfPixels(element, context);
    }

    private static int halfPixels(Object element, Object context) {
        return (int) Math.ceil(((OverlayElement) element).hitHalfPixels((OverlayContext) context));
    }

    @Override
    public float getBoxScale(ElementRenderLocation location, Object element, Object context) {
        return 1.0F;
    }

    @Override
    public boolean isInteractable(ElementRenderLocation location, Object element) {
        return location == ElementRenderLocation.WORLD_MAP && element instanceof OverlayElement
                && !(element instanceof DimVeilElement);
    }

    @Override
    public boolean isHoveredOnMap(ElementRenderLocation location, Object element, double mouseX, double mouseZ,
                                  double scale, double screenSizeBasedScale, double rendererDimDiv,
                                  Object context, float partialTicks) {
        boolean hovered = super.isHoveredOnMap(location, element, mouseX, mouseZ, scale,
                screenSizeBasedScale, rendererDimDiv, context, partialTicks);
        if (hovered && context instanceof OverlayContext overlayContext) {
            overlayContext.recordHover(mouseX, mouseZ);
        }
        return hovered;
    }

    @Override
    public int getLeftSideLength(Object element, Minecraft minecraft) {
        return 0;
    }

    @Override
    public String getMenuName(Object element) {
        return "XWMS";
    }

    @Override
    public String getFilterName(Object element) {
        return "XWMS";
    }

    @Override
    public int getMenuTextFillLeftPadding(Object element) {
        return 0;
    }

    @Override
    public int getRightClickTitleBackgroundColor(Object element) {
        return 0xFF263238;
    }

    @Override
    public boolean shouldScaleBoxWithOptionalScale() {
        return false;
    }

    @Override
    public Tooltip getTooltip(Object element, Object context, boolean overMenu) {
        if (!(element instanceof OverlayElement overlay) || element instanceof DimVeilElement) {
            return null;
        }
        return new ScannerTooltip(overlay.tooltipLines((OverlayContext) context));
    }
}
