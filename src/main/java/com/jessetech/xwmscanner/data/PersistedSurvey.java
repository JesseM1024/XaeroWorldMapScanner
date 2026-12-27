package com.jessetech.xwmscanner.data;

import java.util.LinkedHashMap;
import java.util.Map;

/** On-disk representation of observations for one server/world session. */
public final class PersistedSurvey {
    public int version = 1;
    public Map<String, DimensionSurvey> dimensions = new LinkedHashMap<>();
}
