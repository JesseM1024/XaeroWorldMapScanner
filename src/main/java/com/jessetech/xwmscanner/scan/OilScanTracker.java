package com.jessetech.xwmscanner.scan;

import java.util.Arrays;

/**
 * Pure per-slot state for Create: Diesel Generators oil scanners.
 *
 * <p>Diesel Generators ticks every scanner item in the player's inventory.
 * Several scanner stacks can therefore count down at the same time; each
 * stack has its own {@code Type}/{@code Time} NBT. Only the transition from
 * Type 0 (searching) to Type 1/2/3 (finished) is a new observation. The
 * authoritative chunk is the one the player occupies when that transition is
 * observed, because the mod does not store a trigger position in the NBT.</p>
 */
public final class OilScanTracker {
    private final int[] lastType;

    public OilScanTracker(int slotCount) {
        if (slotCount < 0) {
            throw new IllegalArgumentException("slotCount must be non-negative");
        }
        this.lastType = new int[slotCount];
        Arrays.fill(this.lastType, -1);
    }

    public void clear() {
        Arrays.fill(this.lastType, -1);
    }

    /**
     * Records the current item type for one inventory slot.
     *
     * @param slot inventory slot index; out-of-range indices are ignored
     * @param type scanner {@code Type}, or -1 when the slot is empty/not a scanner
     * @return true only when this call observes a 0 -> 1/2/3 completion
     */
    public boolean observe(int slot, int type) {
        if (slot < 0 || slot >= this.lastType.length) {
            return false;
        }
        int previous = this.lastType[slot];
        this.lastType[slot] = type;
        return previous == 0 && type >= 1 && type <= 3;
    }

    public int lastType(int slot) {
        return slot >= 0 && slot < this.lastType.length ? this.lastType[slot] : -1;
    }
}
