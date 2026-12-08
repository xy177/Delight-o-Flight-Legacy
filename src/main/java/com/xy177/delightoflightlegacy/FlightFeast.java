package com.xy177.delightoflightlegacy;

import com.wdcftgg.farmersdelightlegacy.common.block.BlockFeast;
import com.wdcftgg.farmersdelightlegacy.common.tile.TileEntityFeast;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import java.util.List;
import java.util.function.Supplier;

final class FlightFeast extends BlockFeast {
    private final float height;
    private final String serving;
    private final Supplier<ItemStack> partialDrop;

    FlightFeast(String serving, String container, float height) {
        this(serving, container, height, null);
    }

    FlightFeast(String serving, String container, float height, Supplier<ItemStack> partialDrop) {
        super(4, serving, container, true);
        this.height = height;
        this.serving = serving;
        this.partialDrop = partialDrop;
    }

    @Override
    protected ItemStack getServingStackForServings(int servings) {
        return FlightContent.stack(serving);
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, TileEntity tile, ItemStack tool) {
        if (partialDrop != null && tile instanceof TileEntityFeast) {
            state = state.withProperty(getServingsProperty(), clampServings(((TileEntityFeast) tile).getServings()));
        }
        super.harvestBlock(world, player, pos, state, tile, tool);
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        if (partialDrop == null || getActualState(state, world, pos).getValue(getServingsProperty()) == getMaxServings()) {
            super.getDrops(drops, world, pos, state, fortune);
            return;
        }
        ItemStack drop = partialDrop.get();
        if (!drop.isEmpty()) {
            drops.add(drop);
        }
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        int servings = getActualState(state, world, pos).getValue(getServingsProperty());
        return new AxisAlignedBB(.125, 0, .125, .875, servings == 0 && requiredContainerId == null ? .125 : height, .875);
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB box,
                                      List<AxisAlignedBB> collisions, Entity entity, boolean actual) {
        addCollisionBoxToList(pos, box, collisions, getBoundingBox(state, world, pos));
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start, Vec3d end) {
        return rayTrace(pos, start, end, getBoundingBox(state, world, pos));
    }
}
