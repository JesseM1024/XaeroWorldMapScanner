package com.jessetech.xwmscanner.scan;

import com.jessetech.xwmscanner.XaeroWorldMapScanner;
import com.jessetech.xwmscanner.data.ChunkKey;
import com.jessetech.xwmscanner.data.OilInfo;
import com.jessetech.xwmscanner.data.VeinInfo;
import com.jessetech.xwmscanner.map.OverlayRepository;
import com.jessetech.xwmscanner.map.OverlayState;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;

/**
 * Reads exact values from the integrated server when the player hosts the
 * world (singleplayer or LAN host). The task runs on the server thread and
 * only returns immutable copies to the client thread. It never starts a
 * server chunk load: every queried chunk must already be loaded around an
 * actual server player.
 */
public final class IntegratedScanner {
    private static final AtomicBoolean SCHEDULED = new AtomicBoolean(false);
    private static final AtomicLong LAST_REQUEST_NANOS = new AtomicLong(0L);
    private static volatile MinecraftServer lastServer;

    private IntegratedScanner() {
    }

    public static void reset() {
        lastServer = null;
        LAST_REQUEST_NANOS.set(0L);
    }

    public static void request(Minecraft minecraft, int marginChunks, int intervalTicks) {
        if (OverlayState.isSimulatedRemote()) {
            return;
        }
        MinecraftServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            return;
        }
        if (server != lastServer) {
            lastServer = server;
            OverlayRepository.clearIntegrated();
            LAST_REQUEST_NANOS.set(0L);
        }

        long now = System.nanoTime();
        long intervalNanos = Math.max(1, intervalTicks) * 50_000_000L;
        long previous = LAST_REQUEST_NANOS.get();
        if (previous != 0L && now - previous < intervalNanos) {
            return;
        }
        if (!SCHEDULED.compareAndSet(false, true)) {
            return;
        }
        LAST_REQUEST_NANOS.set(now);

        try {
            server.execute(() -> {
                try {
                    Map<ResourceKey<Level>, IntegratedDimension> snapshot = scan(server, marginChunks);
                    minecraft.execute(() -> {
                        if (minecraft.getSingleplayerServer() == server && !OverlayState.isSimulatedRemote()) {
                            OverlayRepository.acceptIntegrated(server, snapshot);
                        }
                    });
                } catch (Throwable throwable) {
                    XaeroWorldMapScanner.LOGGER.error("Integrated-server resource scan failed", throwable);
                } finally {
                    SCHEDULED.set(false);
                }
            });
        } catch (RuntimeException exception) {
            SCHEDULED.set(false);
            XaeroWorldMapScanner.LOGGER.warn("Could not schedule integrated-server resource scan", exception);
        }
    }

    private static Map<ResourceKey<Level>, IntegratedDimension> scan(MinecraftServer server, int marginChunks) {
        boolean dieselLoaded = ModList.get().isLoaded("createdieselgenerators");
        boolean immersivelyLoaded = ModList.get().isLoaded("immersiveengineering");
        int threshold = 4_000_000;
        int infiniteThreshold = 10_000_000;
        if (dieselLoaded) {
            threshold = DieselGeneratorsBridge.threshold();
            infiniteThreshold = DieselGeneratorsBridge.infiniteThreshold();
        }

        long time = System.currentTimeMillis();
        int margin = Math.max(0, Math.min(8, marginChunks));
        int radius = Math.min(32, Math.max(4, server.getPlayerList().getViewDistance() + margin));
        Map<ResourceKey<Level>, IntegratedDimension> result = new LinkedHashMap<>();

        for (ServerLevel level : server.getAllLevels()) {
            Set<ChunkKey> loaded = loadedChunksAroundPlayers(server, level, radius);
            if (loaded.isEmpty()) {
                continue;
            }

            Map<ChunkKey, OilInfo> oil = new LinkedHashMap<>();
            if (dieselLoaded) {
                for (ChunkKey key : loaded) {
                    int amount = DieselGeneratorsBridge.queryOil(level, key.x(), key.z());
                    oil.put(key, OilInfo.exact(amount, time));
                }
            }
            List<VeinInfo> veins = immersivelyLoaded ? ImmersiveEngineeringBridge.readVeins(level) : List.of();
            result.put(level.dimension(), new IntegratedDimension(dieselLoaded, oil, threshold,
                    infiniteThreshold, immersivelyLoaded, veins, time, loaded.size()));
        }
        return result;
    }

    private static Set<ChunkKey> loadedChunksAroundPlayers(MinecraftServer server, ServerLevel level, int radius) {
        Set<ChunkKey> result = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.level() != level) {
                continue;
            }
            ChunkPos center = player.chunkPosition();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int chunkX = center.x + dx;
                    int chunkZ = center.z + dz;
                    // Never load, generate or ticket a chunk for the overlay.
                    if (level.getChunkSource().getChunkNow(chunkX, chunkZ) != null) {
                        result.add(new ChunkKey(chunkX, chunkZ));
                    }
                }
            }
        }
        return result;
    }
}
