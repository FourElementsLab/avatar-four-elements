package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.AvatarByteBufUtils;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketCSyncAbilityProperties(Map<String, String> serializedProperties) implements CustomPacketPayload {

    public static final Type<PacketCSyncAbilityProperties> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "c_sync_ability_properties"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCSyncAbilityProperties> STREAM_CODEC =
            StreamCodec.of(PacketCSyncAbilityProperties::encode, PacketCSyncAbilityProperties::decode);

    private static void encode(RegistryFriendlyByteBuf buf, PacketCSyncAbilityProperties packet) {
        AvatarByteBufUtils.writeMap(buf, packet.serializedProperties, FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeUtf);
    }

    private static PacketCSyncAbilityProperties decode(RegistryFriendlyByteBuf buf) {
        return new PacketCSyncAbilityProperties(
                AvatarByteBufUtils.readMap(buf, FriendlyByteBuf::readUtf, FriendlyByteBuf::readUtf)
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
