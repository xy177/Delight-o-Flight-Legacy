package com.xy177.delightoflightlegacy;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.IGrowable;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

public final class CloudberryBush extends BlockBush implements IGrowable {
    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 3);
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(3 / 16D, 0, 3 / 16D, 13 / 16D, 10 / 16D, 13 / 16D);

    CloudberryBush() {
        setTickRandomly(true);
        setDefaultState(blockState.getBaseState().withProperty(AGE, 0));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AGE);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AGE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(AGE, meta & 3);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return FlightContent.CLOUD_BERRIES;
    }

    @Override
    public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
        return new ItemStack(FlightContent.CLOUD_BERRIES);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        super.updateTick(world, pos, state, random);
        if (world.getBlockState(pos) == state && state.getValue(AGE) < 3 && world.getLightFromNeighbors(pos.up()) >= 9
            && ForgeHooks.onCropsGrowPre(world, pos, state, random.nextInt(5) == 0)) {
            grow(world, random, pos, state);
            ForgeHooks.onCropsGrowPost(world, pos, state, world.getBlockState(pos));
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
        world.setBlockState(pos, state.withProperty(AGE, Math.min(3, state.getValue(AGE) + 1)), 2);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
        if (state.getValue(AGE) != 3) {
            return false;
        }
        if (!world.isRemote) {
            spawnAsEntity(world, pos, new ItemStack(FlightContent.CLOUD_BERRIES, 1 + world.rand.nextInt(2)));
            world.setBlockState(pos, getDefaultState(), 2);
        }
        return true;
    }

    static final class Berries extends ItemFood {
        Berries() {
            super(2, .3F, false);
        }

        @Override
        public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                          EnumFacing face, float hitX, float hitY, float hitZ) {
            if (!world.getBlockState(pos).getBlock().isReplaceable(world, pos)) {
                pos = pos.offset(face);
            }
            ItemStack stack = player.getHeldItem(hand);
            Block bush = FlightContent.CLOUD_BUSH;
            if (!player.canPlayerEdit(pos, face, stack) || !world.mayPlace(bush, pos, false, face, player)) {
                return EnumActionResult.PASS;
            }
            if (!world.isRemote && world.setBlockState(pos, bush.getDefaultState(), 3) && !player.isCreative()) {
                stack.shrink(1);
            }
            return EnumActionResult.SUCCESS;
        }
    }
}
