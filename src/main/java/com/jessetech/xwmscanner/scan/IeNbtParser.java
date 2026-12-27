package com.jessetech.xwmscanner.scan;

import com.jessetech.xwmscanner.data.CoreSample;
import com.jessetech.xwmscanner.data.SurveyedVein;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** Reads the client-synchronized NBT that IE puts on its own items. */
public final class IeNbtParser {
    private static final Pattern MINERAL_KEY = Pattern.compile(
            "desc\\.immersiveengineering\\.info\\.mineral\\.[A-Za-z0-9_]+");

    private IeNbtParser() {
    }

    public static CoreSample parseCoreSample(CompoundTag tag, String fallbackDimension, long observedAt) {
        if (tag == null || !tag.contains("x", Tag.TAG_ANY_NUMERIC) || !tag.contains("z", Tag.TAG_ANY_NUMERIC)) {
            return null;
        }
        String dimension = tag.contains("dimension", Tag.TAG_STRING)
                ? tag.getString("dimension") : fallbackDimension;
        if (dimension == null || dimension.isBlank()) {
            return null;
        }

        List<CoreSample.SampleVein> veins = new ArrayList<>();
        if (tag.contains("mineralInfo", Tag.TAG_LIST)) {
            ListTag list = tag.getList("mineralInfo", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                String mineral = entry.getString("mineral");
                if (mineral.isBlank()) {
                    continue;
                }
                double percentage = entry.getDouble("percentage");
                double saturation = entry.getDouble("saturation");
                if (!Double.isFinite(percentage) || !Double.isFinite(saturation)) {
                    continue;
                }
                veins.add(new CoreSample.SampleVein(mineral, clamp(percentage, 0.0, 1.0),
                        clamp(saturation, 0.0, 1.0), Math.max(0, entry.getInt("depletion"))));
            }
        }
        return new CoreSample(dimension, tag.getInt("x"), tag.getInt("z"), observedAt,
                Collections.unmodifiableList(veins));
    }

    public static List<SurveyedVein> parseSurveyTools(CompoundTag tag, long observedAt) {
        if (tag == null || !tag.contains("veinData", Tag.TAG_LIST)) {
            return List.of();
        }
        List<SurveyedVein> result = new ArrayList<>();
        ListTag veinData = tag.getList("veinData", Tag.TAG_COMPOUND);
        for (int i = 0; i < veinData.size(); i++) {
            CompoundTag entry = veinData.getCompound(i);
            String dimension = entry.getString("dimension");
            if (dimension.isBlank() || !entry.contains("x", Tag.TAG_ANY_NUMERIC)
                    || !entry.contains("z", Tag.TAG_ANY_NUMERIC)) {
                continue;
            }
            String mineralKey = null;
            ListTag observations = entry.getList("data", Tag.TAG_COMPOUND);
            for (int j = 0; j < observations.size() && mineralKey == null; j++) {
                String hint = observations.getCompound(j).getString("hint");
                Matcher matcher = MINERAL_KEY.matcher(hint);
                if (matcher.find()) {
                    mineralKey = matcher.group();
                }
            }
            // An empty data list is the transient entry IE creates before its
            // "too close" check. It has no mineral hint yet, so skip it.
            if (mineralKey != null) {
                result.add(new SurveyedVein(dimension, entry.getInt("x"), entry.getInt("z"),
                        mineralKey, observedAt));
            }
        }
        return result;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
