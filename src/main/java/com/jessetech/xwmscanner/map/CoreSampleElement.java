package com.jessetech.xwmscanner.map;

import com.jessetech.xwmscanner.data.CoreSample;
import com.jessetech.xwmscanner.data.MineralKeys;
import com.jessetech.xwmscanner.data.VeinInfo;
import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import xaero.map.element.render.ElementRenderInfo;

/** A mineral observation point from a core sample item. */
final class CoreSampleElement implements OverlayElement {
    private final ResourceKey<Level> dimension;
    private final CoreSample sample;
    private final int rgb;

    CoreSampleElement(ResourceKey<Level> dimension, CoreSample sample) {
        this.dimension = dimension;
        this.sample = sample;
        String key = sample.veins().isEmpty() ? MineralKeys.MINERAL_TRANSLATION_PREFIX + "unknown"
                : sample.veins().get(0).mineralKey();
        this.rgb = new VeinInfo(null, key, sample.x(), sample.z(), 0, 0,
                VeinInfo.Source.SURVEY_ESTIMATED).colorRgb();
    }

    @Override
    public ResourceKey<Level> dimension() {
        return this.dimension;
    }

    @Override
    public Layer layer() {
        return Layer.IMMERSIVE_ENGINEERING;
    }

    @Override
    public double centerX() {
        return this.sample.x();
    }

    @Override
    public double centerZ() {
        return this.sample.z();
    }

    CoreSample sample() {
        return this.sample;
    }

    @Override
    public double hitHalfPixels(OverlayContext context) {
        return ShapeRenderer.sampleHalfPixels(context.scale()) + 1.5D;
    }

    @Override
    public void appendGeometry(BufferBuilder buffer, Matrix4f matrix, ElementRenderInfo info,
                               OverlayContext context, boolean hovered) {
        float radius = (float) ShapeRenderer.sampleHalfPixels(info.scale);
        ShapeRenderer.appendSampleDot(buffer, matrix, radius, this.rgb, hovered);
    }

    @Override
    public List<Component> tooltipLines(OverlayContext context) {
        List<Component> lines = new ArrayList<>(this.sample.veins().size() + 2);
        lines.add(Component.translatable("tooltip.xaeroworldmapscanner.sample.title",
                this.sample.x(), this.sample.z()).withStyle(ChatFormatting.GOLD));
        if (this.sample.veins().isEmpty()) {
            lines.add(Component.translatable("tooltip.xaeroworldmapscanner.sample.no_veins")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            for (CoreSample.SampleVein vein : this.sample.veins()) {
                lines.add(Component.translatable("tooltip.xaeroworldmapscanner.sample.vein",
                        Component.translatable(vein.mineralKey()),
                        String.format(Locale.ROOT, "%.1f", vein.percentage() * 100.0),
                        String.format(Locale.ROOT, "%.1f", vein.saturation() * 100.0),
                        vein.depletion()));
            }
        }
        lines.add(Component.translatable("tooltip.xaeroworldmapscanner.source.core_sample")
                .withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }
}
