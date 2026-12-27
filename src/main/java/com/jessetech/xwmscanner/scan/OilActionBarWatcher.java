package com.jessetech.xwmscanner.scan;

import com.jessetech.xwmscanner.XaeroWorldMapScanner;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * Captures the transient action-bar result Diesel Generators sends when an
 * oil scanner finishes. Its item NBT stores Type=3 for both "Loads of Oil"
 * and "Bottomless Supply"; only the action-bar component distinguishes them.
 *
 * <p>Forge 1.20.1 has no action-bar event, so we read the currently displayed
 * overlay message from {@link Gui} with cached reflection. The SRG field
 * names are stable for 1.20.1; displayed names are also tried for development
 * runs. Failure disables only this confirmation and never breaks scanning.</p>
 */
public final class OilActionBarWatcher {
    private static final String KEY_PREFIX = "createdieselgenerators.actionbar.oil_scanner.";
    private static final String BOTTOMLESS_KEY = KEY_PREFIX + "oil_bottomless";
    private static final String HIGH_KEY = KEY_PREFIX + "oil_high";
    private static final String LOW_KEY = KEY_PREFIX + "oil_low";
    private static final String NONE_KEY = KEY_PREFIX + "oil_none";
    /** Action bar arrives before, with, or at most a tick or two after inventory sync. */
    private static final int FRESH_TICKS = 6;

    private static boolean fieldsResolved;
    private static Field messageField;
    private static Field timeField;
    private static long ticks;
    private static Component lastComponent;
    private static int lastTime = -1;
    private static String currentKey;
    private static long currentKeyTick = Long.MIN_VALUE;

    private OilActionBarWatcher() {
    }

    public static void reset() {
        ticks = 0L;
        lastComponent = null;
        lastTime = -1;
        currentKey = null;
        currentKeyTick = Long.MIN_VALUE;
    }

    /**
     * Call once per client tick before observing oil scanner completions.
     * A fresh message is either a different Component instance or a timer jump
     * (setOverlayMessage resets the timer to 60 even for the same text).
     */
    public static void poll(Minecraft minecraft) {
        ticks++;
        if (minecraft == null || minecraft.gui == null || !resolveFields()) {
            return;
        }
        try {
            int time = timeField.getInt(minecraft.gui);
            Object raw = messageField.get(minecraft.gui);
            Component component = raw instanceof Component c ? c : null;
            boolean fresh = time > 0 && component != null
                    && (component != lastComponent || time > lastTime);
            lastTime = time;
            lastComponent = time > 0 ? component : null;
            if (time <= 0) {
                currentKey = null;
                return;
            }
            if (!fresh) {
                return;
            }
            String key = translationKey(component);
            if (isScannerResultKey(key)) {
                currentKey = key;
                currentKeyTick = ticks;
            } else {
                // Any other action-bar message displaced the scanner result.
                currentKey = null;
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            XaeroWorldMapScanner.LOGGER.warn(
                    "Oil scanner action-bar confirmation disabled: could not read Gui overlay message",
                    exception);
            messageField = null;
            timeField = null;
            fieldsResolved = true;
            currentKey = null;
        }
    }

    /**
     * True only while the freshly updated action bar is Diesel Generators'
     * "Bottomless Supply" result (not merely a stale Type=3 item tag).
     */
    public static boolean freshBottomlessConfirmed() {
        return BOTTOMLESS_KEY.equals(currentKey) && ticks - currentKeyTick <= FRESH_TICKS;
    }

    /**
     * True only while the freshly updated action bar explicitly reported a
     * non-bottomless high reserve (Diesel Generators' high-result key).
     */
    public static boolean freshHighConfirmed() {
        return HIGH_KEY.equals(currentKey) && ticks - currentKeyTick <= FRESH_TICKS;
    }

    private static boolean isScannerResultKey(String key) {
        return BOTTOMLESS_KEY.equals(key) || HIGH_KEY.equals(key)
                || LOW_KEY.equals(key) || NONE_KEY.equals(key);
    }

    private static String translationKey(Component component) {
        if (component == null) {
            return null;
        }
        try {
            if (component.getContents() instanceof TranslatableContents translatable) {
                return translatable.getKey();
            }
        } catch (RuntimeException ignored) {
            // Custom/unusual component implementation: treat as no message.
        }
        return null;
    }

    private static boolean resolveFields() {
        if (fieldsResolved) {
            return messageField != null && timeField != null;
        }
        fieldsResolved = true;
        messageField = findGuiField("f_92990_", "overlayMessageString");
        timeField = findGuiField("f_92991_", "overlayMessageTime");
        boolean available = messageField != null && timeField != null;
        if (!available) {
            XaeroWorldMapScanner.LOGGER.warn(
                    "Oil scanner action-bar confirmation unavailable: Gui overlay fields were not found");
        }
        return available;
    }

    private static Field findGuiField(String srgName, String displayName) {
        for (String name : new String[]{srgName, displayName}) {
            try {
                Field field = Gui.class.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException | RuntimeException ignored) {
                // Try the other mapped name (production SRG versus dev display).
            }
        }
        return null;
    }
}
