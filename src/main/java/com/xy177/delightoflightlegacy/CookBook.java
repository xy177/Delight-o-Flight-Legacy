package com.xy177.delightoflightlegacy;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

final class CookBook extends Item {
    static final int SLOTS = 6;

    CookBook() {
        setMaxStackSize(1);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (hand != EnumHand.MAIN_HAND || player.isSneaking()) {
            return new ActionResult<>(EnumActionResult.PASS, stack);
        }
        if (!world.isRemote) {
            player.openGui(DelightoFlightLegacy.INSTANCE, 0, world, player.inventory.currentItem, 0, 0);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    static ItemStackHandler contents(ItemStack book) {
        ItemStackHandler slots = new ItemStackHandler(SLOTS);
        NBTTagCompound tag = book.getTagCompound();
        if (tag != null) {
            slots.deserializeNBT(tag.getCompoundTag("Items"));
        }
        return slots;
    }

    static final class BookContainer extends Container {
        private static final int PLAYER_SLOTS = 36;
        private final ItemStackHandler recipe;
        private final ItemStack book;
        private final int hotbarSlot;

        BookContainer(InventoryPlayer playerInventory, int hotbarSlot) {
            this.hotbarSlot = hotbarSlot;
            book = playerInventory.getStackInSlot(hotbarSlot);
            recipe = contents(book);
            for (int row = 0; row < 3; row++) {
                for (int column = 0; column < 9; column++) {
                    addSlotToContainer(new Slot(playerInventory, 9 + row * 9 + column, 8 + column * 18, 84 + row * 18));
                }
            }
            for (int column = 0; column < 9; column++) {
                addSlotToContainer(new Slot(playerInventory, column, 8 + column * 18, 142) {
                    @Override
                    public boolean canTakeStack(EntityPlayer player) {
                        return getSlotIndex() != BookContainer.this.hotbarSlot;
                    }
                });
            }
            for (int slot = 0; slot < SLOTS; slot++) {
                addSlotToContainer(new SlotItemHandler(recipe, slot, 62 + slot % 3 * 18, 27 + slot / 3 * 18) {
                    @Override
                    public boolean canTakeStack(EntityPlayer player) {
                        return false;
                    }

                    @Override
                    public boolean isItemValid(ItemStack stack) {
                        return false;
                    }
                });
            }
        }

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return player.inventory.getStackInSlot(hotbarSlot) == book && book.getItem() == FlightContent.COOK_BOOK;
        }

        @Override
        public ItemStack slotClick(int slot, int button, ClickType type, EntityPlayer player) {
            if (slot == 27 + hotbarSlot || type == ClickType.SWAP && button == hotbarSlot) {
                return ItemStack.EMPTY;
            }
            if (slot >= PLAYER_SLOTS && slot < PLAYER_SLOTS + SLOTS) {
                if (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE) {
                    ItemStack cursor = type == ClickType.PICKUP ? player.inventory.getItemStack() : ItemStack.EMPTY;
                    setSample(slot - PLAYER_SLOTS, cursor);
                }
                return ItemStack.EMPTY;
            }
            return super.slotClick(slot, button, type, player);
        }

        @Override
        public ItemStack transferStackInSlot(EntityPlayer player, int slot) {
            if (slot >= 0 && slot < PLAYER_SLOTS && slot != 27 + hotbarSlot) {
                ItemStack input = inventorySlots.get(slot).getStack();
                if (!input.isEmpty()) {
                    for (int index = 0; index < SLOTS; index++) {
                        if (recipe.getStackInSlot(index).isEmpty()) {
                            setSample(index, input);
                            break;
                        }
                    }
                }
            }
            return ItemStack.EMPTY;
        }

        private void setSample(int slot, ItemStack input) {
            ItemStack sample = input.copy();
            if (!sample.isEmpty()) {
                sample.setCount(1);
            }
            recipe.setStackInSlot(slot, sample);
        }

        @Override
        public void onContainerClosed(EntityPlayer player) {
            super.onContainerClosed(player);
            if (!player.world.isRemote) {
                if (!book.hasTagCompound()) {
                    book.setTagCompound(new NBTTagCompound());
                }
                book.getTagCompound().setTag("Items", recipe.serializeNBT());
            }
        }
    }

    static final class GuiHandler implements IGuiHandler {
        @Override
        public Object getServerGuiElement(int id, EntityPlayer player, World world, int slot, int y, int z) {
            return id == 0 ? new BookContainer(player.inventory, slot) : null;
        }

        @Override
        public Object getClientGuiElement(int id, EntityPlayer player, World world, int slot, int y, int z) {
            return id == 0 ? new BookScreen(new BookContainer(player.inventory, slot)) : null;
        }
    }

    @SideOnly(Side.CLIENT)
    private static final class BookScreen extends GuiContainer {
        private static final ResourceLocation TEXTURE = DelightoFlightLegacy.id("textures/gui/cook_book.png");

        BookScreen(BookContainer container) {
            super(container);
            ySize = 166;
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            drawDefaultBackground();
            super.drawScreen(mouseX, mouseY, partialTicks);
            renderHoveredToolTip(mouseX, mouseY);
        }

        @Override
        protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
            mc.getTextureManager().bindTexture(TEXTURE);
            drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
        }

        @Override
        protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
            fontRenderer.drawString(net.minecraft.client.resources.I18n.format("delighto_flight.container.cook_book"),
                8, 6, 0x404040);
        }
    }
}
