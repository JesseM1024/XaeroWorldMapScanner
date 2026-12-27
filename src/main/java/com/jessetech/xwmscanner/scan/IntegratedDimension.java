package com.jessetech.xwmscanner.scan;

import com.jessetech.xwmscanner.data.ChunkKey;
import com.jessetech.xwmscanner.data.OilInfo;
import com.jessetech.xwmscanner.data.VeinInfo;
import java.util.List;
import java.util.Map;

/** Immutable exact data read on the integrated server thread. */
public record IntegratedDimension(boolean dieselGeneratorsLoaded,
                                  Map<ChunkKey, OilInfo> oil,
                                  int oilThreshold,
                                  int oilInfiniteThreshold,
                                  boolean immersiveEngineeringLoaded,
                                  List<VeinInfo> veins,
                                  long scannedAt,
                                  int scannedChunkCount) {
    public IntegratedDimension {
        oil = Map.copyOf(oil);
        veins = List.copyOf(veins);
    }
}
