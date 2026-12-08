package com.xy177.delightoflightlegacy;

import com.wdcftgg.farmersdelightlegacy.common.item.ItemKnife;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

final class Mooncake extends Block {
    enum Stage { SKIN, RAW, COOKED }

    private static final PropertyInteger PART = PropertyInteger.create("part", 0, 3);
    static final PropertyInteger FILLING = PropertyInteger.create("filling", 0, 1);
    static final PropertyInteger SERVINGS = PropertyInteger.create("servings", 0, 3);
    private static final AxisAlignedBB[] SHAPES = {
        new AxisAlignedBB(.25, 0, .25, 1, .625, 1),
        new AxisAlignedBB(0, 0, .25, .75, .625, 1),
        new AxisAlignedBB(.25, 0, 0, 1, .625, .75),
        new AxisAlignedBB(0, 0, 0, .75, .625, .75)
    };

    private final Stage stage;

    Mooncake(Stage stage) {
        super(Material.CAKE);
        this.stage = stage;
        setHardness(0.5F);
        setSoundType(SoundType.CLOTH);
        setDefaultState(blockState.getBaseState().withProperty(PART, 0).withProperty(FILLING, 0).withProperty(SERVINGS, 0));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, PART, FILLING, SERVINGS);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(PART) | (state.getValue(stage == Stage.RAW ? FILLING : SERVINGS) << 2);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(PART, meta & 3)
            .withProperty(stage == Stage.RAW ? FILLING : SERVINGS, stage == Stage.RAW ? (meta >> 2) & 1 : meta >> 2);
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        for (int part = 0; part < 4; part++) {
            BlockPos at = partPos(pos, part);
            IBlockState state = world.getBlockState(at);
            if (!world.isBlockLoaded(at) || !state.getBlock().isReplaceable(world, at)
                || !world.checkNoEntityCollision(SHAPES[part].offset(at))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        setParts(world, pos, state);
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
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing side) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPES[state.getValue(PART)];
    }

    @Override
    public int quantityDropped(java.util.Random random) {
        return 0;
    }

    @Override
    public void onBlockHarvested(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        BlockPos master = masterPos(pos, state);
        for (int part = 0; part < 4; part++) {
            IBlockState quarter = world.getBlockState(partPos(master, part));
            if (quarter.getBlock() != this || quarter.getValue(PART) != part || quarter.getValue(SERVINGS) != 0) {
                return;
            }
        }
        if (!world.isRemote && !player.isCreative()) {
            spawnAsEntity(world, pos, new ItemStack(this));
        }
        clearOtherParts(world, master, pos);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (stage != Stage.COOKED && !(world.getBlockState(pos).getBlock() instanceof Mooncake)) {
            clearOtherParts(world, masterPos(pos, state), pos);
        }
        super.breakBlock(world, pos, state);
    }

    private void clearOtherParts(World world, BlockPos master, BlockPos except) {
        for (int part = 0; part < 4; part++) {
            BlockPos at = partPos(master, part);
            IBlockState state = world.getBlockState(at);
            if (!at.equals(except) && state.getBlock() == this && state.getValue(PART) == part) {
                world.setBlockToAir(at);
            }
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            return true;
        }
        ItemStack held = player.getHeldItem(hand);
        BlockPos master = masterPos(pos, state);
        IBlockState masterState = world.getBlockState(master);
        if (stage == Stage.COOKED) {
            if (!ItemKnife.isKnife(held)) {
                return hint(player, "gaint_rabbish_moon_cake.knife_required");
            }
            int used = state.getValue(SERVINGS);
            spawnAsEntity(world, pos, FlightContent.stack("gaint_rabbish_moon_cake_slice"));
            if (used == 3) {
                world.setBlockToAir(pos);
            } else {
                world.setBlockState(pos, state.withProperty(SERVINGS, used + 1));
            }
            held.damageItem(1, player);
            return true;
        }
        if (masterState.getBlock() != this || masterState.getValue(PART) != 0) {
            return false;
        }
        if (stage == Stage.SKIN) {
            Block result = FlightRecipes.fillingResult(held);
            if (result == null) {
                return hint(player, "raw_moon_cake_skin.invalid");
            }
            if (result instanceof Mooncake) {
                setParts(world, master, result.getDefaultState());
            } else if (!world.setBlockState(master, result.getDefaultState())) {
                return false;
            }
        } else if (masterState.getValue(FILLING) == 0) {
            if (!OreDictionary.containsMatch(false, OreDictionary.getOres("foodDough"), held)) {
                return hint(player, "raw_gaint_rabbish_moon_cake.dough_required");
            }
            setParts(world, master, masterState.withProperty(FILLING, 1));
        } else {
            return false;
        }
        if (!player.isCreative()) {
            held.shrink(1);
        }
        return true;
    }

    private static boolean hint(EntityPlayer player, String message) {
        player.sendStatusMessage(new TextComponentTranslation("delighto_flight." + message), true);
        return true;
    }

    private static BlockPos masterPos(BlockPos pos, IBlockState state) {
        int part = state.getValue(PART);
        return pos.add(-(part & 1), 0, -(part >> 1));
    }

    private static BlockPos partPos(BlockPos master, int part) {
        return master.add(part & 1, 0, part >> 1);
    }

    private static void setParts(World world, BlockPos master, IBlockState state) {
        for (int part = 0; part < 4; part++) {
            world.setBlockState(partPos(master, part), state.withProperty(PART, part), 3);
        }
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return stage == Stage.RAW && state.getValue(PART) == 0;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new BakingTile();
    }

    public static final class BakingTile extends TileEntity implements ITickable {
        private int progress;

        @Override
        public void update() {
            if (world.isRemote || world.getTotalWorldTime() % 20 != 0
                || world.getBlockState(pos).getValue(FILLING) == 0) {
                return;
            }
            for (int part = 0; part < 4; part++) {
                BlockPos quarter = partPos(pos, part);
                if (world.getBlockState(quarter.down()).getBlock() != Blocks.MAGMA) {
                    if (progress != 0) {
                        progress = 0;
                        markDirty();
                    }
                    return;
                }
            }
            if (++progress >= 46) {
                setParts(world, pos, FlightContent.COOKED_MOONCAKE.getDefaultState());
            } else {
                markDirty();
            }
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            tag.setInteger("BakingProgress", progress);
            return tag;
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            progress = tag.getInteger("BakingProgress");
        }
    }
}
