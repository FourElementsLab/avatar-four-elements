package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.AvatarByteBufUtils;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketCPowerRating(Map<UUID, Double> powerRatings) implements CustomPacketPayload {

    public static final Type<PacketCPowerRating> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "c_power_rating"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCPowerRating> STREAM_CODEC =
            StreamCodec.of(PacketCPowerRating::encode, PacketCPowerRating::decode);

    private static void encode(RegistryFriendlyByteBuf buf, PacketCPowerRating packet) {
        AvatarByteBufUtils.writeMap(buf, packet.powerRatings, (b, id) -> b.writeUUID(id), FriendlyByteBuf::writeDouble);
    }

    private static PacketCPowerRating decode(RegistryFriendlyByteBuf buf) {
        return new PacketCPowerRating(
                AvatarByteBufUtils.readMap(buf, b -> b.readUUID(), FriendlyByteBuf::readDouble)
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
