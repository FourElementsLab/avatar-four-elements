package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.AvatarByteBufUtils;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketCMeditate(UUID playerId, boolean meditating) implements CustomPacketPayload {
    public static final Type<PacketCMeditate> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "c_meditate"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCMeditate> STREAM_CODEC =
            StreamCodec.composite(
                    AvatarByteBufUtils.UUID_CODEC, PacketCMeditate::playerId,
                    ByteBufCodecs.BOOL, PacketCMeditate::meditating,
                    PacketCMeditate::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
