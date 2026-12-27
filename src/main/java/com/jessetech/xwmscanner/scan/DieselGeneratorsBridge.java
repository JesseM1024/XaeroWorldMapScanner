package com.jessetech.xwmscanner.scan;

import com.jesz.createdieselgenerators.CDGConfig;
import com.jesz.createdieselgenerators.world.OilChunksSavedData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** Only loaded when Create: Diesel Generators is present. Runs on the server thread. */
final class DieselGeneratorsBridge {
    private DieselGeneratorsBridge() {
    }

    static int queryOil(ServerLevel level, int chunkX, int chunkZ) {
        return OilChunksSavedData.getChunkOilAmount(level, new ChunkPos(chunkX, chunkZ));
    }

    static int threshold() {
        return CDGConfig.OIL_CHUNK_THRESHOLD.get();
    }

    static int infiniteThreshold() {
        return CDGConfig.OIL_CHUNK_INFINITE_THRESHOLD.get();
    }
}
