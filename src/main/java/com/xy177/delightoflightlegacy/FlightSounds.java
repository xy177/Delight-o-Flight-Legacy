package com.xy177.delightoflightlegacy;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = DelightoFlightLegacy.ID)
public final class FlightSounds {
    private static final Map<String, SoundEvent> SOUNDS = new LinkedHashMap<>();

    static {
        for (String name : new String[] {
            "entity.electric_current.discharge", "entity.moon_slash.slash", "entity.aerolope.ambient",
            "entity.aerolope.hurt", "entity.aerolope.death", "item.clear_horn", "item.rainy_horn", "item.thunder_horn",
            "block.cotton_candy_machine.work", "block.cotton_candy_machine.place", "block.cotton_candy_machine.remove",
            "misc.moonlight_transformation.craft"
        }) {
            ResourceLocation id = DelightoFlightLegacy.id(name);
            SOUNDS.put(name, new SoundEvent(id).setRegistryName(id));
        }
    }

    static SoundEvent get(String name) {
        return SOUNDS.get(name);
    }

    @SubscribeEvent
    public static void register(RegistryEvent.Register<SoundEvent> event) {
        SOUNDS.values().forEach(event.getRegistry()::register);
    }

    private FlightSounds() {
    }
}
