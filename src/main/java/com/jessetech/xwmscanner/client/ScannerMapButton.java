package com.jessetech.xwmscanner.client;

import com.jessetech.xwmscanner.map.OverlayState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** Compact top-left map-screen button; opens the scanner panel on click. */
final class ScannerMapButton extends AbstractWidget {
    private final ScannerControlPanel panel;

    ScannerMapButton(int x, int y, int width, int height, ScannerControlPanel panel) {
        super(x, y, width, height, Component.translatable("gui.xaeroworldmapscanner.button"));
        this.panel = panel;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        int left = this.getX();
        int top = this.getY();
        int right = left + this.getWidth();
        int bottom = top + this.getHeight();
        boolean enabled = OverlayState.isEnabled();
        int border = OverlayState.isPopupOpen() ? 0xFFFFD27F
                : enabled ? 0xFF4BAF91 : 0xFF52677C;
        int background = this.isHovered() ? 0xF5263444 : 0xE9151F2A;
        graphics.fill(left + 1, top + 1, right - 1, bottom - 1, background);
        graphics.fill(left, top, right, top + 1, border);
        graphics.fill(left, bottom - 1, right, bottom, border);
        graphics.fill(left, top + 1, left + 1, bottom - 1, border);
        graphics.fill(right - 1, top + 1, right, bottom - 1, border);

        int dot = enabled ? 0xFF69E5B4 : 0xFF8898A8;
        graphics.fill(left + 8, top + 7, left + 14, top + 13, dot);
        graphics.drawString(minecraft.font, this.getMessage(), left + 19, top + 6,
                enabled ? 0xFFF4F8FB : 0xFFCCD7E2, true);
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        this.playDownSound(Minecraft.getInstance().getSoundManager());
        OverlayState.togglePopup();
        this.panel.visible = OverlayState.isPopupOpen();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narration) {
        this.defaultButtonNarrationText(narration);
    }
}
