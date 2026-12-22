package com.crowsofwar.avatar.client.particles.newparticles;

import com.crowsofwar.avatar.client.particles.newparticles.renderlayers.RenderLayer;
import com.crowsofwar.avatar.client.particles.newparticles.renderlayers.RenderLayerAdditive;
import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.common.WorldCelestialEvents;
import net.minecraft.client.multiplayer.ClientLevel;

public class ParticleFire extends ParticleAvatar {
    public ParticleFire(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
        super(level, x, y, z, vx, vy, vz);
        boolean comet = WorldCelestialEvents.isClientSozinsComet();
        FireColor fireColor = FireKarmaHandler.getFireColorNear(level, x, y, z);

        this.lifetime = comet ? (22 + level.random.nextInt(12)) : (16 + level.random.nextInt(8));
        this.quadSize = comet ? 0.46F : 0.28F;

        switch (fireColor) {
            case BLUE -> {
                if (comet) {
                    setColour(0.60F, 0.95F, 1.0F);
                    setFadeColour(0.08F, 0.45F, 1.0F);
                } else {
                    setColour(0.32F, 0.84F, 1.0F);
                    setFadeColour(0.05F, 0.30F, 0.98F);
                }
            }
            case GOLDEN -> {
                if (comet) {
                    setColour(1.0F, 0.96F, 0.72F);
                    setFadeColour(1.0F, 0.78F, 0.18F);
                } else {
                    setColour(1.0F, 0.95F, 0.69F); // Warm white-yellow core (#FFF3B0)
                    setFadeColour(1.0F, 0.85F, 0.30F); // Warm bright gold (#FFD84D)
                }
            }
            default -> {
                if (comet) {
                    setColour(1.0F, 0.85F, 0.28F);
                    setFadeColour(1.0F, 0.22F, 0.04F);
                } else {
                    setColour(1.0F, 0.65F, 0.15F);
                    setFadeColour(0.9F, 0.15F, 0.05F);
                }
            }
        }
        this.gravity = -0.04F;
    }

    @Override
    public RenderLayer getAvatarRenderLayer() {
        return RenderLayerAdditive.INSTANCE;
    }
}
