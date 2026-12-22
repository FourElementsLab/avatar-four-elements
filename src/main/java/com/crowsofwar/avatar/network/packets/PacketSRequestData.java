package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.AvatarByteBufUtils;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public record PacketSRequestData(UUID askedPlayer) implements CustomPacketPayload {

    public static final Type<PacketSRequestData> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "s_request_data"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSRequestData> STREAM_CODEC =
            StreamCodec.composite(
                    AvatarByteBufUtils.UUID_CODEC, PacketSRequestData::askedPlayer,
                    PacketSRequestData::new
            );

    public PacketSRequestData(Player player) {
        this(player.getUUID());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
