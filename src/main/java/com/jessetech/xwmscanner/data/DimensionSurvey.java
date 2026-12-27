package com.jessetech.xwmscanner.data;

import java.util.LinkedHashMap;
import java.util.Map;

/** Survey observations for one dimension. Keys are "x,z" for readable JSON. */
public final class DimensionSurvey {
    public Map<String, OilInfo> oil = new LinkedHashMap<>();
    public Map<String, CoreSample> coreSamples = new LinkedHashMap<>();
    public Map<String, SurveyedVein> veins = new LinkedHashMap<>();

    public static String key(int x, int z) {
        return x + "," + z;
    }
}
