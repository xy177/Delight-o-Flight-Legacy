package com.xy177.delightoflightlegacy;

import java.util.Random;
import net.minecraft.block.BlockLiquid;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandLocate;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.template.PlacementSettings;
import net.minecraft.world.gen.structure.template.Template;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.GameRegistry;
import xy177.farmersfuturedelight.common.world.FFDWorldgenTerrain;
import xy177.farmersfuturedelight.core.FFDHeightHooks;

@Mod.EventBusSubscriber(modid = DelightoFlightLegacy.ID)
public final class FlightWorldgen implements IWorldGenerator {
    private static final int SPACING = 50;
    private static final int SEPARATION = 45;
    private static final int SALT = 125927615;
    private static final ResourceLocation ISLAND = DelightoFlightLegacy.id("cloud_island");

    static void register() {
        GameRegistry.registerWorldGenerator(new FlightWorldgen(), 0);
        MapGenStructureIO.registerStructureComponent(FlightMansion.Kitchen.class, "DelightoFlightKitchen");
    }

    static void registerSpawns() {
        for (Biome biome : ForgeRegistries.BIOMES) {
            if (modernAerolopeBiome(biome) || BiomeDictionary.hasType(biome, BiomeDictionary.Type.MOUNTAIN)) {
                EntityRegistry.addSpawn(Aerolope.class, 15, 1, 1, EnumCreatureType.CREATURE, biome);
            }
        }
    }

    static boolean modernAerolopeBiome(Biome biome) {
        ResourceLocation id = biome.getRegistryName();
        if (id == null || !"farmers_future_delight".equals(id.getResourceDomain())) {
            return false;
        }
        String name = id.getResourcePath();
        return "snowy_slopes".equals(name) || "jagged_peaks".equals(name) || "frozen_peaks".equals(name);
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        if (world.provider.getDimension() != 0) {
            return;
        }
        int x = chunkX * 16 + 8;
        int z = chunkZ * 16 + 8;
        if (world.getWorldInfo().isMapFeaturesEnabled()) {
            ChunkPos start = islandChunk(world, Math.floorDiv(chunkX, SPACING), Math.floorDiv(chunkZ, SPACING));
            if (chunkX >= start.x && chunkX <= start.x + 2 && chunkZ >= start.z && chunkZ <= start.z + 2
                && isCold(world, start)) {
                placeIsland(world, generator, start, x, z);
            }
        }
        if (FlightLotus.enabled() && random.nextInt(20) == 0) {
            BlockPos center = new BlockPos(x + random.nextInt(16), 0, z + random.nextInt(16));
            Biome biome = world.getBiome(center);
            if (biome == Biomes.SWAMPLAND || biome == Biomes.MUTATED_SWAMPLAND
                || new ResourceLocation("farmers_future_delight", "mangrove_swamp").equals(biome.getRegistryName())) {
                lotusPatch(world, random, center);
            }
        }
    }

    private static ChunkPos islandChunk(World world, int regionX, int regionZ) {
        Random random = new Random(world.getSeed() + regionX * 341873128712L + regionZ * 132897987541L + SALT);
        return new ChunkPos(regionX * SPACING + random.nextInt(SPACING - SEPARATION),
            regionZ * SPACING + random.nextInt(SPACING - SEPARATION));
    }

    private static boolean isCold(World world, ChunkPos start) {
        Biome biome = world.getBiomeProvider().getBiome(new BlockPos(start.getXStart() + 8, 64, start.getZStart() + 8));
        return BiomeDictionary.hasType(biome, BiomeDictionary.Type.COLD);
    }

    private static void placeIsland(World world, IChunkGenerator generator, ChunkPos start, int x, int z) {
        Template template = world.getSaveHandler().getStructureTemplateManager().getTemplate(null, ISLAND);
        BlockPos size = template.getSize();
        IslandHeights heights = IslandHeights.get(world);
        String key = start.x + "," + start.z;
        int anchorX = start.getXStart() + 8;
        int anchorZ = start.getZStart() + 8;
        if (!heights.data.hasKey(key)) {
            int surface = generator instanceof FFDWorldgenTerrain
                ? ((FFDWorldgenTerrain) generator).structureSurfaceHeight(anchorX, anchorZ)
                : world.getHeight(new BlockPos(anchorX, 0, anchorZ)).getY();
            heights.data.setInteger(key, Math.min(surface + 100, FFDHeightHooks.maxYExclusive(world) - size.getY()));
            heights.markDirty();
        }
        int y = heights.data.getInteger(key);
        Rotation rotation = islandRotation(world, start);
        BlockPos origin = template.getZeroPositionWithTransform(new BlockPos(anchorX, y, anchorZ),
            net.minecraft.util.Mirror.NONE, rotation);
        StructureBoundingBox clip = new StructureBoundingBox(x, y, z, x + 15, y + size.getY() - 1, z + 15);
        PlacementSettings settings = new PlacementSettings().setRotation(rotation).setBoundingBox(clip);
        template.addBlocksToWorld(world, origin, settings, 2);
    }

    private static boolean inIsland(World world, BlockPos pos) {
        int regionX = Math.floorDiv(Math.floorDiv(pos.getX() - 8, 16), SPACING);
        int regionZ = Math.floorDiv(Math.floorDiv(pos.getZ() - 8, 16), SPACING);
        ChunkPos start = islandChunk(world, regionX, regionZ);
        String key = start.x + "," + start.z;
        NBTTagCompound heights = IslandHeights.get(world).data;
        if (!heights.hasKey(key)) {
            return false;
        }
        int y = heights.getInteger(key);
        int dx = pos.getX() - start.getXStart() - 8;
        int dz = pos.getZ() - start.getZStart() - 8;
        Rotation rotation = islandRotation(world, start);
        boolean sideways = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        return pos.getY() >= y && pos.getY() < y + 30 && dx >= 0 && dz >= 0
            && dx < (sideways ? 40 : 29) && dz < (sideways ? 29 : 40);
    }

    private static Rotation islandRotation(World world, ChunkPos start) {
        return Rotation.values()[new Random(world.getSeed() ^ ChunkPos.asLong(start.x, start.z)).nextInt(4)];
    }

    @SubscribeEvent
    public static void suppressIslandSpawns(LivingSpawnEvent.CheckSpawn event) {
        World world = event.getWorld();
        if (!event.isSpawner() && world.provider.getDimension() == 0
            && inIsland(world, new BlockPos(event.getX(), event.getY(), event.getZ()))) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void locate(CommandEvent event) {
        if (!(event.getCommand() instanceof CommandLocate) || event.getParameters().length != 1
            || !ISLAND.toString().equals(event.getParameters()[0])) {
            return;
        }
        event.setCanceled(true);
        ICommandSender sender = event.getSender();
        World world = sender.getEntityWorld();
        BlockPos pos = sender.getPosition();
        int regionX = Math.floorDiv(pos.getX(), SPACING * 16);
        int regionZ = Math.floorDiv(pos.getZ(), SPACING * 16);
        BlockPos nearest = null;
        double distance = Double.MAX_VALUE;
        if (world.provider.getDimension() == 0 && world.getWorldInfo().isMapFeaturesEnabled()) {
            for (int dx = -8; dx <= 8; dx++) {
                for (int dz = -8; dz <= 8; dz++) {
                    ChunkPos start = islandChunk(world, regionX + dx, regionZ + dz);
                    BlockPos target = new BlockPos(start.getXStart() + 8, 0, start.getZStart() + 8);
                    double candidate = pos.distanceSq(target);
                    if (candidate < distance && isCold(world, start)) {
                        nearest = target;
                        distance = candidate;
                    }
                }
            }
        }
        if (nearest == null) {
            event.setException(new CommandException("commands.locate.failure", ISLAND.toString()));
        } else {
            sender.sendMessage(new TextComponentTranslation("commands.locate.success", ISLAND.toString(),
                nearest.getX(), nearest.getZ()));
        }
    }

    private static void lotusPatch(World world, Random random, BlockPos center) {
        BlockPos surface = world.getHeight(center).down();
        if (world.getBlockState(surface).getBlock() != Blocks.WATER) {
            return;
        }
        while (world.getBlockState(surface.down()).getBlock() == Blocks.WATER) {
            surface = surface.down();
        }
        for (int i = 0; i < 96; i++) {
            BlockPos pos = surface.add(random.nextInt(8) - random.nextInt(8), random.nextInt(4) - random.nextInt(4),
                random.nextInt(8) - random.nextInt(8));
            if (world.isBlockLoaded(pos) && world.getBlockState(pos).getBlock() == Blocks.WATER
                && world.getBlockState(pos).getValue(BlockLiquid.LEVEL) == 0) {
                FlightLotus.placeWild(world, pos);
            }
        }
    }

    public static final class IslandHeights extends WorldSavedData {
        private static final String NAME = "delighto_flight_cloud_islands";
        private NBTTagCompound data = new NBTTagCompound();

        public IslandHeights(String name) {
            super(name);
        }

        static IslandHeights get(World world) {
            MapStorage storage = world.getPerWorldStorage();
            IslandHeights heights = (IslandHeights) storage.getOrLoadData(IslandHeights.class, NAME);
            if (heights == null) {
                heights = new IslandHeights(NAME);
                storage.setData(NAME, heights);
            }
            return heights;
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            data = tag;
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound tag) {
            return data;
        }
    }
}
