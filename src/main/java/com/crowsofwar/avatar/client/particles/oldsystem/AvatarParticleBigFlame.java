package com.crowsofwar.avatar.client.particles.oldsystem;

import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.common.WorldCelestialEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

public class AvatarParticleBigFlame extends AvatarParticle {
    public AvatarParticleBigFlame(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz, sprites, 22 + level.random.nextInt(10), 0.32F, true);
        this.gravity = -0.05F;
        applyFireStyle(level, x, y, z);
    }

    private void applyFireStyle(ClientLevel level, double x, double y, double z) {
        boolean comet = WorldCelestialEvents.isClientSozinsComet();
        if (comet) {
            this.quadSize *= 1.60F;
            this.lifetime = (int) (this.lifetime * 1.35F);
        }
        FireColor color = FireKarmaHandler.getFireColorNear(level, x, y, z);
        if (color == FireColor.BLUE) {
            this.setColor(comet ? 0.45F : 0.25F, comet ? 0.90F : 0.78F, 1.0F);
        } else if (color == FireColor.GOLDEN) {
            this.setColor(1.0F, comet ? 0.92F : 0.85F, comet ? 0.55F : 0.30F);
        }
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new AvatarParticleBigFlame(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
