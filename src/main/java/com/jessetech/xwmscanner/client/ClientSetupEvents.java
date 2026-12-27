package com.jessetech.xwmscanner.client;

import com.jessetech.xwmscanner.ScannerConfig;
import com.jessetech.xwmscanner.XaeroWorldMapScanner;
import com.jessetech.xwmscanner.map.OverlayState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = XaeroWorldMapScanner.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetupEvents {
    private ClientSetupEvents() {
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> OverlayState.initialize(
                ScannerConfig.ENABLED.get(),
                ScannerConfig.SHOW_OIL.get(),
                ScannerConfig.SHOW_IMMERSIVE_ENGINEERING.get(),
                ScannerConfig.SIMULATE_DEDICATED_SERVER.get(),
                ScannerConfig.DIM_BASE_MAP.get()));
    }
}
