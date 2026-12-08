package com.xy177.delightoflightlegacy;

import java.util.List;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaPlugin;
import mcp.mobius.waila.api.IWailaRegistrar;
import mcp.mobius.waila.api.WailaPlugin;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;

@WailaPlugin
public final class FlightHwyla implements IWailaPlugin, IWailaDataProvider {
    @Override
    public void register(IWailaRegistrar registry) {
        registry.registerBodyProvider(this, CloudberryBush.class);
    }

    @Override
    public List<String> getWailaBody(ItemStack stack, List<String> text, IWailaDataAccessor accessor, IWailaConfigHandler config) {
        if (accessor.getBlockState().getBlock() instanceof CloudberryBush) {
            int progress = FlightCompat.growth(accessor.getBlockState());
            text.add(I18n.format(FlightCompat.GROWTH) + " " + (progress == 100
                ? net.minecraft.util.text.TextFormatting.GREEN + I18n.format("delighto_flight.tooltip.crop_mature")
                : progress + "%"));
        }
        return text;
    }
}
