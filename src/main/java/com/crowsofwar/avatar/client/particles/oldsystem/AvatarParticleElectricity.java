package com.crowsofwar.avatar.client.particles.oldsystem;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

public class AvatarParticleElectricity extends AvatarParticle {
    public AvatarParticleElectricity(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz, sprites, 8 + level.random.nextInt(5), 0.16F, true);
        this.rCol = 0.7F;
        this.gCol = 0.92F;
        this.bCol = 1.0F;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new AvatarParticleElectricity(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
