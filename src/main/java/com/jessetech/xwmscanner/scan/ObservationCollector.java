package com.jessetech.xwmscanner.scan;

import com.jessetech.xwmscanner.XaeroWorldMapScanner;
import com.jessetech.xwmscanner.data.CoreSample;
import com.jessetech.xwmscanner.data.OilInfo;
import com.jessetech.xwmscanner.data.SurveyStore;
import com.jessetech.xwmscanner.data.SurveyedVein;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Harvests information the vanilla client already received as item NBT:
 *  - oil scanner: coarse category after a scan completes;
 *  - core sample: point mineral percentages/saturation/depletion;
 *  - mineral survey tools: exact vein center, dimension and mineral.
 */
public final class ObservationCollector {
    private static final ResourceLocation OIL_SCANNER = new ResourceLocation("createdieselgenerators", "oil_scanner");
    private static final ResourceLocation CORE_SAMPLE = new ResourceLocation("immersiveengineering", "coresample");
    private static final ResourceLocation SURVEY_TOOLS = new ResourceLocation("immersiveengineering", "survey_tools");
    private static final int MAIN_SLOTS = 36;
    private static final int OFFHAND_SLOT = MAIN_SLOTS;
    private static final OilScanTracker OIL_SCANNERS = new OilScanTracker(MAIN_SLOTS + 1);

    private static int ticks;
    private static boolean previousMapOpen;

    private ObservationCollector() {
    }

    public static void reset() {
        ticks = 0;
        OIL_SCANNERS.clear();
        OilActionBarWatcher.reset();
        previousMapOpen = false;
    }

    public static void tick(Minecraft minecraft, boolean mapOpen) {
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null) {
            reset();
            return;
        }
        ticks++;
        OilActionBarWatcher.poll(minecraft);
        boolean oilRecorded = false;
        long time = System.currentTimeMillis();
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < Math.min(MAIN_SLOTS, inventory.items.size()); slot++) {
            oilRecorded |= inspectOilScanner(player, inventory.items.get(slot), slot, time);
        }
        for (int slot = 0; slot < inventory.offhand.size() && OFFHAND_SLOT + slot < MAIN_SLOTS + 1; slot++) {
            oilRecorded |= inspectOilScanner(player, inventory.offhand.get(slot), OFFHAND_SLOT + slot, time);
        }
        if (oilRecorded) {
            SurveyStore.flushIfDirty();
        }

        // Inventory contents are checked twice a second. Opening the map
        // triggers an immediate pass so a freshly obtained item is visible.
        boolean justOpened = mapOpen && !previousMapOpen;
        if (ticks % 20 == 0 || justOpened || (mapOpen && ticks % 100 == 0)) {
            inspectItems(minecraft, player, level);
        }
        previousMapOpen = mapOpen;
    }

    /**
     * Watches one inventory slot. Diesel Generators runs the countdown for
     * every scanner stack in the inventory, so watching all slots captures
     * multiple scanners finishing in parallel (including several in one tick).
     */
    private static boolean inspectOilScanner(LocalPlayer player, ItemStack stack, int slot, long time) {
        int type = -1;
        if (isItem(stack, OIL_SCANNER)) {
            CompoundTag tag = stack.getTag();
            if (tag != null && tag.contains("Type")) {
                type = tag.getInt("Type");
            }
        }

        // OilScannerItem sets Type=0 on right click, then the server changes
        // it to 1/2/3 when its inventory tick finishes. Only that transition
        // is a fresh result; old Type values must not be attributed to a new
        // chunk when the player simply walks around holding the scanner.
        if (!OIL_SCANNERS.observe(slot, type)) {
            return false;
        }
        String dimension = player.level().dimension().location().toString();
        int chunkX = player.chunkPosition().x;
        int chunkZ = player.chunkPosition().z;
        // Type 3 means high-or-bottomless in the item NBT. Diesel Generators'
        // action bar distinguishes them, so capture that transient signal as
        // an extra confirmation instead of guessing from Type alone.
        boolean confirmedBottomless = type == OilInfo.HIGH_OIL_SAMPLE
                && OilActionBarWatcher.freshBottomlessConfirmed();
        boolean confirmedHigh = type == OilInfo.HIGH_OIL_SAMPLE
                && !confirmedBottomless && OilActionBarWatcher.freshHighConfirmed();
        boolean recorded = SurveyStore.recordOil(dimension, chunkX, chunkZ, type, time,
                confirmedBottomless, confirmedHigh);
        if (recorded) {
            XaeroWorldMapScanner.LOGGER.info(
                    "Recorded oil scanner sample: slot={} dim={} completionChunk={},{} type={} bottomlessConfirmed={} highConfirmed={}",
                    slot, dimension, chunkX, chunkZ, type, confirmedBottomless, confirmedHigh);
        }
        return recorded;
    }

    private static void inspectItems(Minecraft minecraft, LocalPlayer player, ClientLevel level) {
        long time = System.currentTimeMillis();
        Inventory inventory = player.getInventory();
        for (ItemStack stack : inventory.items) {
            inspectSampleStack(stack, level, time);
        }
        for (ItemStack stack : inventory.offhand) {
            inspectSampleStack(stack, level, time);
        }
        for (ItemStack stack : inventory.armor) {
            inspectSampleStack(stack, level, time);
        }

        // Sample drills eject core samples as item entities. Their item NBT
        // reaches the client even before the player picks them up. Iterating
        // client-visible entities uses no server requests and no chunk loads.
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof ItemEntity itemEntity) {
                inspectSampleStack(itemEntity.getItem(), level, time);
            }
        }
    }

    private static void inspectSampleStack(ItemStack stack, ClientLevel level, long time) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return;
        }
        if (isItem(stack, CORE_SAMPLE)) {
            CoreSample sample = IeNbtParser.parseCoreSample(tag, level.dimension().location().toString(), time);
            if (sample != null) {
                boolean recorded = SurveyStore.recordCoreSample(sample);
                if (recorded) {
                    XaeroWorldMapScanner.LOGGER.info("Recorded core sample: dim={} pos={},{} veins={}",
                            sample.dimensionId(), sample.x(), sample.z(), sample.veins().size());
                    SurveyStore.flushIfDirty();
                }
            }
        } else if (isItem(stack, SURVEY_TOOLS)) {
            List<SurveyedVein> veins = IeNbtParser.parseSurveyTools(tag, time);
            for (SurveyedVein vein : veins) {
                boolean recorded = SurveyStore.recordSurveyedVein(vein);
                if (recorded) {
                    XaeroWorldMapScanner.LOGGER.info("Recorded survey_tools vein center: dim={} pos={},{} mineral={}",
                            vein.dimensionId(), vein.x(), vein.z(), vein.mineralKey());
                    SurveyStore.flushIfDirty();
                }
            }
        }
    }

    private static boolean isItem(ItemStack stack, ResourceLocation id) {
        return !stack.isEmpty() && id.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }
}
