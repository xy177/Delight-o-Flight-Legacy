package com.xy177.delightoflightlegacy;

import java.util.function.Supplier;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;

class FlightFood extends ItemFood {
    private final Item container;
    private final boolean drink;
    private final int useTime;
    private final Supplier<PotionEffect[]> effects;

    FlightFood(int hunger, float saturation, Item container, boolean drink, int useTime, Supplier<PotionEffect[]> effects) {
        super(hunger, saturation, false);
        this.container = container;
        this.drink = drink;
        this.useTime = useTime;
        this.effects = effects;
        if (container != null) {
            setContainerItem(container);
            if (container != Items.STICK) {
                setMaxStackSize(16);
            }
        }
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return drink ? EnumAction.DRINK : EnumAction.EAT;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return useTime;
    }

    @Override
    protected void onFoodEaten(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            return;
        }
        for (PotionEffect effect : effects.get()) {
            player.addPotionEffect(effect);
        }
        ResourceLocation name = getRegistryName();
        if (name != null && "stardrop".equals(name.getResourcePath())) {
            FlightCombat.eatStardrop(player);
        }
        if (name != null && "moonshade_nectar".equals(name.getResourcePath())) {
            player.removePotionEffect(net.minecraft.init.MobEffects.POISON);
        }
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase user) {
        ItemStack remaining = super.onItemUseFinish(stack, world, user);
        if (container == null || !(user instanceof EntityPlayer) || ((EntityPlayer) user).isCreative()) {
            return remaining;
        }
        ItemStack returned = new ItemStack(container);
        if (remaining.isEmpty()) {
            return returned;
        }
        if (!world.isRemote) {
            ItemHandlerHelper.giveItemToPlayer((EntityPlayer) user, returned);
        }
        return remaining;
    }
}
