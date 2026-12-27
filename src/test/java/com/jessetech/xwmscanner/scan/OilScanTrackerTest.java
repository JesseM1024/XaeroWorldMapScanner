package com.jessetech.xwmscanner.scan;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OilScanTrackerTest {
    @Test
    void multipleScannersCanCompleteInTheSameTick() {
        OilScanTracker tracker = new OilScanTracker(37);
        tracker.observe(2, -1);
        tracker.observe(3, -1);

        // Two stacks were right-clicked: each independently enters Type 0.
        assertFalse(tracker.observe(2, 0));
        assertFalse(tracker.observe(3, 0));
        // The server finishes both in the same tick with different categories.
        assertTrue(tracker.observe(2, 1));
        assertTrue(tracker.observe(3, 3));

        // Their stored results are not fresh observations on later ticks.
        assertFalse(tracker.observe(2, 1));
        assertFalse(tracker.observe(3, 3));
    }

    @Test
    void unfinishedAndOldResultsDoNotCountAsCompletions() {
        OilScanTracker tracker = new OilScanTracker(37);
        // A completed scanner picked up for the first time is already Type 2.
        assertFalse(tracker.observe(5, 2));
        // Starting to search and still searching are not results.
        assertFalse(tracker.observe(6, 0));
        assertFalse(tracker.observe(6, 0));
        // A stack disappearing resets only its own slot.
        tracker.observe(6, -1);
        assertFalse(tracker.observe(6, 2));
        // Out-of-range slots and non-transition jumps are ignored.
        assertFalse(tracker.observe(100, 2));
        assertFalse(tracker.observe(-1, 2));
        assertFalse(tracker.observe(7, 3));
    }

    @Test
    void resetForgetsInFlightScansAcrossWorlds() {
        OilScanTracker tracker = new OilScanTracker(37);
        tracker.observe(0, 0);
        tracker.clear();
        assertFalse(tracker.observe(0, 2));
        tracker.observe(0, 0);
        assertTrue(tracker.observe(0, 2));
    }
}
