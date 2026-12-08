package com.xy177.delightoflightlegacy;

import net.minecraft.block.BlockBed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBed;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

@Mod.EventBusSubscriber(modid = DelightoFlightLegacy.ID)
final class CloudSilkBed extends BlockBed {
    @Override
    public boolean isBed(IBlockState state, IBlockAccess world, BlockPos pos, Entity player) {
        return true;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new CloudBedTile();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new CloudBedTile();
    }

    @Override
    public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
        return FlightContent.stack("cloud_silk_bed");
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        if (state.getValue(PART) == EnumPartType.HEAD) {
            drops.add(FlightContent.stack("cloud_silk_bed"));
        }
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, TileEntity tile, ItemStack tool) {
        dropBlockAsItem(world, pos, state, 0);
    }

    @SubscribeEvent
    public static void wake(PlayerWakeUpEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (!player.world.isRemote && player.bedLocation != null &&
            player.world.getBlockState(player.bedLocation).getBlock() == FlightContent.SILK_BED) {
            Potion comfort = ForgeRegistries.POTIONS.getValue(new ResourceLocation("farmersdelight", "comfort"));
            Potion nourishment = FlightFoods.nourishment();
            if (comfort != null && player.isPotionActive(comfort)) {
                player.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 6000));
            }
            if (nourishment != null && player.isPotionActive(nourishment)) {
                player.addPotionEffect(new PotionEffect(MobEffects.HASTE, 6000));
            }
        }
    }

    public static final class CloudBedTile extends TileEntityBed {
    }

    static final class BedItem extends ItemBlock {
        BedItem() {
            super(FlightContent.SILK_BED);
            setMaxStackSize(1);
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return "item.delighto_flight.cloud_silk_bed";
        }

        @Override
        public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos clicked, EnumHand hand,
                                          EnumFacing face, float x, float y, float z) {
            if (face != EnumFacing.UP) {
                return EnumActionResult.FAIL;
            }
            BlockPos foot = world.getBlockState(clicked).getBlock().isReplaceable(world, clicked) ? clicked : clicked.up();
            EnumFacing direction = player.getHorizontalFacing();
            BlockPos head = foot.offset(direction);
            ItemStack stack = player.getHeldItem(hand);
            if (!player.canPlayerEdit(foot, face, stack) || !player.canPlayerEdit(head, face, stack)
                || !world.getBlockState(foot).getBlock().isReplaceable(world, foot)
                || !world.getBlockState(head).getBlock().isReplaceable(world, head)
                || !world.getBlockState(foot.down()).isSideSolid(world, foot.down(), EnumFacing.UP)
                || !world.getBlockState(head.down()).isSideSolid(world, head.down(), EnumFacing.UP)) {
                return EnumActionResult.FAIL;
            }
            if (!world.isRemote) {
                IBlockState bed = block.getDefaultState().withProperty(FACING, direction);
                world.setBlockState(foot, bed.withProperty(PART, EnumPartType.FOOT), 10);
                world.setBlockState(head, bed.withProperty(PART, EnumPartType.HEAD), 10);
                world.notifyNeighborsRespectDebug(foot, block, false);
                world.notifyNeighborsRespectDebug(head, block, false);
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
            }
            return EnumActionResult.SUCCESS;
        }
    }
}
