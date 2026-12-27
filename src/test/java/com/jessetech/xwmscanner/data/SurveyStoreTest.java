package com.jessetech.xwmscanner.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SurveyStoreTest {
    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        SurveyStore.clearForTests();
        SurveyStore.setStorageRootOverride(this.tempDir);
    }

    @AfterEach
    void tearDown() {
        SurveyStore.flushIfDirty();
        SurveyStore.clearForTests();
    }

    @Test
    void recordsAreDeduplicatedAndPersistedAcrossSessions() throws Exception {
        SurveyStore.syncSession("server:a");
        long revision = SurveyStore.revision();

        assertTrue(SurveyStore.recordOil("minecraft:overworld", 2, -3, 3, 100L));
        assertFalse(SurveyStore.recordOil("minecraft:overworld", 2, -3, 3, 200L));
        assertEquals(revision + 1, SurveyStore.revision());

        CoreSample sample = new CoreSample("minecraft:overworld", 10, 20, 100L, List.of(
                new CoreSample.SampleVein("immersiveengineering:mineral/copper", 0.5, 0.875, 2)));
        assertTrue(SurveyStore.recordCoreSample(sample));
        assertFalse(SurveyStore.recordCoreSample(sample));
        assertTrue(SurveyStore.recordSurveyedVein(
                new SurveyedVein("minecraft:overworld", 32, -64, "desc.immersiveengineering.info.mineral.copper", 100L)));

        SurveyStore.flushIfDirty();
        Path file = SurveyStore.sessionFile("server:a");
        assertTrue(Files.isRegularFile(file));
        String json = Files.readString(file);
        assertTrue(json.contains("SCANNER_SAMPLE"));
        assertTrue(json.contains("minecraft:overworld"));

        SurveyStore.syncSession(null);
        assertEquals(0, SurveyStore.current().dimensions.size());
        SurveyStore.syncSession("server:a");

        DimensionSurvey loaded = SurveyStore.current().dimensions.get("minecraft:overworld");
        assertEquals(3, loaded.oil.get("2,-3").sampleType());
        assertEquals(1, loaded.coreSamples.size());
        assertEquals(0.875, loaded.coreSamples.get("10,20").veins().get(0).saturation());
        assertEquals(1, loaded.veins.size());
    }

    @Test
    void differentSessionsDoNotShareObservations() {
        SurveyStore.syncSession("server:a");
        SurveyStore.recordOil("minecraft:overworld", 0, 0, 2, 1L);
        SurveyStore.flushIfDirty();
        SurveyStore.syncSession("server:b");
        assertTrue(SurveyStore.current().dimensions.isEmpty());

        SurveyStore.syncSession("server:a");
        assertTrue(SurveyStore.current().dimensions.containsKey("minecraft:overworld"));
    }

    @Test
    void actionBarBottomlessConfirmationUpgradesAndPersists() {
        SurveyStore.syncSession("server:a");
        String overworld = "minecraft:overworld";
        assertTrue(SurveyStore.recordOil(overworld, 4, 5, OilInfo.HIGH_OIL_SAMPLE, 1L, false));
        assertFalse(SurveyStore.recordOil(overworld, 4, 5, OilInfo.HIGH_OIL_SAMPLE, 2L, false));
        // A later bottomless confirmation upgrades the same Type=3 sample.
        assertTrue(SurveyStore.recordOil(overworld, 4, 5, OilInfo.HIGH_OIL_SAMPLE, 3L, true));
        assertFalse(SurveyStore.recordOil(overworld, 4, 5, OilInfo.HIGH_OIL_SAMPLE, 4L, true));
        // A later unconfirmed Type=3 observation never downgrades it.
        assertFalse(SurveyStore.recordOil(overworld, 4, 5, OilInfo.HIGH_OIL_SAMPLE, 5L, false));

        DimensionSurvey survey = SurveyStore.current().dimensions.get(overworld);
        OilInfo sample = survey.oil.get("4,5");
        assertTrue(sample.bottomlessConfirmed());
        assertTrue(sample.isBottomlessConfirmed());
        assertEquals(OilInfo.ReserveTier.BOTTOMLESS, sample.reserveTier(4_000_000, 10_000_000));

        SurveyStore.flushIfDirty();
        SurveyStore.syncSession(null);
        SurveyStore.syncSession("server:a");
        OilInfo loaded = SurveyStore.current().dimensions.get(overworld).oil.get("4,5");
        assertTrue(loaded.bottomlessConfirmed());
        assertEquals(OilInfo.HIGH_OIL_SAMPLE, loaded.sampleType());
    }

    @Test
    void actionBarHighConfirmationUpgradesWithoutDowngradingBottomless() {
        SurveyStore.syncSession("server:b");
        String overworld = "minecraft:overworld";
        assertTrue(SurveyStore.recordOil(overworld, 6, 7, OilInfo.HIGH_OIL_SAMPLE, 1L, false, false));
        assertTrue(SurveyStore.recordOil(overworld, 6, 7, OilInfo.HIGH_OIL_SAMPLE, 2L, false, true));
        assertFalse(SurveyStore.recordOil(overworld, 6, 7, OilInfo.HIGH_OIL_SAMPLE, 3L, false, true));
        assertFalse(SurveyStore.recordOil(overworld, 6, 7, OilInfo.HIGH_OIL_SAMPLE, 4L, false, false));

        OilInfo high = SurveyStore.current().dimensions.get(overworld).oil.get("6,7");
        assertTrue(high.isHighConfirmed());
        assertFalse(high.isBottomlessConfirmed());
        assertEquals(OilInfo.ReserveTier.HIGH, high.reserveTier(4_000_000, 10_000_000));

        // A true bottomless confirmation outranks high and is persisted.
        assertTrue(SurveyStore.recordOil(overworld, 6, 7, OilInfo.HIGH_OIL_SAMPLE, 5L, true, false));
        assertFalse(SurveyStore.recordOil(overworld, 6, 7, OilInfo.HIGH_OIL_SAMPLE, 6L, false, true));
        SurveyStore.flushIfDirty();
        SurveyStore.syncSession(null);
        SurveyStore.syncSession("server:b");
        OilInfo loaded = SurveyStore.current().dimensions.get(overworld).oil.get("6,7");
        assertTrue(loaded.isBottomlessConfirmed());
        assertFalse(loaded.isHighConfirmed());
        assertEquals(OilInfo.COLOR_BOTTOMLESS, loaded.primaryColor(4_000_000, 10_000_000));
    }
}
