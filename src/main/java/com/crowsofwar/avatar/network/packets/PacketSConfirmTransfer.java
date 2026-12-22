package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketSConfirmTransfer() implements CustomPacketPayload {

    public static final PacketSConfirmTransfer INSTANCE = new PacketSConfirmTransfer();

    public static final Type<PacketSConfirmTransfer> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "s_confirm_transfer"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSConfirmTransfer> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
