package com.jessetech.xwmscanner.scan;

import com.jessetech.xwmscanner.data.CoreSample;
import com.jessetech.xwmscanner.data.DimensionSurvey;
import com.jessetech.xwmscanner.data.SurveyedVein;
import com.jessetech.xwmscanner.data.VeinInfo;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * On a dedicated server, survey_tools NBT supplies a true vein center but not
 * its radius. A core sample at (x,z) records saturation = 1 - IE.failChance,
 * where failChance is a known function of distance / radius. With the center
 * known, trying the integer radii IE can generate (12..43) recovers it.
 *
 * <p>This is an inference from two client-synchronized observations. It is
 * deliberately conservative: without a non-center core sample, or if even the
 * best candidate does not fit the recorded saturation, no radius is returned.</p>
 */
public final class VeinRadiusEstimator {
    public static final int MIN_RADIUS = 12;
    public static final int MAX_RADIUS = 43;
    private static final double MAX_MEAN_ERROR = 0.02;
    private static final double MAX_SAMPLE_ERROR = 0.04;

    private VeinRadiusEstimator() {
    }

    public static Map<String, Integer> estimateRadii(Collection<SurveyedVein> centers,
                                                     Collection<CoreSample> samples) {
        Map<String, SurveyedVein> centerById = new LinkedHashMap<>();
        for (SurveyedVein center : centers) {
            centerById.put(DimensionSurvey.key(center.x(), center.z()), center);
        }
        Map<String, List<Observation>> observations = new LinkedHashMap<>();
        for (CoreSample sample : samples) {
            for (CoreSample.SampleVein vein : sample.veins()) {
                if (vein.saturation() <= 0.0 || vein.saturation() > 1.0) {
                    continue;
                }
                SurveyedVein nearest = nearestCenter(sample, vein.mineralKey(), centerById.values());
                if (nearest == null) {
                    continue;
                }
                long dx = (long) sample.x() - nearest.x();
                long dz = (long) sample.z() - nearest.z();
                if (dx * dx + dz * dz > (long) MAX_RADIUS * MAX_RADIUS) {
                    continue;
                }
                observations.computeIfAbsent(DimensionSurvey.key(nearest.x(), nearest.z()),
                        ignored -> new ArrayList<>()).add(new Observation(sample.x(), sample.z(), vein.saturation()));
            }
        }

        Map<String, Integer> result = new HashMap<>();
        for (Map.Entry<String, List<Observation>> entry : observations.entrySet()) {
            SurveyedVein center = centerById.get(entry.getKey());
            Integer radius = estimateForCenter(center, entry.getValue());
            if (radius != null) {
                result.put(entry.getKey(), radius);
            }
        }
        return result;
    }

    private static SurveyedVein nearestCenter(CoreSample sample, String mineralKey,
                                               Collection<SurveyedVein> centers) {
        SurveyedVein best = null;
        long bestDistance = Long.MAX_VALUE;
        for (SurveyedVein center : centers) {
            if (!center.dimensionId().equals(sample.dimensionId()) || !center.mineralKey().equals(mineralKey)) {
                continue;
            }
            long dx = (long) sample.x() - center.x();
            long dz = (long) sample.z() - center.z();
            long distance = dx * dx + dz * dz;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = center;
            }
        }
        return best;
    }

    private static Integer estimateForCenter(SurveyedVein center, List<Observation> observations) {
        boolean hasNonCenterSample = observations.stream()
                .anyMatch(observation -> observation.x() != center.x() || observation.z() != center.z());
        if (!hasNonCenterSample) {
            return null;
        }

        int bestRadius = -1;
        double bestMeanError = Double.MAX_VALUE;
        double bestMaxError = Double.MAX_VALUE;
        for (int radius = MIN_RADIUS; radius <= MAX_RADIUS; radius++) {
            double totalError = 0.0;
            double maxError = 0.0;
            for (Observation observation : observations) {
                double actual = observation.saturation();
                double predicted = VeinInfo.saturationAt(center.x(), center.z(), radius,
                        observation.x(), observation.z());
                double error = Math.abs(predicted - actual);
                totalError += error;
                maxError = Math.max(maxError, error);
            }
            double meanError = totalError / observations.size();
            if (meanError < bestMeanError) {
                bestMeanError = meanError;
                bestMaxError = maxError;
                bestRadius = radius;
            }
        }
        return bestRadius >= MIN_RADIUS && bestMeanError <= MAX_MEAN_ERROR && bestMaxError <= MAX_SAMPLE_ERROR
                ? bestRadius : null;
    }

    private record Observation(int x, int z, double saturation) {
    }
}
