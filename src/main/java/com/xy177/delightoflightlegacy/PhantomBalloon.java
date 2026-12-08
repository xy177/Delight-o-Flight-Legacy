package com.xy177.delightoflightlegacy;

import com.wdcftgg.farmersdelightlegacy.common.tile.TileEntityBasket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;

public final class PhantomBalloon extends Entity {
    static final ResourceLocation WOODEN = new ResourceLocation("farmersdelight", "wooden_basket");
    static final ResourceLocation BAMBOO = new ResourceLocation("farmersdelight", "bamboo_basket");
    private static final DataParameter<Boolean> BAMBOO_BASKET =
        EntityDataManager.createKey(PhantomBalloon.class, DataSerializers.BOOLEAN);
    private final List<ItemStack> products = new ArrayList<>();
    private double startY;
    private int flightTicks;

    public PhantomBalloon(World world) {
        super(world);
        setSize(.875F, 2.625F);
        noClip = true;
        setNoGravity(true);
    }

    @Override
    protected void entityInit() {
        dataManager.register(BAMBOO_BASKET, false);
    }

    public boolean hasBambooBasket() {
        return dataManager.get(BAMBOO_BASKET);
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote || ++flightTicks <= 10) {
            return;
        }
        double speed = .05 + .01 * (flightTicks - 11);
        setPosition(posX, Math.min(posY + speed, startY + 200), posZ);
        if (posY >= startY + 200) {
            for (ItemStack stack : products) {
                EntityItem dropped = new EntityItem(world, posX, posY, posZ, stack);
                dropped.setGlowing(true);
                dropped.setDefaultPickupDelay();
                world.spawnEntity(dropped);
            }
            setDead();
        }
    }

    private void addProduct(ItemStack output, int inputCount) {
        int remaining = output.getCount() * inputCount;
        while (remaining > 0) {
            ItemStack stack = output.copy();
            int count = Math.min(remaining, stack.getMaxStackSize());
            stack.setCount(count);
            products.add(stack);
            remaining -= count;
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setBoolean("BambooBasket", hasBambooBasket());
        tag.setDouble("StartY", startY);
        tag.setInteger("FlightTicks", flightTicks);
        NBTTagList items = new NBTTagList();
        for (ItemStack stack : products) {
            items.appendTag(stack.writeToNBT(new NBTTagCompound()));
        }
        tag.setTag("Products", items);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        dataManager.set(BAMBOO_BASKET, tag.getBoolean("BambooBasket"));
        startY = tag.getDouble("StartY");
        flightTicks = tag.getInteger("FlightTicks");
        products.clear();
        NBTTagList items = tag.getTagList("Products", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < items.tagCount(); i++) {
            ItemStack stack = new ItemStack(items.getCompoundTagAt(i));
            if (!stack.isEmpty()) {
                products.add(stack);
            }
        }
    }

    static final class BalloonItem extends Item {
        @Override
        public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos, EnumFacing facing,
                                               float hitX, float hitY, float hitZ, EnumHand hand) {
            ResourceLocation block = world.getBlockState(pos).getBlock().getRegistryName();
            boolean bamboo = BAMBOO.equals(block);
            if ((!bamboo && !WOODEN.equals(block)) || !world.isBlockModifiable(player, pos)
                || !player.canPlayerEdit(pos, facing, player.getHeldItem(hand))) {
                return EnumActionResult.PASS;
            }
            TileEntity tile = world.getTileEntity(pos);
            if (!(tile instanceof TileEntityBasket)) {
                return EnumActionResult.PASS;
            }
            if (world.isRemote) {
                return EnumActionResult.SUCCESS;
            }
            IInventory basket = (TileEntityBasket) tile;
            PhantomBalloon balloon = new PhantomBalloon(world);
            balloon.setLocationAndAngles(pos.getX() + .5, pos.getY(), pos.getZ() + .5, player.rotationYaw, 0);
            balloon.startY = pos.getY();
            balloon.dataManager.set(BAMBOO_BASKET, bamboo);
            for (int slot = 0; slot < basket.getSizeInventory(); slot++) {
                ItemStack input = basket.getStackInSlot(slot);
                balloon.addProduct(FlightRecipes.conversionResult(input), input.getCount());
            }
            if (!world.spawnEntity(balloon)) {
                return EnumActionResult.FAIL;
            }
            basket.clear();
            world.setBlockToAir(pos);
            if (!player.isCreative()) {
                player.getHeldItem(hand).shrink(1);
            }
            return EnumActionResult.SUCCESS;
        }
    }
}
