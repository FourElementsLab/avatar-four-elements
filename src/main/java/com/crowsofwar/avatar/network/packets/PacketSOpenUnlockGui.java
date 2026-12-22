package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketSOpenUnlockGui() implements CustomPacketPayload {

    public static final PacketSOpenUnlockGui INSTANCE = new PacketSOpenUnlockGui();

    public static final Type<PacketSOpenUnlockGui> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "s_open_unlock_gui"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSOpenUnlockGui> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
