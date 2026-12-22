package com.crowsofwar.avatar.client.particle;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ClientParticleSpawner implements ParticleSpawner {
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
        if (level == null || particle == null) {
            return;
        }
        RandomSource random = level.getRandom();
        int min = Math.max(0, minimum);
        int max = Math.max(min, maximum);
        int count = min == max ? min : min + random.nextInt(max - min + 1);
        for (int i = 0; i < count; i++) {
            double vx = velIsMagnitude ? (random.nextDouble() * 2.0 - 1.0) * maxVelocity.x : maxVelocity.x;
            double vy = velIsMagnitude ? (random.nextDouble() * 2.0 - 1.0) * maxVelocity.y : maxVelocity.y;
            double vz = velIsMagnitude ? (random.nextDouble() * 2.0 - 1.0) * maxVelocity.z : maxVelocity.z;
            level.addParticle(particle, pos.x, pos.y, pos.z, vx, vy, vz);
        }
    }
}
