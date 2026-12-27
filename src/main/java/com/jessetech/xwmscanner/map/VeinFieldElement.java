package com.jessetech.xwmscanner.map;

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

/** A continuous circular Immersive Engineering vein field. */
final class VeinFieldElement implements OverlayElement {
    private final ResourceKey<Level> dimension;
    private final VeinInfo vein;
    private final int rgb;

    VeinFieldElement(ResourceKey<Level> dimension, VeinInfo vein) {
        this.dimension = dimension;
        this.vein = vein;
        this.rgb = vein.colorRgb();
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
        return this.vein.centerX();
    }

    @Override
    public double centerZ() {
        return this.vein.centerZ();
    }

    String mineralKey() {
        return this.vein.translationKey();
    }

    @Override
    public double hitHalfPixels(OverlayContext context) {
        return Math.max(this.vein.radius() * context.scale(),
                ShapeRenderer.centerHitHalfPixels(context.scale()));
    }

    @Override
    public void appendGeometry(BufferBuilder buffer, Matrix4f matrix, ElementRenderInfo info,
                               OverlayContext context, boolean hovered) {
        float radiusPixels = (float) (this.vein.radius() * info.scale);
        ShapeRenderer.appendVeinField(buffer, matrix, radiusPixels, this.rgb,
                hovered ? 104 : 76, hovered, ShapeRenderer.centerHalfPixels(info.scale));
    }

    @Override
    public List<Component> tooltipLines(OverlayContext context) {
        List<Component> lines = new ArrayList<>(6);
        lines.add(Component.translatable("tooltip.xaeroworldmapscanner.vein.title",
                Component.translatable(this.vein.translationKey())).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("tooltip.xaeroworldmapscanner.vein.center_block",
                this.vein.centerX(), this.vein.centerZ()));
        lines.add(Component.translatable("tooltip.xaeroworldmapscanner.vein.radius",
                this.vein.radius()));
        if (this.vein.source() == VeinInfo.Source.SERVER_EXACT) {
            lines.add(Component.translatable("tooltip.xaeroworldmapscanner.vein.depletion",
                    this.vein.depletion()).withStyle(ChatFormatting.GRAY));
        }

        double saturation = this.vein.saturationAt(context.hoverWorldX(), context.hoverWorldZ());
        if (saturation > 0.0) {
            lines.add(Component.translatable("tooltip.xaeroworldmapscanner.vein.saturation",
                    String.format(Locale.ROOT, "%.1f%%", saturation * 100.0)));
        }

        if (this.vein.source() == VeinInfo.Source.SERVER_EXACT) {
            lines.add(Component.translatable("tooltip.xaeroworldmapscanner.source.integrated")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("tooltip.xaeroworldmapscanner.vein.estimated")
                    .withStyle(ChatFormatting.YELLOW));
        }
        return lines;
    }
}
