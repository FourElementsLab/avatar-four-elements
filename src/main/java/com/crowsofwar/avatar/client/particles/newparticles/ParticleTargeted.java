package com.crowsofwar.avatar.client.particles.newparticles;

import com.crowsofwar.avatar.client.particles.newparticles.renderlayers.RenderLayer;
import com.crowsofwar.avatar.client.particles.newparticles.renderlayers.RenderLayerAdditive;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

public class ParticleTargeted extends ParticleAvatar {
    protected Vec3 targetPos;

    public ParticleTargeted(ClientLevel level, double x, double y, double z, Vec3 targetPos) {
        super(level, x, y, z);
        this.targetPos = targetPos != null ? targetPos : new Vec3(x, y, z);
    }

    public Vec3 getTargetPos() {
        return this.targetPos;
    }

    public void setTargetPos(Vec3 targetPos) {
        this.targetPos = targetPos;
    }

    @Override
    public RenderLayer getAvatarRenderLayer() {
        return RenderLayerAdditive.INSTANCE;
    }
}
