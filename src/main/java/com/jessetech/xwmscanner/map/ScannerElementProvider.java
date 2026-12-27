package com.jessetech.xwmscanner.map;

import java.util.Iterator;
import xaero.map.element.render.ElementRenderLocation;
import xaero.map.element.render.ElementRenderProvider;

/** Supplies the current dimension's elements; layer filters keep just one cursor. */
final class ScannerElementProvider extends ElementRenderProvider {
    private Iterator<OverlayElement> iterator;
    private OverlayElement next;
    private OverlayElement pendingVeil;

    @Override
    public void begin(ElementRenderLocation location, Object context) {
        this.iterator = null;
        this.next = null;
        this.pendingVeil = null;
        if (location == ElementRenderLocation.WORLD_MAP && context instanceof OverlayContext overlayContext
                && overlayContext.mapDimension() != null && OverlayState.isEnabled()) {
            if (OverlayState.isDimBaseMap() && (OverlayState.isOilEnabled()
                    || OverlayState.isImmersiveEngineeringEnabled())) {
                this.pendingVeil = new DimVeilElement(overlayContext.mapDimension(),
                        overlayContext.cameraMapX(), overlayContext.cameraMapZ());
            }
            this.iterator = OverlayRepository.elementsFor(overlayContext.mapDimension()).iterator();
            advance();
        }
    }

    @Override
    public boolean hasNext(ElementRenderLocation location, Object context) {
        return this.pendingVeil != null || this.next != null;
    }

    @Override
    public Object getNext(ElementRenderLocation location, Object context) {
        if (this.pendingVeil != null) {
            OverlayElement veil = this.pendingVeil;
            this.pendingVeil = null;
            return veil;
        }
        OverlayElement result = this.next;
        advance();
        return result;
    }

    @Override
    public void end(ElementRenderLocation location, Object context) {
        this.iterator = null;
        this.next = null;
        this.pendingVeil = null;
    }

    private void advance() {
        this.next = null;
        while (this.iterator != null && this.iterator.hasNext()) {
            OverlayElement candidate = this.iterator.next();
            if (OverlayState.isElementVisible(candidate)) {
                this.next = candidate;
                return;
            }
        }
    }
}
