package com.jessetech.xwmscanner.data;

import java.util.List;

/** The mineral part of a core sample item's synchronized NBT. */
public record CoreSample(String dimensionId, int x, int z, long observedAt, List<SampleVein> veins) {
    public CoreSample {
        veins = List.copyOf(veins);
    }

    public record SampleVein(String mineralId, double percentage, double saturation, int depletion) {
        public String mineralKey() {
            return MineralKeys.translationKeyFromId(this.mineralId);
        }
    }
}
