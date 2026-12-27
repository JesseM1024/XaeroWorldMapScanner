package com.jessetech.xwmscanner.map;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import xaero.lib.client.gui.widget.Tooltip;

/**
 * Xaero's stock Tooltip uses TextSplitter's word-wrap, whose newline markers
 * do not survive adjacent components with the same style (the old tooltip
 * merged all lines into one). We keep structured lines and lay them out
 * ourselves, wrapping only lines that are wider than the box.
 */
final class ScannerTooltip extends Tooltip {
    private static final int MAX_TEXT_WIDTH = 220;
    private static final int LINE_HEIGHT = 10;
    private static final int PADDING_X = 8;
    private static final int PADDING_Y = 6;

    private final List<Component> sourceLines;
    private int cachedWrapWidth = -1;
    private List<FormattedCharSequence> cachedWrapped = List.of();

    ScannerTooltip(List<Component> lines) {
        super(1);
        this.sourceLines = List.copyOf(lines);
    }

    private List<FormattedCharSequence> wrapped(Font font, int maxWidth) {
        if (this.cachedWrapWidth != maxWidth) {
            List<FormattedCharSequence> result = new ArrayList<>();
            for (Component line : this.sourceLines) {
                result.addAll(font.split(line, maxWidth));
            }
            this.cachedWrapped = List.copyOf(result);
            this.cachedWrapWidth = maxWidth;
        }
        return this.cachedWrapped;
    }

    @Override
    public void drawBox(GuiGraphics graphics, int mouseX, int mouseY, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        int wrapWidth = Math.max(80, Math.min(MAX_TEXT_WIDTH, width - 32));
        List<FormattedCharSequence> lines = this.wrapped(font, wrapWidth);
        int textWidth = 0;
        for (FormattedCharSequence line : lines) {
            textWidth = Math.max(textWidth, font.width(line));
        }

        int boxWidth = Math.min(wrapWidth + PADDING_X * 2, Math.max(96, textWidth + PADDING_X * 2));
        int boxHeight = lines.size() * LINE_HEIGHT + PADDING_Y * 2 - 1;

        int drawX = mouseX + 12;
        if (drawX + boxWidth > width - 4) {
            drawX = mouseX - 12 - boxWidth;
        }
        int maxX = Math.max(4, width - boxWidth - 4);
        drawX = Math.max(4, Math.min(maxX, drawX));

        int drawY = mouseY + 10;
        if (drawY + boxHeight > height - 4) {
            drawY = mouseY - 10 - boxHeight;
        }
        int maxY = Math.max(4, height - boxHeight - 4);
        drawY = Math.max(4, Math.min(maxY, drawY));

        graphics.fill(drawX - 1, drawY - 1, drawX + boxWidth + 1, drawY + boxHeight + 1, 0xFF526A82);
        graphics.fill(drawX, drawY, drawX + boxWidth, drawY + boxHeight, 0xF5131A23);
        graphics.fill(drawX + 1, drawY + 1, drawX + boxWidth - 1, drawY + 2, 0x66D7B56D);

        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(font, lines.get(i), drawX + PADDING_X,
                    drawY + PADDING_Y + i * LINE_HEIGHT, 0xFFFFFFFF, false);
        }
    }

    @Override
    public Component getLine(int line) {
        return this.sourceLines.get(line);
    }

    @Override
    public String getPlainText() {
        StringBuilder builder = new StringBuilder();
        for (Component line : this.sourceLines) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(line.getString());
        }
        return builder.toString();
    }
}
