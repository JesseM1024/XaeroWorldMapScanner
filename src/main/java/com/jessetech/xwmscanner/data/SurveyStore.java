package com.jessetech.xwmscanner.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Map;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client-side survey memory, persisted per singleplayer world or multiplayer
 * server address. This is only observations the vanilla client was already
 * sent (oil scanner item NBT, core sample NBT, survey tools item NBT).
 */
public final class SurveyStore {
    private static final Logger LOGGER = LoggerFactory.getLogger("XaeroWorldMapScanner");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static String activeSessionKey;
    private static PersistedSurvey active = new PersistedSurvey();
    private static boolean dirty;
    private static long revision;
    private static Path storageRootOverride;

    private SurveyStore() {
    }

    public static long revision() {
        return revision;
    }

    public static PersistedSurvey current() {
        return active;
    }

    public static void syncSession(String sessionKey) {
        if (equalsNullable(activeSessionKey, sessionKey)) {
            return;
        }
        flushIfDirty();
        activeSessionKey = sessionKey;
        active = sessionKey == null ? new PersistedSurvey() : load(sessionFile(sessionKey));
        dirty = false;
        revision++;
    }

    public static DimensionSurvey dimension(String dimensionId, boolean create) {
        DimensionSurvey survey = active.dimensions.get(dimensionId);
        if (survey == null && create) {
            survey = new DimensionSurvey();
            active.dimensions.put(dimensionId, survey);
        }
        return survey;
    }

    public static boolean recordOil(String dimensionId, int chunkX, int chunkZ, int sampleType, long time) {
        return recordOil(dimensionId, chunkX, chunkZ, sampleType, time, false);
    }

    /**
     * @param bottomlessConfirmed true only when Diesel Generators' action bar
     *                            reported "Bottomless Supply" for this completion
     */
    public static boolean recordOil(String dimensionId, int chunkX, int chunkZ, int sampleType,
                                    long time, boolean bottomlessConfirmed) {
        return recordOil(dimensionId, chunkX, chunkZ, sampleType, time,
                bottomlessConfirmed, false);
    }

    public static boolean recordOil(String dimensionId, int chunkX, int chunkZ, int sampleType,
                                    long time, boolean bottomlessConfirmed, boolean highConfirmed) {
        DimensionSurvey survey = dimension(dimensionId, true);
        String key = DimensionSurvey.key(chunkX, chunkZ);
        OilInfo previous = survey.oil.get(key);
        if (previous != null && previous.source() == OilInfo.Source.SCANNER_SAMPLE
                && previous.sampleType() == sampleType) {
            if (sampleType == OilInfo.HIGH_OIL_SAMPLE) {
                int previousRank = confirmationRank(previous.bottomlessConfirmed(),
                        previous.highConfirmed());
                int newRank = confirmationRank(bottomlessConfirmed, highConfirmed);
                if (newRank <= previousRank) {
                    return false;
                }
                // A stronger action-bar confirmation may upgrade the same
                // Type=3 sample (unknown -> high -> bottomless); never downgrade.
            } else {
                return false;
            }
        }
        survey.oil.put(key, OilInfo.scannerSample(sampleType, time,
                bottomlessConfirmed, highConfirmed));
        changed();
        return true;
    }

    private static int confirmationRank(boolean bottomlessConfirmed, boolean highConfirmed) {
        if (bottomlessConfirmed) {
            return 2;
        }
        return highConfirmed ? 1 : 0;
    }

    public static boolean recordCoreSample(CoreSample sample) {
        DimensionSurvey survey = dimension(sample.dimensionId(), true);
        String key = DimensionSurvey.key(sample.x(), sample.z());
        CoreSample previous = survey.coreSamples.get(key);
        if (previous != null && previous.x() == sample.x() && previous.z() == sample.z()
                && previous.dimensionId().equals(sample.dimensionId())
                && previous.veins().equals(sample.veins())) {
            return false;
        }
        survey.coreSamples.put(key, sample);
        changed();
        return true;
    }

    public static boolean recordSurveyedVein(SurveyedVein vein) {
        DimensionSurvey survey = dimension(vein.dimensionId(), true);
        String key = DimensionSurvey.key(vein.x(), vein.z());
        SurveyedVein previous = survey.veins.get(key);
        if (previous != null && previous.mineralKey().equals(vein.mineralKey())
                && previous.dimensionId().equals(vein.dimensionId())) {
            return false;
        }
        survey.veins.put(key, vein);
        changed();
        return true;
    }

    public static void flushIfDirty() {
        if (!dirty || activeSessionKey == null) {
            return;
        }
        Path file = sessionFile(activeSessionKey);
        try {
            saveToFile(file, active);
            dirty = false;
        } catch (IOException e) {
            LOGGER.error("Could not save Xaero World Map Scanner surveys to {}", file, e);
        }
    }

    private static void changed() {
        dirty = true;
        revision++;
    }

    private static boolean equalsNullable(Object first, Object second) {
        return first == null ? second == null : first.equals(second);
    }

    private static Path storageRoot() {
        if (storageRootOverride != null) {
            return storageRootOverride;
        }
        return FMLPaths.CONFIGDIR.get().resolve("xaero_world_map_scanner").resolve("surveys");
    }

    public static Path sessionFile(String sessionKey) {
        return storageRoot().resolve(hash(sessionKey) + ".json");
    }

    private static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private static PersistedSurvey load(Path file) {
        if (!Files.isRegularFile(file)) {
            return new PersistedSurvey();
        }
        try {
            String json = Files.readString(file, StandardCharsets.UTF_8);
            PersistedSurvey survey = fromJson(json);
            return survey == null ? new PersistedSurvey() : survey;
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Ignoring unreadable Xaero World Map Scanner survey file {}", file, e);
            return new PersistedSurvey();
        }
    }

    public static String toJson(PersistedSurvey survey) {
        return GSON.toJson(survey);
    }

    public static PersistedSurvey fromJson(String json) {
        PersistedSurvey survey = GSON.fromJson(json, PersistedSurvey.class);
        if (survey == null) {
            return new PersistedSurvey();
        }
        if (survey.version <= 0) {
            survey.version = 1;
        }
        if (survey.dimensions == null) {
            survey.dimensions = new java.util.LinkedHashMap<>();
        }
        for (Map.Entry<String, DimensionSurvey> dimensionEntry : survey.dimensions.entrySet()) {
            DimensionSurvey dimension = dimensionEntry.getValue();
            if (dimension == null) {
                dimension = new DimensionSurvey();
                dimensionEntry.setValue(dimension);
            }
            if (dimension.oil == null) {
                dimension.oil = new java.util.LinkedHashMap<>();
            }
            if (dimension.coreSamples == null) {
                dimension.coreSamples = new java.util.LinkedHashMap<>();
            }
            if (dimension.veins == null) {
                dimension.veins = new java.util.LinkedHashMap<>();
            }
            dimension.oil.entrySet().removeIf(entry -> entry.getValue() == null
                    || entry.getValue().source() == null);
            dimension.coreSamples.entrySet().removeIf(entry -> {
                CoreSample sample = entry.getValue();
                return sample == null || sample.veins() == null;
            });
            dimension.veins.entrySet().removeIf(entry -> entry.getValue() == null
                    || entry.getValue().mineralKey() == null);
        }
        return survey;
    }

    public static void saveToFile(Path file, PersistedSurvey survey) throws IOException {
        Files.createDirectories(file.getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, toJson(survey), StandardCharsets.UTF_8);
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicUnsupported) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Test seam: keeps production survey files untouched. */
    public static void setStorageRootOverride(Path root) {
        storageRootOverride = root;
    }

    /** Test seam; null restores the real config path. */
    public static void clearForTests() {
        activeSessionKey = null;
        active = new PersistedSurvey();
        dirty = false;
        revision++;
        storageRootOverride = null;
    }
}
