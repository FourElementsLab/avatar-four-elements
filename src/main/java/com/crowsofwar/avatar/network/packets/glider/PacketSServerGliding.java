package com.crowsofwar.avatar.network.packets.glider;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketSServerGliding(byte glidingState) implements CustomPacketPayload {

    public static final Type<PacketSServerGliding> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "s_server_gliding"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSServerGliding> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BYTE, PacketSServerGliding::glidingState,
                    PacketSServerGliding::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
