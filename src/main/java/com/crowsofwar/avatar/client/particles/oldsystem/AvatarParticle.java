package com.crowsofwar.avatar.client.particles.oldsystem;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

public abstract class AvatarParticle extends TextureSheetParticle {
    protected final SpriteSet sprites;
    protected final boolean emissive;

    protected AvatarParticle(
            ClientLevel level,
            double x, double y, double z,
            double vx, double vy, double vz,
            SpriteSet sprites,
            int lifetime,
            float quadSize,
            boolean emissive
    ) {
        super(level, x, y, z, vx, vy, vz);
        this.sprites = sprites;
        this.emissive = emissive;
        this.lifetime = Math.max(1, lifetime);
        this.quadSize = quadSize;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.removed) {
            this.setSpriteFromAge(this.sprites);
            this.alpha = Math.max(0.0F, 1.0F - (float) this.age / this.lifetime);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return this.emissive ? 0xF000F0 : super.getLightColor(partialTick);
    }
}
