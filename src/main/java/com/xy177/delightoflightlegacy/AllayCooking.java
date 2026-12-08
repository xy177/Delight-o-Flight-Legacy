package com.xy177.delightoflightlegacy;

import com.wdcftgg.farmersdelightlegacy.common.tile.TileEntityBasket;
import com.wdcftgg.farmersdelightlegacy.common.tile.TileEntityCookingPot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import xy177.farmersfuturedelight.common.entity.EntityAllay;

@Mod.EventBusSubscriber(modid = DelightoFlightLegacy.ID)
public final class AllayCooking {
    private static final String DESTINATION = "DelightoFlightPot";
    private static final String INPUT_SLOT = "DelightoFlightPotSlot";
    private static final int RANGE = 16;
    private static final Map<EntityAllay, Boolean> ALLAYS = new WeakHashMap<>();

    private AllayCooking() {
    }

    @SubscribeEvent
    public static void equipChef(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof EntityAllay) || !event.getEntityPlayer().isSneaking()) {
            return;
        }
        EntityPlayer player = event.getEntityPlayer();
        EntityAllay allay = (EntityAllay) event.getTarget();
        ItemStack held = event.getItemStack();
        Item item = held.getItem();
        ItemStack head = allay.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
        ItemStack chest = allay.getItemStackFromSlot(EntityEquipmentSlot.CHEST);
        EntityEquipmentSlot change;
        boolean equip;
        if (head.isEmpty() && item == FlightContent.MAGIC_CHEF_HAT) {
            change = EntityEquipmentSlot.HEAD;
            equip = true;
        } else if (head.getItem() == FlightContent.MAGIC_CHEF_HAT && chest.isEmpty() && item == FlightContent.COOK_BOOK) {
            change = EntityEquipmentSlot.CHEST;
            equip = true;
        } else if (head.getItem() == FlightContent.MAGIC_CHEF_HAT && chest.isEmpty() && item == Items.SHEARS) {
            change = EntityEquipmentSlot.HEAD;
            equip = false;
        } else if (chest.getItem() == FlightContent.COOK_BOOK && item == Items.BOOK) {
            change = EntityEquipmentSlot.CHEST;
            equip = false;
        } else {
            return;
        }
        if (!allay.world.isRemote) {
            if (equip) {
                ItemStack worn = held.copy();
                worn.setCount(1);
                allay.setItemStackToSlot(change, worn);
                allay.setDropChance(change, 2);
                held.shrink(player.isCreative() ? 0 : 1);
            } else {
                allay.entityDropItem(allay.getItemStackFromSlot(change), 0);
                allay.setItemStackToSlot(change, ItemStack.EMPTY);
                if (change == EntityEquipmentSlot.CHEST) {
                    allay.getEntityData().removeTag(DESTINATION);
                    allay.getNavigator().clearPath();
                }
            }
        }
        event.setCancellationResult(EnumActionResult.SUCCESS);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void track(EntityJoinWorldEvent event) {
        if (!event.getWorld().isRemote && event.getEntity() instanceof EntityAllay) {
            ALLAYS.put((EntityAllay) event.getEntity(), Boolean.TRUE);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote || event.world.getTotalWorldTime() % 10 != 0) {
            return;
        }
        for (EntityAllay allay : ALLAYS.keySet()) {
            if (allay.world == event.world && allay.isEntityAlive() && allay.isAddedToWorld() && !allay.isAIDisabled()
                && allay.getItemStackFromSlot(EntityEquipmentSlot.HEAD).getItem() == FlightContent.MAGIC_CHEF_HAT) {
                ItemStack book = allay.getItemStackFromSlot(EntityEquipmentSlot.CHEST);
                if (book.getItem() == FlightContent.COOK_BOOK) {
                    cook(allay, CookBook.contents(book));
                }
            }
        }
    }

    private static void cook(EntityAllay allay, ItemStackHandler book) {
        NBTTagCompound data = allay.getEntityData();
        ItemStack held = allay.getHeldItemMainhand();
        if (data.hasKey(DESTINATION)) {
            if (!held.isEmpty()) {
                deliver(allay, book, BlockPos.fromLong(data.getLong(DESTINATION)), data.getInteger(INPUT_SLOT), held);
                return;
            }
            data.removeTag(DESTINATION);
        }
        if (!held.isEmpty() || !hasSamples(book)) {
            return;
        }
        List<TileEntity> nearby = nearbyContainers(allay);
        for (TileEntity tile : nearby) {
            if (!(tile instanceof TileEntityCookingPot)) {
                continue;
            }
            ISidedInventory pot = (ISidedInventory) tile;
            int slot = nextSlot(pot, book);
            if (slot >= 0) {
                for (TileEntity source : nearby) {
                    if (source instanceof TileEntityBasket
                        && fetch(allay, source, book.getStackInSlot(slot), tile.getPos(), slot)) {
                        return;
                    }
                }
            }
        }
    }

    private static List<TileEntity> nearbyContainers(EntityAllay allay) {
        List<TileEntity> nearby = new ArrayList<>();
        BlockPos origin = allay.getPosition();
        for (int x = (origin.getX() - RANGE) >> 4; x <= (origin.getX() + RANGE) >> 4; x++) {
            for (int z = (origin.getZ() - RANGE) >> 4; z <= (origin.getZ() + RANGE) >> 4; z++) {
                Chunk chunk = allay.world.getChunkProvider().getLoadedChunk(x, z);
                if (chunk == null) {
                    continue;
                }
                for (TileEntity tile : chunk.getTileEntityMap().values()) {
                    if ((tile instanceof TileEntityCookingPot || tile instanceof TileEntityBasket)
                        && !tile.isInvalid() && origin.distanceSq(tile.getPos()) <= RANGE * RANGE) {
                        nearby.add(tile);
                    }
                }
            }
        }
        nearby.sort(Comparator.comparingDouble(tile -> origin.distanceSq(tile.getPos())));
        return nearby;
    }

    private static boolean hasSamples(ItemStackHandler book) {
        for (int slot = 0; slot < CookBook.SLOTS; slot++) {
            if (!book.getStackInSlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    static int nextSlot(ISidedInventory pot, ItemStackHandler book) {
        int openSlot = -1;
        int[] inputs = pot.getSlotsForFace(EnumFacing.UP);
        for (int slot = 0; slot < CookBook.SLOTS; slot++) {
            ItemStack recipe = book.getStackInSlot(slot);
            if (recipe.isEmpty()) {
                continue;
            }
            if (!allowsSlot(inputs, slot) || !pot.canInsertItem(slot, recipe, EnumFacing.UP)) {
                return -1;
            }
            ItemStack existing = pot.getStackInSlot(slot);
            if (existing.isEmpty()) {
                if (openSlot < 0) {
                    openSlot = slot;
                }
            } else if (!ItemHandlerHelper.canItemStacksStack(existing, recipe)) {
                return -1;
            }
        }
        return openSlot;
    }

    private static boolean allowsSlot(int[] inputs, int slot) {
        for (int input : inputs) {
            if (input == slot) {
                return true;
            }
        }
        return false;
    }

    private static boolean fetch(EntityAllay allay, TileEntity tile, ItemStack sample, BlockPos pot, int index) {
        IInventory basket = (IInventory) tile;
        for (int slot = 0; slot < basket.getSizeInventory(); slot++) {
            if (!ItemHandlerHelper.canItemStacksStack(sample, basket.getStackInSlot(slot))) {
                continue;
            }
            if (arrived(allay, tile.getPos())) {
                ItemStack ingredient = basket.decrStackSize(slot, 1);
                if (!ingredient.isEmpty()) {
                    allay.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, ingredient);
                    allay.getEntityData().setLong(DESTINATION, pot.toLong());
                    allay.getEntityData().setInteger(INPUT_SLOT, index);
                    basket.markDirty();
                }
            }
            return true;
        }
        return false;
    }

    private static void deliver(EntityAllay allay, ItemStackHandler book, BlockPos pos, int slot, ItemStack held) {
        World world = allay.world;
        if (!world.isBlockLoaded(pos)) {
            return;
        }
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof TileEntityCookingPot) || slot < 0 || slot >= CookBook.SLOTS
            || !ItemHandlerHelper.canItemStacksStack(book.getStackInSlot(slot), held)) {
            allay.getEntityData().removeTag(DESTINATION);
            return;
        }
        ISidedInventory pot = (ISidedInventory) tile;
        if (!allowsSlot(pot.getSlotsForFace(EnumFacing.UP), slot)
            || !pot.canInsertItem(slot, held, EnumFacing.UP) || !pot.getStackInSlot(slot).isEmpty()
            || !arrived(allay, pos)) {
            return;
        }
        pot.setInventorySlotContents(slot, held);
        pot.markDirty();
        allay.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, ItemStack.EMPTY);
        allay.getEntityData().removeTag(DESTINATION);
    }

    private static boolean arrived(EntityAllay allay, BlockPos pos) {
        if (allay.getDistanceSqToCenter(pos) <= 3.25) {
            allay.getNavigator().clearPath();
            return true;
        }
        allay.getNavigator().tryMoveToXYZ(pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 1.3);
        return false;
    }
}
