package com.jessetech.xwmscanner.client;

import com.jessetech.xwmscanner.data.VeinInfo;
import com.jessetech.xwmscanner.map.OverlayRegistration;
import com.jessetech.xwmscanner.map.OverlayRepository;
import com.jessetech.xwmscanner.map.OverlayState;
import com.jessetech.xwmscanner.scan.IntegratedScanner;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Collapsible map-screen control panel. The always-visible UI is only the
 * small ScannerMapButton; this panel appears at the top-left after clicking
 * it (or the Xaero settings button's sibling region is left untouched).
 *
 * <p>All state lives in OverlayState; this class only lays out / paints the
 * controls and dispatches the clicked hit rectangle. No keyboard shortcuts
 * are registered.</p>
 */
final class ScannerControlPanel extends AbstractWidget {
    private static final int PREFERRED_WIDTH = 336;
    private static final int PADDING = 10;
    private static final int ROW_STEP = 15;
    private static final int ROW_HEIGHT = 14;
    private static final int CHIP_GAP = 4;
    private static final int CHIP_HEIGHT = 14;
    private static final int MINERAL_ROW_STEP = 16;
    private static final int MAX_MINERAL_ROWS = 5;
    private static final int BASE_CONTENT_REL = 140;

    private static final int COLOR_PANEL = 0xF2131B25;
    private static final int COLOR_BORDER = 0xFF526B82;
    private static final int COLOR_GOLD = 0xFFFFD58A;
    private static final int COLOR_TEXT = 0xFFF1F6FA;
    private static final int COLOR_MUTED = 0xFFA8B8C8;
    private static final int COLOR_DIM = 0xFF7F93A6;
    private static final int COLOR_GREEN = 0xFF7CE3B8;
    private static final int COLOR_YELLOW = 0xFFFFD27F;

    private final List<Hit> hits = new ArrayList<>();
    private int mineralScrollRow;
    private int mineralTotalRows;
    private int mineralVisibleRows;

    ScannerControlPanel(int x, int y) {
        this(x, y, preferredWidth(x));
    }

    private ScannerControlPanel(int x, int y, int width) {
        super(x, y, width, 180, Component.translatable("gui.xaeroworldmapscanner.panel.title"));
        this.visible = OverlayState.isPopupOpen();
    }

    private static int preferredWidth(int x) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen == null) {
            return PREFERRED_WIDTH;
        }
        int available = minecraft.screen.width - x - 6;
        return Math.max(180, Math.min(PREFERRED_WIDTH, available));
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        int x = this.getX();
        int y = this.getY();
        int width = this.getWidth();
        int inner = width - PADDING * 2;
        this.hits.clear();

        ResourceKey<Level> dimension = currentDimension(minecraft);
        boolean oilEnabled = OverlayState.isOilEnabled();
        boolean ieEnabled = OverlayState.isImmersiveEngineeringEnabled();
        List<String> minerals = ieEnabled && dimension != null
                ? OverlayRepository.availableMinerals(dimension) : List.of();
        int columns = inner >= 300 ? 3 : inner >= 190 ? 2 : 1;
        int totalItems = minerals.isEmpty() ? 0 : minerals.size() + 1;
        int totalRows = totalItems == 0 ? 0 : (totalItems + columns - 1) / columns;
        int visibleRows = Math.min(totalRows, MAX_MINERAL_ROWS);
        int maxScroll = Math.max(0, totalRows - visibleRows);
        this.mineralScrollRow = Math.max(0, Math.min(this.mineralScrollRow, maxScroll));
        this.mineralTotalRows = totalRows;
        this.mineralVisibleRows = visibleRows;

        OverlayRepository.Stats stats = dimension == null
                ? new OverlayRepository.Stats(0, 0, 0, 0) : OverlayRepository.statsFor(dimension);
        boolean remoteLike = minecraft.getSingleplayerServer() == null || OverlayState.isSimulatedRemote();
        boolean showHint = remoteLike && (oilEnabled || ieEnabled) && stats.total() == 0;

        // First compute the dynamic height (used for the background and for
        // AbstractWidget's hit bounds). The actual draw pass mirrors this.
        int plannedRel = BASE_CONTENT_REL;
        if (showHint) {
            plannedRel += 11;
        }
        if (oilEnabled) {
            plannedRel += 30;
        }
        if (ieEnabled) {
            if (minerals.isEmpty()) {
                plannedRel += 21;
            } else {
                plannedRel += 9 + (visibleRows * MINERAL_ROW_STEP - 2) + 7;
            }
        }
        int panelHeight = plannedRel + 3;
        this.setHeight(panelHeight);

        // Panel background and 1px silhouette.
        graphics.fill(x, y, x + width, y + panelHeight, COLOR_PANEL);
        graphics.fill(x, y, x + width, y + 1, COLOR_BORDER);
        graphics.fill(x, y + panelHeight - 1, x + width, y + panelHeight, COLOR_BORDER);
        graphics.fill(x, y + 1, x + 1, y + panelHeight - 1, COLOR_BORDER);
        graphics.fill(x + width - 1, y + 1, x + width, y + panelHeight - 1, COLOR_BORDER);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 2, 0x55D7B56D);

        int left = x + PADDING;
        int right = x + width - PADDING;
        int rel = 7;
        graphics.drawString(font, this.getMessage(), left, y + rel, COLOR_GOLD, true);

        int closeX = right - 16;
        int closeY = y + 4;
        graphics.fill(closeX, closeY, closeX + 16, closeY + 14, 0xFF1A2633);
        String closeLabel = Component.translatable("gui.xaeroworldmapscanner.close").getString();
        graphics.drawString(font, closeLabel, closeX + (16 - font.width(closeLabel)) / 2,
                closeY + 3, 0xFFC7D4E1, false);
        this.hits.add(new Hit(closeX, closeY, closeX + 16, closeY + 14, Action.CLOSE, 0, null));

        graphics.fill(left, y + 20, right, y + 21, 0xFF34485D);

        String[] rowKeys = {
                "gui.xaeroworldmapscanner.row.enabled",
                "gui.xaeroworldmapscanner.row.oil",
                "gui.xaeroworldmapscanner.row.ie",
                "gui.xaeroworldmapscanner.row.simulate",
                "gui.xaeroworldmapscanner.row.dim"
        };
        boolean[] rowStates = {
                OverlayState.isEnabled(),
                oilEnabled,
                ieEnabled,
                OverlayState.isSimulatedRemote(),
                OverlayState.isDimBaseMap()
        };
        Action[] rowActions = {
                Action.TOGGLE_ENABLED,
                Action.TOGGLE_OIL,
                Action.TOGGLE_IE,
                Action.TOGGLE_SIMULATE,
                Action.TOGGLE_DIM
        };
        for (int i = 0; i < rowKeys.length; i++) {
            int rowTop = y + 24 + i * ROW_STEP;
            drawToggleRow(graphics, font, x + 8, rowTop, width - 16, rowKeys[i], rowStates[i], rowActions[i]);
        }

        graphics.fill(left, y + 101, right, y + 102, 0xFF34485D);

        boolean integratedHost = minecraft.getSingleplayerServer() != null;
        String modeKey;
        int modeColor;
        if (integratedHost && OverlayState.isSimulatedRemote()) {
            modeKey = "gui.xaeroworldmapscanner.mode.simulated";
            modeColor = COLOR_YELLOW;
        } else if (integratedHost) {
            modeKey = "gui.xaeroworldmapscanner.mode.integrated";
            modeColor = COLOR_GREEN;
        } else {
            modeKey = "gui.xaeroworldmapscanner.mode.remote";
            modeColor = COLOR_YELLOW;
        }
        graphics.drawString(font, ellipsize(font, Component.translatable(modeKey).getString(), inner),
                left, y + 106, modeColor, false);

        String statsLine = Component.translatable("gui.xaeroworldmapscanner.stats",
                stats.oilChunks(), stats.veinFields(), stats.veinCenters(), stats.coreSamples()).getString();
        graphics.drawString(font, ellipsize(font, statsLine, inner), left, y + 117, COLOR_MUTED, false);

        String swatches = Component.translatable("gui.xaeroworldmapscanner.swatches").getString();
        graphics.drawString(font, ellipsize(font, swatches, inner), left, y + 128, COLOR_DIM, false);

        rel = BASE_CONTENT_REL;
        if (showHint) {
            String hint = Component.translatable("gui.xaeroworldmapscanner.hint.remote").getString();
            graphics.drawString(font, ellipsize(font, hint, inner), left, y + rel, COLOR_MUTED, false);
            rel += 11;
        }

        if (oilEnabled) {
            int sectionRel = rel;
            String label = Component.translatable("gui.xaeroworldmapscanner.filter.oil").getString();
            graphics.drawString(font, label, left, y + sectionRel, COLOR_TEXT, false);
            int mask = OverlayState.oilTierMask();
            String status = mask == OverlayState.OIL_TIER_ALL
                    ? Component.translatable("gui.xaeroworldmapscanner.filter.selected_all").getString()
                    : Component.translatable("gui.xaeroworldmapscanner.filter.selected_count",
                            Integer.bitCount(mask)).getString();
            int statusWidth = font.width(status);
            graphics.drawString(font, status, right - statusWidth, y + sectionRel, COLOR_DIM, false);

            String[] labels = {
                    Component.translatable("gui.xaeroworldmapscanner.filter.oil.all").getString(),
                    Component.translatable("gui.xaeroworldmapscanner.filter.oil.none").getString(),
                    Component.translatable("gui.xaeroworldmapscanner.filter.oil.low").getString(),
                    Component.translatable("gui.xaeroworldmapscanner.filter.oil.high").getString(),
                    Component.translatable("gui.xaeroworldmapscanner.filter.oil.bottomless").getString()
            };
            int[] bits = {
                    0,
                    OverlayState.OIL_TIER_NONE,
                    OverlayState.OIL_TIER_LOW,
                    OverlayState.OIL_TIER_HIGH,
                    OverlayState.OIL_TIER_BOTTOMLESS
            };
            boolean all = mask == OverlayState.OIL_TIER_ALL;
            int chipX = left;
            int chipY = y + sectionRel + 9;
            for (int i = 0; i < labels.length; i++) {
                int chipWidth = font.width(labels[i]) + 12;
                boolean selected = i == 0 ? all : !all && (mask & bits[i]) != 0;
                drawChip(graphics, font, chipX, chipY, chipWidth, CHIP_HEIGHT, labels[i], selected, -1);
                this.hits.add(new Hit(chipX, chipY, chipX + chipWidth, chipY + CHIP_HEIGHT,
                        i == 0 ? Action.OIL_ALL : Action.OIL_TIER, bits[i], null));
                chipX += chipWidth + CHIP_GAP;
            }
            rel = sectionRel + 30;
        }

        if (ieEnabled) {
            int sectionRel = rel;
            int gridTop = y + sectionRel + 9;
            String label = Component.translatable("gui.xaeroworldmapscanner.filter.minerals").getString();
            boolean filterActive = OverlayState.isMineralFilterActive();
            boolean scrollable = totalRows > visibleRows;

            if (minerals.isEmpty()) {
                String empty = Component.translatable("gui.xaeroworldmapscanner.filter.mineral.empty").getString();
                graphics.drawString(font, ellipsize(font, empty, inner), left, y + sectionRel + 11, COLOR_DIM, false);
                rel = sectionRel + 21;
            } else {
                String status;
                int statusColor;
                if (filterActive) {
                    status = Component.translatable("gui.xaeroworldmapscanner.filter.mineral.clear",
                            OverlayState.mineralFilter().size()).getString();
                    statusColor = COLOR_YELLOW;
                } else {
                    status = Component.translatable("gui.xaeroworldmapscanner.filter.selected_all").getString();
                    statusColor = COLOR_DIM;
                }
                int statusWidth = font.width(status);
                int controlsRight = right;
                if (scrollable) {
                    int buttonTop = y + sectionRel - 2;
                    int prevX = right - 28;
                    int nextX = right - 13;
                    drawNavButton(graphics, font, prevX, buttonTop, "◀", this.mineralScrollRow > 0);
                    drawNavButton(graphics, font, nextX, buttonTop, "▶", this.mineralScrollRow < maxScroll);
                    this.hits.add(new Hit(prevX, buttonTop, prevX + 13, buttonTop + 12,
                            Action.MINERAL_PREV, 0, null));
                    this.hits.add(new Hit(nextX, buttonTop, nextX + 13, buttonTop + 12,
                            Action.MINERAL_NEXT, 0, null));
                    controlsRight = right - 32;
                }
                int statusX = controlsRight - statusWidth;
                String fittedLabel = ellipsize(font, label, Math.max(30, statusX - left - 8));
                graphics.drawString(font, fittedLabel, left, y + sectionRel, COLOR_TEXT, false);
                graphics.drawString(font, status, statusX, y + sectionRel, statusColor, false);
                if (filterActive) {
                    this.hits.add(new Hit(statusX - 2, y + sectionRel - 2, controlsRight + 2,
                            y + sectionRel + 10, Action.MINERAL_CLEAR, 0, null));
                }

                int gridWidth = inner - (scrollable ? 6 : 0);
                int cellWidth = (gridWidth - CHIP_GAP * (columns - 1)) / columns;
                int gridHeight = visibleRows * MINERAL_ROW_STEP - 2;
                int firstIndex = this.mineralScrollRow * columns;
                int lastIndex = Math.min(minerals.size() + 1, firstIndex + visibleRows * columns);
                Set<String> selectedMinerals = OverlayState.mineralFilter();

                for (int index = firstIndex; index < lastIndex; index++) {
                    int slot = index - firstIndex;
                    int row = slot / columns;
                    int column = slot % columns;
                    String mineralKey = index == 0 ? null : minerals.get(index - 1);
                    String chipLabel = mineralKey == null
                            ? Component.translatable("gui.xaeroworldmapscanner.filter.mineral.all").getString()
                            : Component.translatable(mineralKey).getString();
                    boolean selected = mineralKey == null ? !filterActive
                            : filterActive && selectedMinerals.contains(mineralKey);
                    int accent = mineralKey == null ? -1 : VeinInfo.colorRgb(mineralKey);
                    int chipX = left + column * (cellWidth + CHIP_GAP);
                    int chipY = gridTop + row * MINERAL_ROW_STEP;
                    drawChip(graphics, font, chipX, chipY, cellWidth, CHIP_HEIGHT, chipLabel, selected, accent);
                    this.hits.add(new Hit(chipX, chipY, chipX + cellWidth, chipY + CHIP_HEIGHT,
                            mineralKey == null ? Action.MINERAL_ALL : Action.MINERAL_TOGGLE, 0, mineralKey));
                }

                if (scrollable) {
                    int trackX = right - 3;
                    int trackTop = gridTop;
                    int trackHeight = gridHeight;
                    graphics.fill(trackX, trackTop, trackX + 3, trackTop + trackHeight, 0xFF263441);
                    int thumbHeight = Math.max(12, trackHeight * visibleRows / totalRows);
                    int thumbY = trackTop + (int) Math.round(
                            (trackHeight - thumbHeight) * (this.mineralScrollRow / (double) maxScroll));
                    graphics.fill(trackX, thumbY, trackX + 3, thumbY + thumbHeight, 0xFF92A9BD);
                }
                rel = sectionRel + 9 + gridHeight + 7;
            }
            if (minerals.isEmpty()) {
                graphics.drawString(font, label, left, y + sectionRel, COLOR_TEXT, false);
            }
        }
    }

    private void drawToggleRow(GuiGraphics graphics, Font font, int left, int top, int width,
                               String labelKey, boolean on, Action action) {
        int right = left + width;
        graphics.fill(left, top, right, top + ROW_HEIGHT, 0xFF192430);
        graphics.fill(left, top, left + 2, top + ROW_HEIGHT, on ? 0xFF55C9A5 : 0xFF465B6F);
        String pill = Component.translatable(on ? "gui.xaeroworldmapscanner.on"
                : "gui.xaeroworldmapscanner.off").getString();
        int pillWidth = font.width(pill) + 10;
        int pillX = right - pillWidth - 3;
        int pillY = top + 2;
        graphics.fill(pillX, pillY, pillX + pillWidth, pillY + 10,
                on ? 0xFF1F6557 : 0xFF2A3744);
        graphics.drawString(font, pill, pillX + 5, pillY + 1,
                on ? 0xFFE4FFF5 : 0xFFB7C5D3, false);
        int labelMax = Math.max(20, pillX - 6 - (left + 8));
        String label = ellipsize(font, Component.translatable(labelKey).getString(), labelMax);
        graphics.drawString(font, label, left + 8, top + 3, COLOR_TEXT, false);
        this.hits.add(new Hit(left, top, right, top + ROW_HEIGHT, action, 0, null));
    }

    private static void drawChip(GuiGraphics graphics, Font font, int x, int y, int width, int height,
                                 String label, boolean selected, int accentRgb) {
        int background = selected ? 0xFF294B59 : 0xFF192430;
        int border = selected ? 0xFFFFD27F : 0xFF3B4E62;
        graphics.fill(x, y, x + width, y + height, background);
        graphics.fill(x, y, x + width, y + 1, border);
        graphics.fill(x, y + height - 1, x + width, y + height, border);
        graphics.fill(x, y + 1, x + 1, y + height - 1, border);
        graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, border);
        int textX = x + 5;
        if (accentRgb >= 0) {
            graphics.fill(x + 3, y + 3, x + 5, y + height - 3, 0xFF000000 | accentRgb);
            textX = x + 8;
        }
        String text = ellipsize(font, label, x + width - textX - 3);
        graphics.drawString(font, text, textX, y + 3, selected ? 0xFFFFFFFF : 0xFFC7D3DE, false);
    }

    private static void drawNavButton(GuiGraphics graphics, Font font, int x, int y, String glyph,
                                      boolean enabled) {
        graphics.fill(x, y, x + 13, y + 12, enabled ? 0xFF253748 : 0xFF192430);
        graphics.fill(x, y, x + 13, y + 1, enabled ? 0xFF7D96AD : 0xFF35485B);
        graphics.fill(x, y + 11, x + 13, y + 12, enabled ? 0xFF7D96AD : 0xFF35485B);
        graphics.fill(x, y + 1, x + 1, y + 11, enabled ? 0xFF7D96AD : 0xFF35485B);
        graphics.fill(x + 12, y + 1, x + 13, y + 11, enabled ? 0xFF7D96AD : 0xFF35485B);
        graphics.drawString(font, glyph, x + (13 - font.width(glyph)) / 2, y + 2,
                enabled ? 0xFFFFE4A8 : 0xFF637586, false);
    }

    private static String ellipsize(Font font, String text, int maxWidth) {
        if (maxWidth <= 0) {
            return "";
        }
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "…";
        int ellipsisWidth = font.width(ellipsis);
        if (ellipsisWidth > maxWidth) {
            return "";
        }
        return font.plainSubstrByWidth(text, maxWidth - ellipsisWidth) + ellipsis;
    }

    private static ResourceKey<Level> currentDimension(Minecraft minecraft) {
        ResourceKey<Level> dimension = OverlayRegistration.currentMapDimension();
        if (dimension == null && minecraft.player != null) {
            dimension = minecraft.player.level().dimension();
        }
        return dimension;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!this.visible || !this.active || button != 0 || !this.isMouseOver(mouseX, mouseY)) {
            return false;
        }
        for (Hit hit : this.hits) {
            if (hit.contains(mouseX, mouseY)) {
                this.playDownSound(Minecraft.getInstance().getSoundManager());
                apply(hit);
                return true;
            }
        }
        // Consume clicks on the panel background so they do not pan the map.
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        // Keep the map from panning while the player drags inside the panel.
        return this.visible && this.active && this.isMouseOver(mouseX, mouseY);
    }

    private void apply(Hit hit) {
        switch (hit.action) {
            case CLOSE -> {
                OverlayState.setPopupOpen(false);
                this.visible = false;
            }
            case TOGGLE_ENABLED -> OverlayState.toggleEnabled();
            case TOGGLE_OIL -> OverlayState.toggleOil();
            case TOGGLE_IE -> OverlayState.toggleImmersiveEngineering();
            case TOGGLE_SIMULATE -> {
                OverlayState.toggleSimulatedRemote();
                // Drop any exact snapshot immediately; when simulation is
                // switched back off, the next tick requests a fresh scan.
                IntegratedScanner.reset();
                OverlayRepository.clearIntegrated();
            }
            case TOGGLE_DIM -> OverlayState.toggleDimBaseMap();
            case OIL_ALL -> OverlayState.clearOilFilter();
            case OIL_TIER -> OverlayState.toggleOilTier(hit.value);
            case MINERAL_ALL, MINERAL_CLEAR -> OverlayState.clearMineralFilter();
            case MINERAL_TOGGLE -> OverlayState.toggleMineral(hit.key);
            case MINERAL_PREV -> this.mineralScrollRow = Math.max(0, this.mineralScrollRow - 1);
            case MINERAL_NEXT -> this.mineralScrollRow = Math.min(
                    Math.max(0, this.mineralTotalRows - this.mineralVisibleRows), this.mineralScrollRow + 1);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narration) {
        this.defaultButtonNarrationText(narration);
    }

    private enum Action {
        CLOSE,
        TOGGLE_ENABLED,
        TOGGLE_OIL,
        TOGGLE_IE,
        TOGGLE_SIMULATE,
        TOGGLE_DIM,
        OIL_ALL,
        OIL_TIER,
        MINERAL_ALL,
        MINERAL_CLEAR,
        MINERAL_TOGGLE,
        MINERAL_PREV,
        MINERAL_NEXT
    }

    private record Hit(int x1, int y1, int x2, int y2, Action action, int value, String key) {
        boolean contains(double x, double y) {
            return x >= this.x1 && x <= this.x2 && y >= this.y1 && y <= this.y2;
        }
    }
}
