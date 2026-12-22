package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketSSetActiveBending(UUID bendingId) implements CustomPacketPayload {
    public static final Type<PacketSSetActiveBending> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "set_active_bending"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSSetActiveBending> STREAM_CODEC =
            StreamCodec.composite(
                    UUIDUtil.STREAM_CODEC, PacketSSetActiveBending::bendingId,
                    PacketSSetActiveBending::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
