package com.xy177.delightoflightlegacy;

import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

final class FlightProgress {
    static void trigger(EntityPlayer player, String trigger) {
        if (!(player instanceof EntityPlayerMP) || player.getServer() == null) {
            return;
        }
        String path = trigger.endsWith("_horn") ? "use_weather_horn" : "get_lotus_flower_night";
        Advancement advancement = player.getServer().getAdvancementManager().getAdvancement(DelightoFlightLegacy.id("main/" + path));
        if (advancement != null) {
            ((EntityPlayerMP) player).getAdvancements().grantCriterion(advancement, trigger);
        }
    }

    private FlightProgress() {
    }
}
