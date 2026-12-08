package com.xy177.delightoflightlegacy;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.registries.IForgeRegistry;
import xy177.farmersfuturedelight.api.IWaterloggableBlock;
import xy177.farmersfuturedelight.api.WaterloggedBlockApi;
import xy177.farmersfuturedelight.common.FFDConfig;

final class FlightLotus {
    static final Block ROOTED = FlightContent.named("rooted_mud", new RootedMud());
    static final Rhizome RHIZOME = FlightContent.named("lotus_rhizome", new Rhizome());
    static final Bud BUD = FlightContent.named("lotus_bud", new Bud());
    static final Flower FLOWER = FlightContent.named("lotus_flower", new Flower());
    static final Block DECORATIVE = FlightContent.named("decorative_lotus_flower", new Decorative());
    static final Wild WILD = FlightContent.named("wild_lotus", new Wild());
    private static final Block CRATE = FlightContent.named("lotus_root_crate", FlightContent.solid(Material.WOOD, 2, SoundType.WOOD));
    private static final Block RICE = FlightContent.named("lotus_leaf_rice_block", new FlightFeast("lotus_leaf_rice", "minecraft:bowl", .5F));

    static boolean enabled() {
        return FFDConfig.isWaterloggingEnabled();
    }

    static void registerBlocks(IForgeRegistry<Block> registry) {
        if (enabled()) {
            registry.registerAll(ROOTED, RHIZOME, BUD, FLOWER, DECORATIVE, WILD, CRATE, RICE);
            WaterloggedBlockApi.registerRenderedBlock(RHIZOME);
            WaterloggedBlockApi.registerRenderedBlock(BUD);
            WaterloggedBlockApi.registerRenderedBlock(WILD);
        }
    }

    static void registerItems(IForgeRegistry<Item> registry) {
        if (enabled()) {
            registry.registerAll(
                FlightContent.named("lotus_seeds", new Seeds()),
                FlightContent.named("lotus_leaf", new Item()),
                FlightContent.named("lotus_flower", new WaterItem(DECORATIVE)),
                FlightContent.named("wild_lotus", new WaterItem(WILD)),
                FlightContent.named("rooted_mud", item(ROOTED)),
                FlightContent.named("lotus_root_crate", item(CRATE)),
                FlightContent.named("lotus_leaf_rice_block", item(RICE).setMaxStackSize(1)));
        }
    }

    private static ItemBlock item(Block block) {
        return new ItemBlock(block) {
            @Override
            public String getUnlocalizedName(ItemStack stack) {
                return "item.delighto_flight." + getRegistryName().getResourcePath();
            }
        };
    }

    private static Block mud() {
        return FlightClimate.dependencyBlock("farmers_future_delight", "mud");
    }

    static boolean placeWild(World world, BlockPos base) {
        if (world.getBlockState(base.down()).getBlock() == Blocks.AIR
            || !WaterloggedBlockApi.isWaterSource(world, base)
            || !WaterloggedBlockApi.isWaterSource(world, base.up()) || !world.isAirBlock(base.up(2))) {
            return false;
        }
        WILD.place(world, base, WILD.getDefaultState(), 2);
        WILD.place(world, base.up(), WILD.getDefaultState().withProperty(Wild.HALF, net.minecraft.block.BlockDoublePlant.EnumBlockHalf.UPPER), 2);
        return true;
    }

    private static final class Seeds extends Item {
        @Override
        public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing side,
                                         float x, float y, float z) {
            ItemStack held = player.getHeldItem(hand);
            if (mud() == Blocks.AIR || world.getBlockState(pos).getBlock() != mud()
                || !WaterloggedBlockApi.isWaterSource(world, pos.up()) || !player.canPlayerEdit(pos, side, held)) {
                return EnumActionResult.PASS;
            }
            if (!world.isRemote) {
                world.setBlockState(pos, ROOTED.getDefaultState(), 3);
                if (!player.isCreative()) {
                    held.shrink(1);
                }
            }
            return EnumActionResult.SUCCESS;
        }
    }

    private static final class WaterItem extends ItemBlock {
        WaterItem(Block block) {
            super(block);
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return "item.delighto_flight." + getRegistryName().getResourcePath();
        }

        @Override
        public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos clicked, EnumHand hand,
                                         EnumFacing side, float x, float y, float z) {
            ItemStack held = player.getHeldItem(hand);
            BlockPos pos = clicked.offset(side);
            if (side != EnumFacing.UP || !player.canPlayerEdit(pos, side, held)) {
                return EnumActionResult.FAIL;
            }
            boolean placed;
            if (block == WILD) {
                placed = world.isRemote ? WaterloggedBlockApi.isWaterSource(world, pos) && WaterloggedBlockApi.isWaterSource(world, pos.up()) : placeWild(world, pos);
            } else {
                pos = WaterloggedBlockApi.isWaterSource(world, pos) ? pos.up() : pos;
                placed = world.isAirBlock(pos) && WaterloggedBlockApi.isWaterSource(world, pos.down());
                if (placed && !world.isRemote) {
                    world.setBlockState(pos, DECORATIVE.getDefaultState(), 3);
                }
            }
            if (placed && !world.isRemote && !player.isCreative()) {
                held.shrink(1);
            }
            return placed ? EnumActionResult.SUCCESS : EnumActionResult.FAIL;
        }
    }

    static final class RootedMud extends Block implements IGrowable {
        RootedMud() {
            super(Material.GROUND);
            setHardness(.5F);
            setSoundType(SoundType.GROUND);
            setTickRandomly(true);
        }

        @Override
        public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                        EnumFacing side, float x, float y, float z) {
            ItemStack held = player.getHeldItem(hand);
            if (!(held.getItem() instanceof ItemHoe || held.getItem().getToolClasses(held).contains("hoe"))) {
                return false;
            }
            if (!world.isRemote) {
                world.setBlockState(pos, mud().getDefaultState(), 3);
                spawnAsEntity(world, pos, FlightContent.stack("lotus_root"));
                held.damageItem(1, player);
            }
            return true;
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            if (canGrow(world, pos, state, false) && (FlightCombat.fullMoon(world) || random.nextInt(3) == 0)) {
                grow(world, random, pos, state);
            }
        }

        @Override
        public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean client) {
            return world.getBlockState(pos.up()).getBlock() == Blocks.WATER && WaterloggedBlockApi.isWaterSource(world, pos.up());
        }

        @Override
        public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
            return true;
        }

        @Override
        public void grow(World world, Random random, BlockPos pos, IBlockState state) {
            for (int depth = 1; depth <= 2; depth++) {
                BlockPos root = pos.down(depth);
                if (world.getBlockState(root).getBlock() != mud()) {
                    break;
                }
                world.setBlockState(root, getDefaultState(), 2);
            }
            BlockPos surface = pos.up();
            if (world.getBlockState(surface.up()).getBlock() == Blocks.WATER) {
                RHIZOME.place(world, surface, RHIZOME.getDefaultState(), 2);
            } else {
                BUD.place(world, surface, BUD.getDefaultState().withProperty(BlockHorizontal.FACING,
                    EnumFacing.getHorizontal(random.nextInt(4))), 2);
            }
        }
    }

    private static abstract class Plant extends Block {
        Plant() {
            super(Material.PLANTS);
            setSoundType(SoundType.PLANT);
            setTickRandomly(true);
        }

        @Override
        public boolean isOpaqueCube(IBlockState state) {
            return false;
        }

        @Override
        public boolean isFullCube(IBlockState state) {
            return false;
        }

        @Override
        public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            return NULL_AABB;
        }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            return new AxisAlignedBB(.125, 0, .125, .875, .75, .875);
        }

        @Override
        public BlockRenderLayer getBlockLayer() {
            return BlockRenderLayer.CUTOUT;
        }

        @Override
        public int quantityDropped(Random random) {
            return 0;
        }

        @Override
        public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
            if (!world.isRemote && !supported(world, pos, state)) {
                remove(world, pos, state);
            }
        }

        boolean supported(World world, BlockPos pos, IBlockState state) {
            Block below = world.getBlockState(pos.down()).getBlock();
            return below == ROOTED || below == RHIZOME || below == BUD;
        }

        void remove(World world, BlockPos pos, IBlockState state) {
            world.setBlockToAir(pos);
        }
    }

    private static abstract class WetPlant extends Plant implements IWaterloggableBlock {
        static final PropertyBool WATER = PropertyBool.create("waterlogged");

        @Override
        public boolean isWaterloggedState(IBlockState state) {
            return state.getValue(WATER);
        }

        @Override
        public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
            super.neighborChanged(state, world, pos, block, from);
            if (world.getBlockState(pos).getBlock() == this && WaterloggedBlockApi.isWaterlogged(world, pos)) {
                WaterloggedBlockApi.onNeighborChanged(world, pos, this);
            }
        }

        @Override
        public IBlockState setWaterloggedState(IBlockState state, boolean waterlogged) {
            return state.withProperty(WATER, waterlogged);
        }

        void place(World world, BlockPos pos, IBlockState state, int flags) {
            WaterloggedBlockApi.setContainedFluid(world, pos, state, net.minecraftforge.fluids.FluidRegistry.WATER, flags);
        }

        @Override
        void remove(World world, BlockPos pos, IBlockState state) {
            if (!WaterloggedBlockApi.restoreFluid(world, pos, state, 3)) {
                world.setBlockToAir(pos);
            }
        }

        @Override
        public void breakBlock(World world, BlockPos pos, IBlockState state) {
            super.breakBlock(world, pos, state);
            if (world.isAirBlock(pos)) {
                WaterloggedBlockApi.restoreFluid(world, pos, state, 3);
            }
        }

        @Override
        public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean willHarvest) {
            onBlockHarvested(world, pos, state, player);
            return WaterloggedBlockApi.restoreFluid(world, pos, state, 3) || world.setBlockToAir(pos);
        }

        @Override
        public boolean canRenderInLayer(IBlockState state, BlockRenderLayer layer) {
            return layer == BlockRenderLayer.CUTOUT || layer == BlockRenderLayer.TRANSLUCENT;
        }
    }

    private static final class Rhizome extends WetPlant {
        static final PropertyInteger AGE = PropertyInteger.create("rhizome_age", 0, 1);

        Rhizome() {
            setDefaultState(blockState.getBaseState().withProperty(AGE, 0).withProperty(WATER, false));
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, AGE, WATER);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(AGE) | (state.getValue(WATER) ? 2 : 0);
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(AGE, meta & 1).withProperty(WATER, (meta & 2) != 0);
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            BlockPos up = pos.up();
            if (state.getValue(AGE) == 0 && world.getBlockState(up).getBlock() == Blocks.WATER
                && net.minecraftforge.common.ForgeHooks.onCropsGrowPre(world, pos, state,
                    FlightCombat.fullMoon(world) || random.nextInt(4) == 0)) {
                world.setBlockState(pos, state.withProperty(AGE, 1), 2);
                if (world.getBlockState(up.up()).getBlock() == Blocks.WATER) {
                    place(world, up, getDefaultState(), 2);
                } else {
                    BUD.place(world, up, BUD.getDefaultState().withProperty(BlockHorizontal.FACING,
                        EnumFacing.getHorizontal(random.nextInt(4))), 2);
                }
                net.minecraftforge.common.ForgeHooks.onCropsGrowPost(world, pos, state, world.getBlockState(pos));
            }
        }
    }

    private static final class Bud extends WetPlant implements IGrowable {
        static final PropertyInteger AGE = PropertyInteger.create("bud_age", 0, 2);
        static final PropertyInteger HIGH = PropertyInteger.create("high", 0, 1);
        static final PropertyInteger SLOPE = PropertyInteger.create("slope", 0, 1);

        Bud() {
            setDefaultState(blockState.getBaseState().withProperty(AGE, 0).withProperty(HIGH, 0).withProperty(SLOPE, 0)
                .withProperty(BlockHorizontal.FACING, EnumFacing.NORTH).withProperty(WATER, true));
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, AGE, HIGH, SLOPE, BlockHorizontal.FACING, WATER);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(AGE) | state.getValue(BlockHorizontal.FACING).getHorizontalIndex() << 2;
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(AGE, Math.min(2, meta & 3)).withProperty(BlockHorizontal.FACING, EnumFacing.getHorizontal(meta >> 2));
        }

        @Override
        public boolean isWaterloggedState(IBlockState state) {
            return true;
        }

        @Override
        public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
            int shape = Math.floorMod((int) pos.toLong(), 3);
            return state.withProperty(HIGH, shape == 0 || state.getValue(AGE) == 0 ? 0 : 1)
                .withProperty(SLOPE, shape == 2 && state.getValue(AGE) != 0 ? 1 : 0);
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            if (canGrow(world, pos, state, false) && net.minecraftforge.common.ForgeHooks.onCropsGrowPre(world, pos, state, true)) {
                advance(world, pos, state, random.nextDouble() < .14D);
                net.minecraftforge.common.ForgeHooks.onCropsGrowPost(world, pos, state, world.getBlockState(pos));
            }
        }

        @Override
        public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean client) {
            BlockPos up = pos.up();
            return state.getValue(AGE) < 2 || world.isAirBlock(up) || world.getBlockState(up).getBlock() == Blocks.WATER;
        }

        @Override
        public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
            return true;
        }

        @Override
        public void grow(World world, Random random, BlockPos pos, IBlockState state) {
            advance(world, pos, state, true);
        }

        private void advance(World world, BlockPos pos, IBlockState state, boolean spread) {
            BlockPos up = pos.up();
            int age = state.getValue(AGE);
            if (spread && world.getBlockState(up).getBlock() == Blocks.WATER) {
                RHIZOME.place(world, pos, RHIZOME.getDefaultState().withProperty(Rhizome.AGE, 1), 2);
                place(world, up, state, 2);
            } else if (world.isAirBlock(up)) {
                if (age < 2) {
                    world.setBlockState(pos, state.withProperty(AGE, age + 1), 2);
                } else {
                    world.setBlockState(up, FLOWER.getDefaultState().withProperty(Flower.HIGH, getActualState(state, world, pos).getValue(HIGH)), 2);
                }
            } else if (age == 1) {
                world.setBlockState(pos, state.withProperty(AGE, 2), 2);
            }
        }

        @Override
        public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                        EnumFacing side, float x, float y, float z) {
            ItemStack held = player.getHeldItem(hand);
            if (state.getValue(AGE) == 2 && FlightClimate.isShears(held)) {
                if (!world.isRemote) {
                    spawnAsEntity(world, pos, FlightContent.stack("lotus_leaf"));
                    world.playSound(null, pos, SoundEvents.ENTITY_MOOSHROOM_SHEAR, SoundCategory.BLOCKS, 1, 1);
                    world.setBlockState(pos, state.withProperty(AGE, 1), 2);
                }
                return true;
            }
            return false;
        }
    }

    private static final class Flower extends Plant implements IGrowable {
        static final PropertyInteger AGE = PropertyInteger.create("flower_age", 0, 3);
        static final PropertyInteger HIGH = PropertyInteger.create("high", 0, 1);

        Flower() {
            setDefaultState(blockState.getBaseState().withProperty(AGE, 0).withProperty(HIGH, 0));
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, AGE, HIGH);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(AGE) | state.getValue(HIGH) << 2;
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(AGE, meta & 3).withProperty(HIGH, meta >> 2 & 1);
        }

        @Override
        public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                        EnumFacing side, float x, float y, float z) {
            ItemStack held = player.getHeldItem(hand);
            int age = state.getValue(AGE);
            if (age >= 2 && FlightClimate.isShears(held)) {
                if (!world.isRemote) {
                    ItemStack drop = FlightContent.stack(age == 3 ? "lotus_seeds" : "lotus_flower");
                    drop.setCount(age == 3 ? 3 : 1);
                    spawnAsEntity(world, pos, drop);
                    world.playSound(null, pos, SoundEvents.ENTITY_MOOSHROOM_SHEAR, SoundCategory.BLOCKS, 1, 1);
                    world.setBlockState(pos, state.withProperty(AGE, age == 3 ? 2 : 0), 2);
                    held.damageItem(1, player);
                    if (age == 2 && FlightCombat.night(world)) {
                        FlightProgress.trigger(player, "cut_lotus_flower_at_night");
                    }
                }
                return true;
            }
            return false;
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            boolean full = FlightCombat.fullMoon(world);
            if (canGrow(world, pos, state, false) && (full || world.getLightFromNeighbors(pos) >= 9)
                && net.minecraftforge.common.ForgeHooks.onCropsGrowPre(world, pos, state, random.nextInt(6) == 0)) {
                world.setBlockState(pos, state.withProperty(AGE, full ? 3 : state.getValue(AGE) + 1), 2);
                net.minecraftforge.common.ForgeHooks.onCropsGrowPost(world, pos, state, world.getBlockState(pos));
            }
        }

        @Override
        public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean client) {
            return state.getValue(AGE) < 3;
        }

        @Override
        public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
            return true;
        }

        @Override
        public void grow(World world, Random random, BlockPos pos, IBlockState state) {
            if (canGrow(world, pos, state, false)) {
                world.setBlockState(pos, state.cycleProperty(AGE), 2);
            }
        }
    }

    private static final class Decorative extends Plant {
        @Override
        boolean supported(World world, BlockPos pos, IBlockState state) {
            return WaterloggedBlockApi.isWaterSource(world, pos.down());
        }

        @Override
        public Item getItemDropped(IBlockState state, Random random, int fortune) {
            return FlightContent.stack("lotus_flower").getItem();
        }

        @Override
        public int quantityDropped(Random random) {
            return 1;
        }
    }

    private static final class Wild extends WetPlant {
        private static final net.minecraft.block.properties.PropertyEnum<net.minecraft.block.BlockDoublePlant.EnumBlockHalf> HALF = net.minecraft.block.BlockDoublePlant.HALF;

        Wild() {
            setDefaultState(blockState.getBaseState().withProperty(HALF, net.minecraft.block.BlockDoublePlant.EnumBlockHalf.LOWER).withProperty(WATER, true));
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, HALF, WATER);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(HALF) == net.minecraft.block.BlockDoublePlant.EnumBlockHalf.UPPER ? 1 : 0;
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(HALF, meta == 1 ? net.minecraft.block.BlockDoublePlant.EnumBlockHalf.UPPER : net.minecraft.block.BlockDoublePlant.EnumBlockHalf.LOWER);
        }

        @Override
        boolean supported(World world, BlockPos pos, IBlockState state) {
            if (state.getValue(HALF) == net.minecraft.block.BlockDoublePlant.EnumBlockHalf.UPPER) {
                return world.getBlockState(pos.down()).getBlock() == this;
            }
            return world.getBlockState(pos.up()).getBlock() == this && !world.isAirBlock(pos.down());
        }

        @Override
        public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, net.minecraft.tileentity.TileEntity tile, ItemStack tool) {
            spawnAsEntity(world, pos, FlightContent.stack(FlightClimate.isShears(tool) ? "wild_lotus" : "lotus_seeds"));
        }
    }

    private FlightLotus() {
    }
}
