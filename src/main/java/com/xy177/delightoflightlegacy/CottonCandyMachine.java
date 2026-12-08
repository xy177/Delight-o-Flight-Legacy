package com.xy177.delightoflightlegacy;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

final class CottonCandyMachine extends BlockHorizontal {
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0, 0, 0, 1, 0.875, 1);

    CottonCandyMachine() {
        super(Material.IRON);
        setHardness(2.0F);
        setSoundType(SoundType.METAL);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.getHorizontal(meta));
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing side, float hitX, float hitY,
                                            float hitZ, int meta, EntityLivingBase placer, EnumHand hand) {
        return getDefaultState().withProperty(FACING, placer.getHorizontalFacing());
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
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
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SpinningTile();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
        TileEntity tile = world.getTileEntity(pos);
        if (hand == EnumHand.MAIN_HAND && !world.isRemote && tile instanceof SpinningTile) {
            ((SpinningTile) tile).interact(player);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (!world.isRemote && tile instanceof SpinningTile) {
            SpinningTile machine = (SpinningTile) tile;
            for (int slot = 0; slot < machine.inventory.getSlots(); slot++) {
                Block.spawnAsEntity(world, pos, machine.inventory.getStackInSlot(slot));
            }
        }
        super.breakBlock(world, pos, state);
    }

    public static final class SpinningTile extends TileEntity implements ITickable {
        private final ItemStackHandler inventory = new ItemStackHandler(3) {
            @Override
            protected void onContentsChanged(int slot) {
                sync();
            }
        };
        private FlightRecipes.Recipe recipe;
        private UUID spinner;
        private long lastUse;
        private int progress;
        private int color = -1;
        private int duration;
        private ItemStack output = ItemStack.EMPTY;

        ItemStack stack(int slot) {
            return inventory.getStackInSlot(slot);
        }

        boolean isSpinning() {
            return color >= 0;
        }

        int progressSize(EntityPlayer player) {
            return duration > 0 && player.getUniqueID().equals(spinner) ? Math.min(16, progress * 16 / duration) : 0;
        }

        boolean spinningFor(EntityPlayer player) {
            return duration > 0 && player.getUniqueID().equals(spinner);
        }

        ItemStack output() {
            return output;
        }

        void interact(EntityPlayer player) {
            if (spinner != null && !spinner.equals(player.getUniqueID())) {
                player.sendStatusMessage(new TextComponentTranslation("delighto_flight.cotton_candy_machine.occupied"), true);
                return;
            }
            ItemStack held = player.getHeldItemMainhand();
            if (held.getItem() == Items.STICK) {
                lastUse = world.getTotalWorldTime();
                if (spinner == null) {
                    recipe = matchingRecipe();
                    if (recipe != null) {
                        spinner = player.getUniqueID();
                        updateRecipe();
                    }
                }
            } else {
                stop();
                if (held.isEmpty()) {
                    for (int slot = inventory.getSlots() - 1; slot >= 0; slot--) {
                        ItemStack removed = inventory.extractItem(slot, 64, false);
                        if (!removed.isEmpty()) {
                            if (!player.isCreative()) {
                                ItemHandlerHelper.giveItemToPlayer(player, removed);
                            }
                            play("remove", .25F, .5F);
                            break;
                        }
                    }
                } else {
                    insert(player, held);
                }
            }
        }

        private void insert(EntityPlayer player, ItemStack held) {
            int empty = -1;
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack existing = inventory.getStackInSlot(slot);
                if (existing.isEmpty()) {
                    if (empty < 0) {
                        empty = slot;
                    }
                } else if (ItemHandlerHelper.canItemStacksStack(existing, held)
                    && existing.getCount() < existing.getMaxStackSize()) {
                    putStack(player, held, slot);
                    return;
                }
            }
            if (empty >= 0) {
                putStack(player, held, empty);
            }
        }

        private void putStack(EntityPlayer player, ItemStack held, int slot) {
            ItemStack remaining = inventory.insertItem(slot, held.copy(), false);
            play("place", 1, .8F);
            if (!player.isCreative()) {
                held.setCount(remaining.getCount());
            }
        }

        private void play(String name, float volume, float pitch) {
            world.playSound(null, pos, FlightSounds.get("block.cotton_candy_machine." + name), SoundCategory.BLOCKS, volume, pitch);
        }

        private FlightRecipes.Recipe matchingRecipe() {
            List<ItemStack> ingredients = new ArrayList<>(3);
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (!stack.isEmpty()) {
                    ingredients.add(stack);
                }
            }
            return FlightRecipes.spinningFor(ingredients);
        }

        @Override
        public void update() {
            if (world.isRemote) {
                if (isSpinning()) {
                    if (progress < duration) {
                        progress++;
                    }
                    double angle = world.getTotalWorldTime() * .2;
                    double red = Math.max(0.001, ((color >> 16) & 255) / 255.0);
                    double green = ((color >> 8) & 255) / 255.0;
                    double blue = (color & 255) / 255.0;
                    world.spawnParticle(EnumParticleTypes.REDSTONE, pos.getX() + .5 + .4 * Math.cos(angle),
                        pos.getY() + .7075, pos.getZ() + .5 + .4 * Math.sin(angle), red, green, blue);
                    world.spawnParticle(EnumParticleTypes.REDSTONE, pos.getX() + .5 - .4 * Math.cos(angle),
                        pos.getY() + .8575, pos.getZ() + .5 - .4 * Math.sin(angle), red, green, blue);
                }
                return;
            }
            if (spinner == null) {
                return;
            }
            EntityPlayer player = world.getPlayerEntityByUUID(spinner);
            RayTraceResult target = player == null ? null : player.rayTrace(5, 1);
            if (player == null || !player.isEntityAlive() || player.getHeldItemMainhand().getItem() != Items.STICK
                || world.getTotalWorldTime() - lastUse > 8 || target == null || !pos.equals(target.getBlockPos())) {
                stop();
                return;
            }
            if (++progress < duration) {
                return;
            }
            EntityItem product = new EntityItem(world, pos.getX() + .5, pos.getY() + .875, pos.getZ() + .5, recipe.output());
            if (!world.spawnEntity(product)) {
                stop();
                return;
            }
            player.getHeldItemMainhand().shrink(1);
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                inventory.extractItem(slot, 1, false);
            }
            recipe = matchingRecipe();
            if (recipe == null) {
                stop();
            } else {
                updateRecipe();
            }
        }

        private void updateRecipe() {
            progress = 0;
            color = recipe.color;
            duration = recipe.time;
            output = recipe.output();
            sync();
        }

        private void stop() {
            if (spinner != null) {
                spinner = null;
                recipe = null;
                progress = 0;
                color = -1;
                duration = 0;
                output = ItemStack.EMPTY;
                sync();
            }
        }

        private void sync() {
            if (world != null && !world.isRemote) {
                markDirty();
                IBlockState state = world.getBlockState(pos);
                world.notifyBlockUpdate(pos, state, state, 2);
            }
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            tag.setTag("Inventory", inventory.serializeNBT());
            return tag;
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            inventory.deserializeNBT(tag.getCompoundTag("Inventory"));
        }

        @Override
        public NBTTagCompound getUpdateTag() {
            NBTTagCompound tag = writeToNBT(new NBTTagCompound());
            tag.setInteger("Color", color);
            tag.setInteger("Progress", progress);
            tag.setInteger("Duration", duration);
            tag.setTag("Output", output.serializeNBT());
            if (spinner != null) {
                tag.setUniqueId("Spinner", spinner);
            }
            return tag;
        }

        @Override
        public void handleUpdateTag(NBTTagCompound tag) {
            readFromNBT(tag);
            color = tag.getInteger("Color");
            progress = tag.getInteger("Progress");
            duration = tag.getInteger("Duration");
            output = new ItemStack(tag.getCompoundTag("Output"));
            spinner = tag.hasUniqueId("Spinner") ? tag.getUniqueId("Spinner") : null;
        }

        @Override
        public SPacketUpdateTileEntity getUpdatePacket() {
            return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
        }

        @Override
        public void onDataPacket(NetworkManager network, SPacketUpdateTileEntity packet) {
            handleUpdateTag(packet.getNbtCompound());
        }
    }
}
