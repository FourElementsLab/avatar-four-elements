package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.AvatarByteBufUtils;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketSUnlockBending(UUID bendingId) implements CustomPacketPayload {

    public static final Type<PacketSUnlockBending> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "s_unlock_bending"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSUnlockBending> STREAM_CODEC =
            StreamCodec.composite(
                    AvatarByteBufUtils.UUID_CODEC, PacketSUnlockBending::bendingId,
                    PacketSUnlockBending::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
