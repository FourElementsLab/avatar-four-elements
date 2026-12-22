package com.crowsofwar.avatar.network.packets.glider;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketCClientGliding(boolean isGliding) implements CustomPacketPayload {

    public static final Type<PacketCClientGliding> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "c_client_gliding"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCClientGliding> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, PacketCClientGliding::isGliding,
                    PacketCClientGliding::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
