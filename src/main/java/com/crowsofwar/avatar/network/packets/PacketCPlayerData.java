package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.network.DataTransmitters;
import com.crowsofwar.avatar.util.AvatarByteBufUtils;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.DataCategory;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketCPlayerData(
        UUID playerId,
        EnumSet<DataCategory> changed,
        byte[] encodedData
) implements CustomPacketPayload {

    public static final Type<PacketCPlayerData> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "c_player_data"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCPlayerData> STREAM_CODEC =
            StreamCodec.of(PacketCPlayerData::encode, PacketCPlayerData::decode);

    public static PacketCPlayerData of(UUID playerId, BendingData data, Collection<DataCategory> categories) {
        EnumSet<DataCategory> set = categories.isEmpty()
                ? EnumSet.noneOf(DataCategory.class)
                : EnumSet.copyOf(categories);
        FriendlyByteBuf temp = new FriendlyByteBuf(Unpooled.buffer());
        try {
            for (DataCategory category : set) {
                DataTransmitters.writeCategory(temp, category, data);
            }
            byte[] bytes = new byte[temp.readableBytes()];
            temp.readBytes(bytes);
            return new PacketCPlayerData(playerId, set, bytes);
        } finally {
            temp.release();
        }
    }

    public static PacketCPlayerData full(UUID playerId, BendingData data) {
        return of(playerId, data, Arrays.asList(DataCategory.values()));
    }

    public void applyTo(BendingData target) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(this.encodedData));
        try {
            for (DataCategory category : this.changed) {
                DataTransmitters.readCategory(buf, category, target);
            }
        } finally {
            buf.release();
        }
    }

    private static void encode(RegistryFriendlyByteBuf buf, PacketCPlayerData packet) {
        buf.writeUUID(packet.playerId);
        AvatarByteBufUtils.writeEnumSet(buf, packet.changed);
        buf.writeByteArray(packet.encodedData);
    }

    private static PacketCPlayerData decode(RegistryFriendlyByteBuf buf) {
        UUID playerId = buf.readUUID();
        EnumSet<DataCategory> changed = AvatarByteBufUtils.readEnumSet(buf, DataCategory.class);
        byte[] encoded = buf.readByteArray();
        return new PacketCPlayerData(playerId, changed, encoded);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
