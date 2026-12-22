package com.crowsofwar.avatar.client.particle;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public interface ParticleSpawner {
    void spawnParticles(
            Level level,
            ParticleOptions particle,
            int minimum,
            int maximum,
            Vec3 pos,
            Vec3 maxVelocity,
            boolean velIsMagnitude
    );

    default void spawnParticles(Level level, ParticleOptions particle, int minimum, int maximum, Vec3 pos, Vec3 maxVelocity) {
        spawnParticles(level, particle, minimum, maximum, pos, maxVelocity, true);
    }

    default void spawnOneParticle(Level level, ParticleOptions particle, Vec3 pos, Vec3 velocity) {
        spawnParticles(level, particle, 1, 1, pos, velocity, false);
    }
}
