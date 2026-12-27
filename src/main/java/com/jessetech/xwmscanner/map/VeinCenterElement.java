package com.jessetech.xwmscanner.map;

import com.jessetech.xwmscanner.data.SurveyedVein;
import com.jessetech.xwmscanner.data.VeinInfo;
import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import xaero.map.element.render.ElementRenderInfo;

/** Exact vein center from survey_tools, shown without inventing a radius. */
final class VeinCenterElement implements OverlayElement {
    private final ResourceKey<Level> dimension;
    private final SurveyedVein vein;
    private final int rgb;

    VeinCenterElement(ResourceKey<Level> dimension, SurveyedVein vein) {
        this.dimension = dimension;
        this.vein = vein;
        this.rgb = new VeinInfo(null, vein.mineralKey(), vein.x(), vein.z(), 0, 0,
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
        return this.vein.x();
    }

    @Override
    public double centerZ() {
        return this.vein.z();
    }

    String mineralKey() {
        return this.vein.mineralKey();
    }

    @Override
    public double hitHalfPixels(OverlayContext context) {
        return ShapeRenderer.centerHitHalfPixels(context.scale());
    }

    @Override
    public void appendGeometry(BufferBuilder buffer, Matrix4f matrix, ElementRenderInfo info,
                               OverlayContext context, boolean hovered) {
        ShapeRenderer.appendCenterMarker(buffer, matrix,
                ShapeRenderer.centerHalfPixels(info.scale), this.rgb, hovered);
    }

    @Override
    public List<Component> tooltipLines(OverlayContext context) {
        return List.of(
                Component.translatable("tooltip.xaeroworldmapscanner.vein_center.title",
                        Component.translatable(this.vein.mineralKey())).withStyle(ChatFormatting.GOLD),
                Component.translatable("tooltip.xaeroworldmapscanner.vein_center.position",
                        this.vein.x(), this.vein.z()),
                Component.translatable("tooltip.xaeroworldmapscanner.vein_center.radius_unknown")
                        .withStyle(ChatFormatting.GRAY),
                Component.translatable("tooltip.xaeroworldmapscanner.source.survey_tools")
                        .withStyle(ChatFormatting.DARK_GRAY));
    }
}
