package com.crowsofwar.avatar.client.particle;

import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class NetworkParticleSpawner implements ParticleSpawner {
    @Override
    public void spawnParticles(
            Level level,
            ParticleOptions particle,
            int minimum,
            int maximum,
            Vec3 pos,
            Vec3 maxVelocity,
            boolean velIsMagnitude
    ) {
        if (!(level instanceof ServerLevel serverLevel) || particle == null) {
            return;
        }
        ResourceLocation id = BuiltInRegistries.PARTICLE_TYPE.getKey(particle.getType());
        if (id == null) {
            return;
        }
        PacketCParticles packet = new PacketCParticles(
                id,
                minimum,
                maximum,
                pos.x, pos.y, pos.z,
                maxVelocity.x, maxVelocity.y, maxVelocity.z,
                velIsMagnitude
        );
        AvatarNetwork.sendToAllNear(serverLevel, pos.x, pos.y, pos.z, 64.0, packet);
    }
}
