package com.xy177.delightoflightlegacy;

import java.util.function.Function;
import mcjty.theoneprobe.api.IProbeHitData;
import mcjty.theoneprobe.api.IProbeInfo;
import mcjty.theoneprobe.api.IProbeInfoProvider;
import mcjty.theoneprobe.api.ITheOneProbe;
import mcjty.theoneprobe.api.ProbeMode;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

public final class FlightTop implements Function<ITheOneProbe, Void>, IProbeInfoProvider {
    @Override
    public Void apply(ITheOneProbe probe) {
        probe.registerProvider(this);
        return null;
    }

    @Override
    public String getID() {
        return DelightoFlightLegacy.ID + ":cloud_berry_growth";
    }

    @Override
    public void addProbeInfo(ProbeMode mode, IProbeInfo info, EntityPlayer player, World world,
                             IBlockState state, IProbeHitData hit) {
        if (state.getBlock() instanceof CloudberryBush) {
            info.text(IProbeInfo.STARTLOC + FlightCompat.GROWTH + IProbeInfo.ENDLOC)
                .progress(FlightCompat.growth(state), 100, info.defaultProgressStyle().suffix("%"));
        }
    }
}
