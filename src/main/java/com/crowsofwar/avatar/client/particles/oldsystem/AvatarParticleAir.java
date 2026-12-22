package com.crowsofwar.avatar.client.particles.oldsystem;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

public class AvatarParticleAir extends AvatarParticle {
    public AvatarParticleAir(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz, sprites, 16 + level.random.nextInt(8), 0.2F, false);
        this.rCol = 0.92F;
        this.gCol = 0.96F;
        this.bCol = 1.0F;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new AvatarParticleAir(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
