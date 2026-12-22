package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.AvatarByteBufUtils;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketSUseScroll(String abilityName) implements CustomPacketPayload {

    public static final Type<PacketSUseScroll> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "s_use_scroll"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSUseScroll> STREAM_CODEC =
            StreamCodec.composite(
                    AvatarByteBufUtils.ABILITY_NAME_CODEC, PacketSUseScroll::abilityName,
                    PacketSUseScroll::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
