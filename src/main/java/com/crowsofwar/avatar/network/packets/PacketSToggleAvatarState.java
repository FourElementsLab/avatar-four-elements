package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketSToggleAvatarState() implements CustomPacketPayload {
    public static final PacketSToggleAvatarState INSTANCE = new PacketSToggleAvatarState();

    public static final Type<PacketSToggleAvatarState> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "s_toggle_avatar_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSToggleAvatarState> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
