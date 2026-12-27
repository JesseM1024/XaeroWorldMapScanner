package com.jessetech.xwmscanner.map;

import com.jessetech.xwmscanner.data.OilInfo;
import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import xaero.map.element.render.ElementRenderInfo;

/** A 16x16-block oil cell. Oil reserves are chunk-based in Diesel Generators. */
final class OilChunkElement implements OverlayElement {
    private final ResourceKey<Level> dimension;
    private final int chunkX;
    private final int chunkZ;
    private final OilInfo oil;
    private final int threshold;
    private final int infiniteThreshold;

    OilChunkElement(ResourceKey<Level> dimension, int chunkX, int chunkZ, OilInfo oil,
                    int threshold, int infiniteThreshold) {
        this.dimension = dimension;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.oil = oil;
        this.threshold = threshold;
        this.infiniteThreshold = infiniteThreshold;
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
        return this.chunkX * 16.0 + 8.0;
    }

    @Override
    public double centerZ() {
        return this.chunkZ * 16.0 + 8.0;
    }

    @Override
    public double hitHalfPixels(OverlayContext context) {
        return 8.0 * context.scale();
    }

    /** One of {@link OverlayState}'s OIL_TIER_* bits, using the same colour cutoff as the map. */
    int oilTier() {
        return switch (this.oil.reserveTier(this.threshold, this.infiniteThreshold)) {
            case NONE -> OverlayState.OIL_TIER_NONE;
            case LOW -> OverlayState.OIL_TIER_LOW;
            case HIGH -> OverlayState.OIL_TIER_HIGH;
            case BOTTOMLESS -> OverlayState.OIL_TIER_BOTTOMLESS;
        };
    }

    @Override
    public void appendGeometry(BufferBuilder buffer, Matrix4f matrix, ElementRenderInfo info,
                               OverlayContext context, boolean hovered) {
        int halfPixels = Math.max(1, (int) Math.round(8.0 * info.scale));
        ShapeRenderer.appendOilCell(buffer, matrix, halfPixels, this.oil, this.threshold,
                this.infiniteThreshold, hovered);
    }

    @Override
    public List<Component> tooltipLines(OverlayContext context) {
        List<Component> lines = new ArrayList<>(4);
        lines.add(Component.translatable("tooltip.xaeroworldmapscanner.chunk",
                this.chunkX, this.chunkZ).withStyle(ChatFormatting.GOLD));
        if (this.oil.isExact()) {
            if (this.oil.isNoOil()) {
                lines.add(Component.translatable("tooltip.xaeroworldmapscanner.oil.none"));
            } else if (this.oil.isBottomless()) {
                lines.add(Component.translatable("tooltip.xaeroworldmapscanner.oil.bottomless",
                        this.oil.formattedAmount()));
            } else {
                lines.add(Component.translatable("tooltip.xaeroworldmapscanner.oil.exact",
                        this.oil.formattedAmount()));
            }
            lines.add(Component.translatable("tooltip.xaeroworldmapscanner.source.integrated")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            String key = switch (this.oil.sampleType()) {
                case OilInfo.NO_OIL_SAMPLE -> "tooltip.xaeroworldmapscanner.oil.sample.none";
                case OilInfo.LOW_OIL_SAMPLE -> "tooltip.xaeroworldmapscanner.oil.sample.low";
                default -> {
                    if (this.oil.isBottomlessConfirmed()) {
                        yield "tooltip.xaeroworldmapscanner.oil.sample.bottomless";
                    }
                    yield this.oil.isHighConfirmed()
                            ? "tooltip.xaeroworldmapscanner.oil.sample.high"
                            : "tooltip.xaeroworldmapscanner.oil.sample.high_unconfirmed";
                }
            };
            lines.add(Component.translatable(key));
            lines.add(Component.translatable("tooltip.xaeroworldmapscanner.oil.scanner_detail")
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("tooltip.xaeroworldmapscanner.source.scanner")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }
}
