package com.xy177.delightoflightlegacy;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class FlightNetwork {
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(DelightoFlightLegacy.ID);

    static void init() {
        CHANNEL.registerMessage((StarMessage message, net.minecraftforge.fml.common.network.simpleimpl.MessageContext context) -> {
            FlightClient.star(message.charged, message.animation);
            return null;
        }, StarMessage.class, 0, Side.CLIENT);
    }

    static void star(EntityPlayer player, boolean charged, boolean animation) {
        if (player instanceof EntityPlayerMP) {
            CHANNEL.sendTo(new StarMessage(charged, animation), (EntityPlayerMP) player);
        }
    }

    public static final class StarMessage implements IMessage {
        boolean charged;
        boolean animation;

        public StarMessage() {
        }

        StarMessage(boolean charged, boolean animation) {
            this.charged = charged;
            this.animation = animation;
        }

        @Override
        public void fromBytes(ByteBuf bytes) {
            charged = bytes.readBoolean();
            animation = bytes.readBoolean();
        }

        @Override
        public void toBytes(ByteBuf bytes) {
            bytes.writeBoolean(charged);
            bytes.writeBoolean(animation);
        }
    }

    private FlightNetwork() {
    }
}
