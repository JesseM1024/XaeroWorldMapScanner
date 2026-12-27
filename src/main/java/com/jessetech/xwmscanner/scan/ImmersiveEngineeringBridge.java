package com.jessetech.xwmscanner.scan;

import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import blusunrize.immersiveengineering.api.excavator.MineralVein;
import com.google.common.collect.Multimap;
import com.jessetech.xwmscanner.data.VeinInfo;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Only loaded when Immersive Engineering is present. Runs on the server thread. */
final class ImmersiveEngineeringBridge {
    private ImmersiveEngineeringBridge() {
    }

    @SuppressWarnings("unchecked")
    static List<VeinInfo> readVeins(ServerLevel level) {
        Multimap<ResourceKey<Level>, MineralVein> allVeins = ExcavatorHandler.getMineralVeinList();
        List<MineralVein> dimensionVeins;
        synchronized (allVeins) {
            // ExcavatorHandler's public signature is raw, but the values are
            // always MineralVein instances in IE 10.2.0.
            Collection<MineralVein> values = allVeins.get(level.dimension());
            dimensionVeins = new ArrayList<>(values);
        }

        List<VeinInfo> result = new ArrayList<>(dimensionVeins.size());
        for (MineralVein vein : dimensionVeins) {
            MineralMix mineral = vein.getMineral(level);
            if (mineral == null) {
                continue;
            }
            ColumnPos center = vein.getPos();
            result.add(new VeinInfo(mineral.getId().toString(), mineral.getTranslationKey(),
                    center.x(), center.z(), vein.getRadius(), vein.getDepletion(), VeinInfo.Source.SERVER_EXACT));
        }
        return result;
    }
}
