package com.crowsofwar.avatar.client.particles.oldsystem;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

public class AvatarParticleRestore extends AvatarParticle {
    public AvatarParticleRestore(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz, sprites, 20 + level.random.nextInt(10), 0.22F, true);
        this.rCol = 0.45F;
        this.gCol = 0.95F;
        this.bCol = 0.55F;
        this.gravity = -0.03F;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new AvatarParticleRestore(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
