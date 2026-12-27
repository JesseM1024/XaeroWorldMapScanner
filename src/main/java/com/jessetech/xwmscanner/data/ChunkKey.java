package com.jessetech.xwmscanner.data;

/** Chunk coordinates (not block coordinates). */
public record ChunkKey(int x, int z) {
    public static ChunkKey fromBlock(double blockX, double blockZ) {
        return new ChunkKey((int) Math.floor(blockX / 16.0), (int) Math.floor(blockZ / 16.0));
    }
}
