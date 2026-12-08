package com.xy177.delightoflightlegacy;

import java.util.ListIterator;
import java.util.Random;
import net.minecraft.entity.monster.EntityVindicator;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Mirror;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.ChunkGeneratorOverworld;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureComponentTemplate;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraft.world.gen.structure.WoodlandMansion;
import net.minecraft.world.gen.structure.WoodlandMansionPieces;
import net.minecraft.world.gen.structure.template.PlacementSettings;
import net.minecraft.world.gen.structure.template.TemplateManager;
import net.minecraftforge.event.terraingen.InitMapGenEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

public final class FlightMansion extends WoodlandMansion {
    private FlightMansion(ChunkGeneratorOverworld generator) {
        super(generator);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void registerKitchen(InitMapGenEvent event) {
        if (event.getType() == InitMapGenEvent.EventType.WOODLAND_MANSION
            && event.getNewGen().getClass() == WoodlandMansion.class) {
            ChunkGeneratorOverworld generator = ObfuscationReflectionHelper.getPrivateValue(
                WoodlandMansion.class, (WoodlandMansion) event.getNewGen(), "field_191075_h");
            event.setNewGen(new FlightMansion(generator));
        }
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        StructureStart start = super.getStructureStart(chunkX, chunkZ);
        ListIterator<StructureComponent> pieces = start.getComponents().listIterator();
        while (pieces.hasNext()) {
            StructureComponent piece = pieces.next();
            if (piece.getClass() == WoodlandMansionPieces.MansionTemplate.class) {
                NBTTagCompound data = piece.createStructureBaseNBT();
                if (data.getString("Template").matches("1x1_a[1-5]")) {
                    pieces.set(new Kitchen(world.getSaveHandler().getStructureTemplateManager(), data));
                    break;
                }
            }
        }
        return start;
    }

    public static final class Kitchen extends StructureComponentTemplate {
        public Kitchen() {
        }

        Kitchen(TemplateManager manager, NBTTagCompound data) {
            load(manager, data, new BlockPos(data.getInteger("TPX"), data.getInteger("TPY"), data.getInteger("TPZ")));
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound data) {
            super.writeStructureToNBT(data);
            data.setString("Rot", placeSettings.getRotation().name());
            data.setString("Mi", placeSettings.getMirror().name());
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound data, TemplateManager manager) {
            super.readStructureFromNBT(data, manager);
            load(manager, data, templatePosition);
        }

        private void load(TemplateManager manager, NBTTagCompound data, BlockPos position) {
            PlacementSettings settings = new PlacementSettings().setIgnoreEntities(true)
                .setRotation(Rotation.valueOf(data.getString("Rot"))).setMirror(Mirror.valueOf(data.getString("Mi")));
            setup(manager.getTemplate(null, DelightoFlightLegacy.id("1x1_a6")), position, settings);
        }

        @Override
        protected void handleDataMarker(String marker, BlockPos position, World world, Random random, StructureBoundingBox bounds) {
            if ("Cook".equals(marker)) {
                EntityVindicator cook = new EntityVindicator(world);
                cook.enablePersistence();
                cook.moveToBlockPosAndAngles(position, 0, 0);
                cook.onInitialSpawn(world.getDifficultyForLocation(position), null);
                Item skillet = ForgeRegistries.ITEMS.getValue(new ResourceLocation("farmersdelight", "skillet"));
                if (skillet != null) {
                    cook.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(skillet));
                }
                world.spawnEntity(cook);
                world.setBlockState(position, Blocks.AIR.getDefaultState(), 2);
            }
        }
    }
}
