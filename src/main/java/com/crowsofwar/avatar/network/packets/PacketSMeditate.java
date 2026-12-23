package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketSMeditate(boolean meditating) implements CustomPacketPayload {
    public static final Type<PacketSMeditate> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "s_meditate"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSMeditate> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, PacketSMeditate::meditating,
                    PacketSMeditate::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
