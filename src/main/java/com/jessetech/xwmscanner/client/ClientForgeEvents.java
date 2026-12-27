package com.jessetech.xwmscanner.client;

import com.jessetech.xwmscanner.ScannerConfig;
import com.jessetech.xwmscanner.XaeroWorldMapScanner;
import com.jessetech.xwmscanner.data.SurveyStore;
import com.jessetech.xwmscanner.map.OverlayRegistration;
import com.jessetech.xwmscanner.map.OverlayRepository;
import com.jessetech.xwmscanner.map.OverlayState;
import com.jessetech.xwmscanner.scan.IntegratedScanner;
import com.jessetech.xwmscanner.scan.ObservationCollector;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import xaero.map.gui.GuiMap;

@Mod.EventBusSubscriber(modid = XaeroWorldMapScanner.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientForgeEvents {
    private static boolean mapWasOpen;

    private ClientForgeEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }

        SurveyStore.syncSession(ClientSession.key(minecraft));
        OverlayRegistration.ensureRegistered();

        boolean mapOpen = minecraft.screen instanceof GuiMap;
        boolean justOpened = mapOpen && !mapWasOpen;
        if (mapWasOpen && !mapOpen) {
            // The panel is a popup, not a permanently open overlay: reopening
            // the map starts with only the small scanner button visible.
            OverlayState.setPopupOpen(false);
        }
        mapWasOpen = mapOpen;
        ObservationCollector.tick(minecraft, mapOpen);

        if (mapOpen && minecraft.getSingleplayerServer() != null && !OverlayState.isSimulatedRemote()) {
            IntegratedScanner.request(minecraft, ScannerConfig.SCAN_MARGIN_CHUNKS.get(),
                    justOpened ? 0 : ScannerConfig.SCAN_INTERVAL_TICKS.get());
        }
        if (minecraft.player.tickCount % 100 == 0) {
            SurveyStore.flushIfDirty();
        }
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof GuiMap)) {
            return;
        }
        // Xaero calls Screen#init again on resize; these fresh widgets pick up
        // the runtime overlay state and popup visibility without recreating it.
        ScannerControlPanel panel = new ScannerControlPanel(34, 24);
        ScannerMapButton button = new ScannerMapButton(34, 2, 104, 20, panel);
        event.addListener(panel);
        event.addListener(button);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        SurveyStore.flushIfDirty();
        SurveyStore.syncSession(null);
        OverlayRepository.clearIntegrated();
        IntegratedScanner.reset();
        ObservationCollector.reset();
        OverlayState.setPopupOpen(false);
        mapWasOpen = false;
    }
}
