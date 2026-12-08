package com.xy177.delightoflightlegacy;

import java.nio.file.Path;
import net.minecraft.block.Block;
import net.minecraft.util.ResourceLocation;
import net.minecraft.init.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLInterModComms;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(
    modid = DelightoFlightLegacy.ID,
    acceptedMinecraftVersions = "[1.12.2]",
    dependencies = "required-after:farmersdelight;required-after:farmers_future_delight;after:sereneseasons;after:toughasnails",
    useMetadata = true
)
public final class DelightoFlightLegacy {
    public static final String ID = "delighto_flight";
    @Mod.Instance(ID)
    public static DelightoFlightLegacy INSTANCE;
    static final Logger LOGGER = LogManager.getLogger(ID);
    private Path configDirectory;

    public static ResourceLocation id(String name) {
        return new ResourceLocation(ID, name);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        configDirectory = event.getModConfigurationDirectory().toPath().resolve(ID);
        FlightConfig.load(event.getSuggestedConfigurationFile());
        if (event.getSide().isClient()) {
            FlightClient.registerRenderers();
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        FlightWorldgen.register();
        MinecraftForge.TERRAIN_GEN_BUS.register(FlightMansion.class);
        Blocks.CAULDRON.setTickRandomly(true);
        Block snowCauldron = FlightClimate.dependencyBlock("farmers_future_delight", "powder_snow_cauldron");
        if (snowCauldron != Blocks.AIR) {
            snowCauldron.setTickRandomly(true);
        }
        FlightNetwork.init();
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new CookBook.GuiHandler());
        FMLInterModComms.sendFunctionMessage("theoneprobe", "getTheOneProbe",
            "com.xy177.delightoflightlegacy.FlightTop");
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        FlightRecipeHooks.register();
        FlightRecipes.load(configDirectory);
        FlightWorldgen.registerSpawns();
        FlightVillagers.registerClassicTrade();
        FlightCompat.register();
    }
}
