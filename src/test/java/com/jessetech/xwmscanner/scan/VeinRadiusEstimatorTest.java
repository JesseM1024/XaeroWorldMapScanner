package com.jessetech.xwmscanner.scan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jessetech.xwmscanner.data.CoreSample;
import com.jessetech.xwmscanner.data.DimensionSurvey;
import com.jessetech.xwmscanner.data.VeinInfo;
import com.jessetech.xwmscanner.data.SurveyedVein;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class VeinRadiusEstimatorTest {
    private static final String COPPER = "desc.immersiveengineering.info.mineral.copper";
    private static final String IRON = "desc.immersiveengineering.info.mineral.iron";
    private static final String DIM = "minecraft:overworld";

    @Test
    void recoversRadiusFromSurveyCenterAndCoreSample() {
        SurveyedVein copper = new SurveyedVein(DIM, 0, 0, COPPER, 1L);
        SurveyedVein iron = new SurveyedVein(DIM, 300, 0, IRON, 1L);
        List<CoreSample> samples = List.of(
                sampleAt(17, 9, COPPER),
                sampleAt(-20, 9, COPPER),
                sampleAt(311, 3, IRON)
        );

        Map<String, Integer> radii = VeinRadiusEstimator.estimateRadii(List.of(copper, iron), samples);
        assertEquals(27, radii.get(DimensionSurvey.key(0, 0)));
        assertEquals(39, radii.get(DimensionSurvey.key(300, 0)));
    }

    @Test
    void centerOnlyOrInconsistentSampleDoesNotInventRadius() {
        SurveyedVein center = new SurveyedVein(DIM, 0, 0, COPPER, 1L);
        CoreSample atCenter = new CoreSample(DIM, 0, 0, 2L,
                List.of(new CoreSample.SampleVein("immersiveengineering:mineral/copper", 1.0, 1.0, 0)));
        assertTrue(VeinRadiusEstimator.estimateRadii(List.of(center), List.of(atCenter)).isEmpty());

        CoreSample inconsistent = new CoreSample(DIM, 15, 0, 2L,
                List.of(new CoreSample.SampleVein("immersiveengineering:mineral/copper", 1.0, 0.999, 0)));
        assertTrue(VeinRadiusEstimator.estimateRadii(List.of(center), List.of(inconsistent)).isEmpty());
    }

    @Test
    void differentMineralOrDimensionIsNotMatched() {
        SurveyedVein copper = new SurveyedVein(DIM, 0, 0, COPPER, 1L);
        CoreSample different = new CoreSample(DIM, 15, 0, 2L,
                List.of(new CoreSample.SampleVein("immersiveengineering:mineral/iron", 1.0, 0.9, 0)));
        assertTrue(VeinRadiusEstimator.estimateRadii(List.of(copper), List.of(different)).isEmpty());
        assertFalse(VeinRadiusEstimator.estimateRadii(List.of(copper), List.of(sampleAt(15, 0, COPPER))).isEmpty());
    }

    private static CoreSample sampleAt(int x, int z, String mineralKey) {
        int radius = mineralKey.equals(COPPER) ? 27 : 39;
        double saturation = VeinInfo.saturationAt(0, 0, radius, x, z);
        if (!mineralKey.equals(COPPER)) {
            saturation = VeinInfo.saturationAt(300, 0, radius, x, z);
        }
        String mineralId = "immersiveengineering:mineral/" + mineralKey.substring(mineralKey.lastIndexOf('.') + 1);
        return new CoreSample(DIM, x, z, 3L,
                List.of(new CoreSample.SampleVein(mineralId, 1.0, saturation, 0)));
    }
}
