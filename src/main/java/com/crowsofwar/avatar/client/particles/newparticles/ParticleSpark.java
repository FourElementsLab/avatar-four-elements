package com.crowsofwar.avatar.client.particles.newparticles;

import com.crowsofwar.avatar.client.particles.newparticles.renderlayers.RenderLayer;
import com.crowsofwar.avatar.client.particles.newparticles.renderlayers.RenderLayerAdditive;
import net.minecraft.client.multiplayer.ClientLevel;

public class ParticleSpark extends ParticleAvatar {
    public ParticleSpark(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
        super(level, x, y, z, vx, vy, vz);
        this.lifetime = 10;
        this.quadSize = 0.14F;
        setColour(1.0F, 0.9F, 0.4F);
        setFadeColour(1.0F, 0.4F, 0.1F);
    }

    @Override
    public RenderLayer getAvatarRenderLayer() {
        return RenderLayerAdditive.INSTANCE;
    }
}
