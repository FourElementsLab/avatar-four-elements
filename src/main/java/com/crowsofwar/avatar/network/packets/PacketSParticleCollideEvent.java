package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.AvatarByteBufUtils;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public record PacketSParticleCollideEvent(
        UUID entityId,
        UUID spawnerId,
        UUID bendingId,
        String abilityName,
        Vec3 velocity
) implements CustomPacketPayload {

    public static final Type<PacketSParticleCollideEvent> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "s_particle_collide_event"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSParticleCollideEvent> STREAM_CODEC =
            StreamCodec.composite(
                    AvatarByteBufUtils.UUID_CODEC, PacketSParticleCollideEvent::entityId,
                    AvatarByteBufUtils.UUID_CODEC, PacketSParticleCollideEvent::spawnerId,
                    AvatarByteBufUtils.UUID_CODEC, PacketSParticleCollideEvent::bendingId,
                    AvatarByteBufUtils.ABILITY_NAME_CODEC, PacketSParticleCollideEvent::abilityName,
                    AvatarByteBufUtils.VEC3_CODEC, PacketSParticleCollideEvent::velocity,
                    PacketSParticleCollideEvent::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
