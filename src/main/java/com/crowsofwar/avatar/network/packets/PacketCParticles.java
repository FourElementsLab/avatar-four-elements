package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketCParticles(
        ResourceLocation particleId,
        int minimum,
        int maximum,
        double x,
        double y,
        double z,
        double maxVelocityX,
        double maxVelocityY,
        double maxVelocityZ,
        boolean velIsMagnitude
) implements CustomPacketPayload {

    public static final Type<PacketCParticles> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "c_particles"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCParticles> STREAM_CODEC =
            StreamCodec.of(PacketCParticles::encode, PacketCParticles::decode);

    private static void encode(RegistryFriendlyByteBuf buf, PacketCParticles packet) {
        buf.writeResourceLocation(packet.particleId);
        buf.writeVarInt(packet.minimum);
        buf.writeVarInt(packet.maximum);
        buf.writeDouble(packet.x);
        buf.writeDouble(packet.y);
        buf.writeDouble(packet.z);
        buf.writeDouble(packet.maxVelocityX);
        buf.writeDouble(packet.maxVelocityY);
        buf.writeDouble(packet.maxVelocityZ);
        buf.writeBoolean(packet.velIsMagnitude);
    }

    private static PacketCParticles decode(RegistryFriendlyByteBuf buf) {
        return new PacketCParticles(
                buf.readResourceLocation(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readBoolean()
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
