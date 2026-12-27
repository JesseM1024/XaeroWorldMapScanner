package com.jessetech.xwmscanner.data;

import java.util.Locale;

/**
 * Oil information for one chunk.
 *
 * <p>EXACT comes from the integrated server and carries the real amount in mB.
 * SCANNER_SAMPLE is the coarse category that Create: Diesel Generators itself
 * synchronizes back in the oil scanner's item NBT. The mod never fabricates an
 * mB amount for a scanner sample. The scanner's transient action-bar message
 * additionally separates a high-reserve result from Bottomless Supply; that
 * confirmation is stored separately from the NBT's coarser Type=3.</p>
 */
public record OilInfo(Source source, int value, int sampleType, long observedAt,
                      boolean bottomlessConfirmed, boolean highConfirmed) {
    public enum Source {
        EXACT,
        SCANNER_SAMPLE
    }

    /**
     * Reserve band used by the map's oil filter and colours. A confirmed
     * Bottomless Supply sample and exact MAX_VALUE yield BOTTOMLESS. An
     * unconfirmed legacy Type=3 sample stays in HIGH for filtering, but is
     * kept distinct by {@link #isHighConfirmed()} for its tooltip.
     */
    public enum ReserveTier {
        NONE,
        LOW,
        HIGH,
        BOTTOMLESS
    }

    public static final int NO_OIL_SAMPLE = 1;
    public static final int LOW_OIL_SAMPLE = 2;
    public static final int HIGH_OIL_SAMPLE = 3;

    public static final int COLOR_NONE = 0x8B95A5;
    public static final int COLOR_LOW = 0x45D86B;
    public static final int COLOR_HIGH = 0xF6D34A;
    public static final int COLOR_BOTTOMLESS = 0xFF8A2B;

    public OilInfo {
        if (source == Source.EXACT) {
            value = Math.max(0, value);
            sampleType = 0;
            bottomlessConfirmed = false;
            highConfirmed = false;
        } else {
            if (sampleType < NO_OIL_SAMPLE || sampleType > HIGH_OIL_SAMPLE) {
                throw new IllegalArgumentException("Unknown oil scanner sample type: " + sampleType);
            }
            value = 0;
            if (sampleType != HIGH_OIL_SAMPLE) {
                bottomlessConfirmed = false;
                highConfirmed = false;
            }
            if (bottomlessConfirmed) {
                highConfirmed = false;
            }
        }
    }

    public static OilInfo exact(int amountMb, long time) {
        return new OilInfo(Source.EXACT, amountMb, 0, time, false, false);
    }

    public static OilInfo scannerSample(int sampleType, long time) {
        return scannerSample(sampleType, time, false);
    }

    public static OilInfo scannerSample(int sampleType, long time, boolean bottomlessConfirmed) {
        return scannerSample(sampleType, time, bottomlessConfirmed, false);
    }

    public static OilInfo scannerSample(int sampleType, long time, boolean bottomlessConfirmed,
                                        boolean highConfirmed) {
        return new OilInfo(Source.SCANNER_SAMPLE, 0, sampleType, time,
                bottomlessConfirmed, highConfirmed);
    }

    public boolean isExact() {
        return this.source == Source.EXACT;
    }

    public boolean isBottomless() {
        return this.source == Source.EXACT && this.value == Integer.MAX_VALUE;
    }

    /**
     * True for authoritative exact MAX_VALUE or for a scanner sample whose
     * completion was accompanied by Diesel Generators' "Bottomless Supply"
     * action-bar message. Type=3 alone is not enough.
     */
    public boolean isBottomlessConfirmed() {
        return this.isBottomless() || (this.source == Source.SCANNER_SAMPLE && this.bottomlessConfirmed);
    }

    /**
     * True when the scanner's action bar explicitly reported a non-bottomless
     * high reserve for this Type=3 sample. An unconfirmed legacy/missed sample
     * is neither bottomless-confirmed nor high-confirmed.
     */
    public boolean isHighConfirmed() {
        return this.source == Source.SCANNER_SAMPLE && this.highConfirmed;
    }

    public boolean isNoOil() {
        return this.source == Source.EXACT ? this.value <= 0 : this.sampleType == NO_OIL_SAMPLE;
    }

    /**
     * Reserve band aligned with {@link #primaryColor(int, int)}: exact values
     * below the midpoint of the high and infinite thresholds are LOW, values
     * at or above it are HIGH, and only exact MAX_VALUE is BOTTOMLESS.
     */
    public ReserveTier reserveTier(int threshold, int infiniteThreshold) {
        if (this.isNoOil()) {
            return ReserveTier.NONE;
        }
        if (this.source == Source.EXACT) {
            if (this.isBottomless()) {
                return ReserveTier.BOTTOMLESS;
            }
            long highCutoff = ((long) threshold + (long) infiniteThreshold) / 2L;
            return this.value >= highCutoff ? ReserveTier.HIGH : ReserveTier.LOW;
        }
        if (this.bottomlessConfirmed) {
            return ReserveTier.BOTTOMLESS;
        }
        return this.sampleType == HIGH_OIL_SAMPLE ? ReserveTier.HIGH : ReserveTier.LOW;
    }

    public int primaryColor(int threshold, int infiniteThreshold) {
        return switch (this.reserveTier(threshold, infiniteThreshold)) {
            case NONE -> COLOR_NONE;
            case LOW -> COLOR_LOW;
            case HIGH -> COLOR_HIGH;
            case BOTTOMLESS -> COLOR_BOTTOMLESS;
        };
    }

    public int fillAlpha(int infiniteThreshold) {
        if (this.isNoOil()) {
            return 0;
        }
        if (this.source == Source.SCANNER_SAMPLE) {
            if (this.bottomlessConfirmed) {
                return 108;
            }
            return this.sampleType == HIGH_OIL_SAMPLE ? 90 : 56;
        }
        if (this.isBottomless()) {
            return 116;
        }
        double ratio = Math.min(1.0, this.value / (double) Math.max(1, infiniteThreshold));
        return 34 + (int) Math.round(Math.sqrt(ratio) * 80.0);
    }

    public String formattedAmount() {
        if (this.isBottomless()) {
            return "Integer.MAX_VALUE";
        }
        return String.format(Locale.ROOT, "%,d", this.value);
    }
}
