package com.xy177.delightoflightlegacy;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;

public final class IslandDisplayFrame extends EntityItemFrame implements IEntityAdditionalSpawnData {
    public IslandDisplayFrame(World world) {
        super(world);
    }

    @Override
    protected void updateFacingWithBoundingBox(EnumFacing facing) {
        if (facing.getAxis().isHorizontal()) {
            super.updateFacingWithBoundingBox(facing);
        } else {
            facingDirection = facing;
            rotationPitch = facing == EnumFacing.UP ? -90 : 90;
            prevRotationPitch = rotationPitch;
            updateBoundingBox();
        }
    }

    @Override
    protected void updateBoundingBox() {
        if (facingDirection == null || facingDirection.getAxis().isHorizontal()) {
            super.updateBoundingBox();
            return;
        }
        posX = hangingPosition.getX() + .5;
        posY = hangingPosition.getY() + .5 - facingDirection.getFrontOffsetY() * .46875;
        posZ = hangingPosition.getZ() + .5;
        setEntityBoundingBox(new AxisAlignedBB(posX - .1875, posY - .03125, posZ - .1875,
            posX + .1875, posY + .03125, posZ + .1875));
    }

    @Override
    public boolean onValidSurface() {
        if (facingDirection.getAxis().isHorizontal()) {
            return super.onValidSurface();
        }
        BlockPos support = hangingPosition.offset(facingDirection.getOpposite());
        return world.isSideSolid(support, facingDirection)
            && world.getCollisionBoxes(this, getEntityBoundingBox()).isEmpty();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setByte("DisplayFacing", (byte) facingDirection.getIndex());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        if (nbt.hasKey("DisplayFacing")) {
            updateFacingWithBoundingBox(EnumFacing.getFront(nbt.getByte("DisplayFacing")));
        }
    }

    @Override
    public void setLocationAndAngles(double x, double y, double z, float yaw, float pitch) {
        super.setLocationAndAngles(x, y, z, yaw, pitch);
        if (facingDirection != null) {
            hangingPosition = new BlockPos(x, y, z);
            updateFacingWithBoundingBox(facingDirection.getAxis().isHorizontal() ? EnumFacing.fromAngle(yaw) : facingDirection);
        }
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(hangingPosition.toLong());
        buffer.writeByte(facingDirection.getIndex());
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        hangingPosition = BlockPos.fromLong(buffer.readLong());
        updateFacingWithBoundingBox(EnumFacing.getFront(buffer.readUnsignedByte()));
    }
}
