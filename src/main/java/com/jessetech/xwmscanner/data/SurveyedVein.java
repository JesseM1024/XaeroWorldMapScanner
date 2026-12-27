package com.jessetech.xwmscanner.data;

/**
 * One vein center recorded by Immersive Engineering's Survey Tools item.
 * Its NBT contains the true center (x, z) and dimension, but no radius.
 */
public record SurveyedVein(String dimensionId, int x, int z, String mineralKey, long observedAt) {
}
