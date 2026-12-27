package com.jessetech.xwmscanner.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

class OilInfoTest {
    @Test
    void exactAmountsKeepUnitsAndDistinguishBottomless() {
        OilInfo zero = OilInfo.exact(0, 1L);
        OilInfo normal = OilInfo.exact(5_600_000, 1L);
        OilInfo bottomless = OilInfo.exact(Integer.MAX_VALUE, 1L);

        assertTrue(zero.isNoOil());
        assertEquals(0, zero.fillAlpha(10_000_000));
        assertFalse(normal.isNoOil());
        assertEquals(OilInfo.COLOR_LOW, normal.primaryColor(4_000_000, 10_000_000));
        assertEquals("5,600,000", normal.formattedAmount());
        assertTrue(bottomless.isBottomless());
        assertEquals(OilInfo.COLOR_BOTTOMLESS, bottomless.primaryColor(4_000_000, 10_000_000));
    }

    @Test
    void scannerSamplesNeverInventMillibuckets() {
        OilInfo none = OilInfo.scannerSample(OilInfo.NO_OIL_SAMPLE, 1L);
        OilInfo low = OilInfo.scannerSample(OilInfo.LOW_OIL_SAMPLE, 1L);
        OilInfo high = OilInfo.scannerSample(OilInfo.HIGH_OIL_SAMPLE, 1L);

        assertTrue(none.isNoOil());
        assertFalse(low.isExact());
        assertEquals(0, low.value());
        assertEquals(OilInfo.COLOR_LOW, low.primaryColor(4_000_000, 10_000_000));
        assertEquals(OilInfo.COLOR_HIGH, high.primaryColor(4_000_000, 10_000_000));
        assertThrows(IllegalArgumentException.class, () -> OilInfo.scannerSample(4, 1L));
    }

    @Test
    void reserveTiersFollowExactAmountsAndRemainHonestForSamples() {
        int threshold = 4_000_000;
        int infinite = 10_000_000;
        assertEquals(OilInfo.ReserveTier.NONE,
                OilInfo.exact(0, 1L).reserveTier(threshold, infinite));
        assertEquals(OilInfo.ReserveTier.LOW,
                OilInfo.exact(6_999_999, 1L).reserveTier(threshold, infinite));
        assertEquals(OilInfo.ReserveTier.HIGH,
                OilInfo.exact(7_000_000, 1L).reserveTier(threshold, infinite));
        assertEquals(OilInfo.ReserveTier.BOTTOMLESS,
                OilInfo.exact(Integer.MAX_VALUE, 1L).reserveTier(threshold, infinite));

        assertEquals(OilInfo.ReserveTier.NONE,
                OilInfo.scannerSample(OilInfo.NO_OIL_SAMPLE, 1L).reserveTier(threshold, infinite));
        assertEquals(OilInfo.ReserveTier.LOW,
                OilInfo.scannerSample(OilInfo.LOW_OIL_SAMPLE, 1L).reserveTier(threshold, infinite));
        // Type 3 says "high or bottomless", so it must never be shown as a
        // confirmed bottomless filter hit without action-bar confirmation.
        assertEquals(OilInfo.ReserveTier.HIGH,
                OilInfo.scannerSample(OilInfo.HIGH_OIL_SAMPLE, 1L).reserveTier(threshold, infinite));
    }

    @Test
    void actionBarConfirmedSampleIsBottomlessButStillHasNoMillibuckets() {
        int threshold = 4_000_000;
        int infinite = 10_000_000;
        OilInfo confirmed = OilInfo.scannerSample(OilInfo.HIGH_OIL_SAMPLE, 1L, true);
        OilInfo unconfirmed = OilInfo.scannerSample(OilInfo.HIGH_OIL_SAMPLE, 1L, false);

        assertTrue(confirmed.isBottomlessConfirmed());
        assertFalse(confirmed.isBottomless(), "only exact MAX_VALUE is authoritative Integer.MAX_VALUE");
        assertEquals(0, confirmed.value());
        assertEquals(OilInfo.ReserveTier.BOTTOMLESS, confirmed.reserveTier(threshold, infinite));
        assertEquals(108, confirmed.fillAlpha(infinite));
        assertEquals(OilInfo.COLOR_BOTTOMLESS, confirmed.primaryColor(threshold, infinite));
        assertFalse(unconfirmed.isBottomlessConfirmed());
        assertFalse(unconfirmed.isHighConfirmed());
        assertEquals(OilInfo.ReserveTier.HIGH, unconfirmed.reserveTier(threshold, infinite));
        assertEquals(OilInfo.ReserveTier.BOTTOMLESS,
                OilInfo.exact(Integer.MAX_VALUE, 1L).reserveTier(threshold, infinite));
        assertTrue(OilInfo.exact(Integer.MAX_VALUE, 1L).isBottomlessConfirmed());

        // The confirmation flag only makes sense with NBT Type 3.
        OilInfo nonsensical = OilInfo.scannerSample(OilInfo.LOW_OIL_SAMPLE, 1L, true);
        assertFalse(nonsensical.bottomlessConfirmed());
        assertFalse(nonsensical.isBottomlessConfirmed());
        assertEquals(OilInfo.ReserveTier.LOW, nonsensical.reserveTier(threshold, infinite));
    }

    @Test
    void actionBarHighConfirmationIsExplicitAndCannotOverrideBottomless() {
        int threshold = 4_000_000;
        int infinite = 10_000_000;
        OilInfo high = OilInfo.scannerSample(OilInfo.HIGH_OIL_SAMPLE, 1L, false, true);
        OilInfo bothFlags = OilInfo.scannerSample(OilInfo.HIGH_OIL_SAMPLE, 1L, true, true);
        OilInfo lowWithFlag = OilInfo.scannerSample(OilInfo.LOW_OIL_SAMPLE, 1L, false, true);

        assertTrue(high.isHighConfirmed());
        assertFalse(high.isBottomlessConfirmed());
        assertEquals(0, high.value());
        assertEquals(OilInfo.ReserveTier.HIGH, high.reserveTier(threshold, infinite));
        assertEquals(OilInfo.COLOR_HIGH, high.primaryColor(threshold, infinite));

        assertTrue(bothFlags.isBottomlessConfirmed());
        assertFalse(bothFlags.isHighConfirmed(), "bottomless confirmation takes precedence");
        assertEquals(OilInfo.COLOR_BOTTOMLESS, bothFlags.primaryColor(threshold, infinite));

        assertFalse(lowWithFlag.highConfirmed());
        assertFalse(lowWithFlag.isHighConfirmed());
        assertEquals(OilInfo.COLOR_LOW, lowWithFlag.primaryColor(threshold, infinite));
    }

    @Test
    void oilTierColoursAreGreenYellowAndOrange() {
        assertEquals(0x45D86B, OilInfo.COLOR_LOW);
        assertEquals(0xF6D34A, OilInfo.COLOR_HIGH);
        assertEquals(0xFF8A2B, OilInfo.COLOR_BOTTOMLESS);
        assertEquals(OilInfo.COLOR_LOW,
                OilInfo.exact(5_600_000, 1L).primaryColor(4_000_000, 10_000_000));
        assertEquals(OilInfo.COLOR_HIGH,
                OilInfo.exact(8_000_000, 1L).primaryColor(4_000_000, 10_000_000));
        assertEquals(OilInfo.COLOR_BOTTOMLESS,
                OilInfo.exact(Integer.MAX_VALUE, 1L).primaryColor(4_000_000, 10_000_000));
    }

    @Test
    void oldPersistedSampleWithoutConfirmationFieldLoadsAsUnconfirmed() {
        Gson gson = new Gson();
        OilInfo old = gson.fromJson(
                "{\"source\":\"SCANNER_SAMPLE\",\"value\":0,\"sampleType\":3,\"observedAt\":7}",
                OilInfo.class);
        assertFalse(old.bottomlessConfirmed());
        assertFalse(old.highConfirmed());
        assertFalse(old.isBottomlessConfirmed());
        assertFalse(old.isHighConfirmed());
        assertEquals(OilInfo.ReserveTier.HIGH, old.reserveTier(4_000_000, 10_000_000));

        OilInfo roundTripped = gson.fromJson(
                gson.toJson(OilInfo.scannerSample(OilInfo.HIGH_OIL_SAMPLE, 1L, true)), OilInfo.class);
        assertTrue(roundTripped.bottomlessConfirmed());
        assertEquals(OilInfo.ReserveTier.BOTTOMLESS, roundTripped.reserveTier(4_000_000, 10_000_000));

        OilInfo roundTrippedHigh = gson.fromJson(
                gson.toJson(OilInfo.scannerSample(OilInfo.HIGH_OIL_SAMPLE, 1L, false, true)),
                OilInfo.class);
        assertTrue(roundTrippedHigh.isHighConfirmed());
        assertFalse(roundTrippedHigh.isBottomlessConfirmed());
        assertEquals(OilInfo.COLOR_HIGH, roundTrippedHigh.primaryColor(4_000_000, 10_000_000));
    }
}
