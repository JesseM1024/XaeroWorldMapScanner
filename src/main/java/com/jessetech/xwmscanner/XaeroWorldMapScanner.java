package com.jessetech.xwmscanner;

import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(XaeroWorldMapScanner.MOD_ID)
public final class XaeroWorldMapScanner {
    public static final String MOD_ID = "xaeroworldmapscanner";
    public static final Logger LOGGER = LogUtils.getLogger();

    @SuppressWarnings("removal")
    public XaeroWorldMapScanner() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ScannerConfig.SPEC);
            LOGGER.info("Xaero World Map Scanner initializing (client-only; no packet channel)");
        }
    }
}
