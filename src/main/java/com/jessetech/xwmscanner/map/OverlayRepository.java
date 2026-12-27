package com.jessetech.xwmscanner.map;

import com.jessetech.xwmscanner.data.ChunkKey;
import com.jessetech.xwmscanner.data.CoreSample;
import com.jessetech.xwmscanner.data.DimensionSurvey;
import com.jessetech.xwmscanner.data.OilInfo;
import com.jessetech.xwmscanner.data.SurveyStore;
import com.jessetech.xwmscanner.data.SurveyedVein;
import com.jessetech.xwmscanner.data.VeinInfo;
import com.jessetech.xwmscanner.scan.IntegratedDimension;
import com.jessetech.xwmscanner.scan.VeinRadiusEstimator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;

/**
 * Composes integrated-server exact snapshots with client-observed surveys.
 * All mutable state is touched on the client thread only: the server scan
 * posts an immutable snapshot through Minecraft#execute.
 */
public final class OverlayRepository {
    private static final int DEFAULT_OIL_THRESHOLD = 4_000_000;
    private static final int DEFAULT_OIL_INFINITE = 10_000_000;

    private static Map<ResourceKey<Level>, IntegratedDimension> integrated = new HashMap<>();
    private static MinecraftServer integratedServer;
    private static Map<ResourceKey<Level>, List<OverlayElement>> cache = new HashMap<>();
    private static final Map<ResourceKey<Level>, List<String>> mineralCache = new HashMap<>();
    private static long cachedSurveyRevision = -1L;

    private OverlayRepository() {
    }

    public static void acceptIntegrated(MinecraftServer server,
                                        Map<ResourceKey<Level>, IntegratedDimension> snapshot) {
        integratedServer = server;
        integrated = new HashMap<>(snapshot);
        invalidateComposition();
    }

    public static void clearIntegrated() {
        integratedServer = null;
        integrated = new HashMap<>();
        invalidateComposition();
    }

    private static void invalidateComposition() {
        cache.clear();
        mineralCache.clear();
    }

    public static boolean hasIntegrated() {
        return integratedServer != null && !integrated.isEmpty();
    }

    public static boolean hasIntegratedFor(ResourceKey<Level> dimension) {
        return integrated.containsKey(dimension);
    }

    public static List<OverlayElement> elementsFor(ResourceKey<Level> dimension) {
        if (cachedSurveyRevision != SurveyStore.revision()) {
            invalidateComposition();
            cachedSurveyRevision = SurveyStore.revision();
        }
        return cache.computeIfAbsent(dimension, OverlayRepository::compose);
    }

    /**
     * Mineral translation keys present in this dimension, sorted by the name
     * the current client language displays. Used by the panel's multi-select
     * mineral filter.
     */
    public static List<String> availableMinerals(ResourceKey<Level> dimension) {
        if (cachedSurveyRevision != SurveyStore.revision()) {
            invalidateComposition();
            cachedSurveyRevision = SurveyStore.revision();
        }
        return mineralCache.computeIfAbsent(dimension, key -> {
            Set<String> keys = new LinkedHashSet<>();
            for (OverlayElement element : elementsFor(key)) {
                if (element instanceof VeinFieldElement field) {
                    keys.add(field.mineralKey());
                } else if (element instanceof VeinCenterElement center) {
                    keys.add(center.mineralKey());
                } else if (element instanceof CoreSampleElement sample) {
                    for (CoreSample.SampleVein vein : sample.sample().veins()) {
                        keys.add(vein.mineralKey());
                    }
                }
            }
            List<String> sorted = new ArrayList<>(keys);
            sorted.sort(Comparator.comparing((String mineralKey) -> I18n.get(mineralKey),
                    String.CASE_INSENSITIVE_ORDER).thenComparing(Comparator.naturalOrder()));
            return List.copyOf(sorted);
        });
    }

    private static List<OverlayElement> compose(ResourceKey<Level> dimension) {
        String dimensionId = dimension.location().toString();
        DimensionSurvey survey = SurveyStore.current().dimensions.get(dimensionId);
        IntegratedDimension exact = integrated.get(dimension);
        boolean ieInstalled = ModList.get().isLoaded("immersiveengineering");
        boolean dieselInstalled = ModList.get().isLoaded("createdieselgenerators");
        List<OverlayElement> elements = new ArrayList<>();

        if (dieselInstalled) {
            appendOil(elements, dimension, survey, exact);
        }
        if (ieInstalled) {
            if (exact != null && exact.immersiveEngineeringLoaded()) {
                for (VeinInfo vein : exact.veins()) {
                    if (vein.radius() > 0) {
                        elements.add(new VeinFieldElement(dimension, vein));
                    }
                }
            } else if (survey != null) {
                appendSurveyedVeins(elements, dimension, dimensionId, survey);
            }
        }
        return List.copyOf(elements);
    }

    private static void appendOil(List<OverlayElement> elements, ResourceKey<Level> dimension,
                                  DimensionSurvey survey, IntegratedDimension exact) {
        int threshold = exact == null ? DEFAULT_OIL_THRESHOLD : exact.oilThreshold();
        int infinite = exact == null ? DEFAULT_OIL_INFINITE : exact.oilInfiniteThreshold();
        Map<ChunkKey, OilInfo> cells = new HashMap<>();
        if (survey != null) {
            for (Map.Entry<String, OilInfo> entry : survey.oil.entrySet()) {
                ChunkKey key = parseChunkKey(entry.getKey());
                if (key != null) {
                    cells.put(key, entry.getValue());
                }
            }
        }
        if (exact != null) {
            cells.putAll(exact.oil());
        }
        cells.keySet().stream()
                .sorted(Comparator.comparingInt(ChunkKey::x).thenComparingInt(ChunkKey::z))
                .forEach(key -> elements.add(new OilChunkElement(dimension, key.x(), key.z(),
                        cells.get(key), threshold, infinite)));
    }

    private static void appendSurveyedVeins(List<OverlayElement> elements, ResourceKey<Level> dimension,
                                            String dimensionId, DimensionSurvey survey) {
        List<SurveyedVein> centers = survey.veins.values().stream()
                .filter(vein -> vein.dimensionId().equals(dimensionId)).toList();
        List<CoreSample> samples = survey.coreSamples.values().stream()
                .filter(sample -> sample.dimensionId().equals(dimensionId)).toList();
        Map<String, Integer> estimatedRadii = VeinRadiusEstimator.estimateRadii(centers, samples);
        List<VeinInfo> estimatedFields = new ArrayList<>();
        for (SurveyedVein center : centers) {
            Integer radius = estimatedRadii.get(DimensionSurvey.key(center.x(), center.z()));
            if (radius != null) {
                VeinInfo estimated = new VeinInfo(null, center.mineralKey(), center.x(), center.z(),
                        radius, 0, VeinInfo.Source.SURVEY_ESTIMATED);
                estimatedFields.add(estimated);
                elements.add(new VeinFieldElement(dimension, estimated));
            } else {
                elements.add(new VeinCenterElement(dimension, center));
            }
        }
        for (CoreSample sample : samples) {
            boolean covered = estimatedFields.stream()
                    .anyMatch(field -> field.saturationAt(sample.x(), sample.z()) > 0.0);
            if (!covered) {
                elements.add(new CoreSampleElement(dimension, sample));
            }
        }
    }

    private static ChunkKey parseChunkKey(String key) {
        int comma = key.indexOf(',');
        if (comma <= 0) {
            return null;
        }
        try {
            return new ChunkKey(Integer.parseInt(key.substring(0, comma).trim()),
                    Integer.parseInt(key.substring(comma + 1).trim()));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public static Stats statsFor(ResourceKey<Level> dimension) {
        int oil = 0;
        int veinFields = 0;
        int veinCenters = 0;
        int coreSamples = 0;
        for (OverlayElement element : elementsFor(dimension)) {
            if (!OverlayState.isFilteredIn(element)) {
                continue;
            }
            if (element instanceof OilChunkElement) {
                oil++;
            } else if (element instanceof VeinFieldElement) {
                veinFields++;
            } else if (element instanceof VeinCenterElement) {
                veinCenters++;
            } else if (element instanceof CoreSampleElement) {
                coreSamples++;
            }
        }
        return new Stats(oil, veinFields, veinCenters, coreSamples);
    }

    public record Stats(int oilChunks, int veinFields, int veinCenters, int coreSamples) {
        public int total() {
            return this.oilChunks + this.veinFields + this.veinCenters + this.coreSamples;
        }
    }
}
