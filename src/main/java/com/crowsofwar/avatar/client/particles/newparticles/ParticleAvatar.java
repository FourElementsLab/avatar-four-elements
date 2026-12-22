package com.crowsofwar.avatar.client.particles.newparticles;

import com.crowsofwar.avatar.client.particles.newparticles.behaviour.ParticleBehaviour;
import com.crowsofwar.avatar.client.particles.newparticles.renderlayers.RenderLayer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class ParticleAvatar extends Particle {
    protected float quadSize = 0.25F;
    protected float initialR = 1.0F;
    protected float initialG = 1.0F;
    protected float initialB = 1.0F;
    protected float fadeR = 1.0F;
    protected float fadeG = 1.0F;
    protected float fadeB = 1.0F;
    protected boolean shaded = false;
    protected float spinSpeed = 0.0F;
    @Nullable
    protected ParticleBehaviour<ParticleAvatar> behaviour;

    public ParticleAvatar(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
        this.lifetime = 20;
    }

    public ParticleAvatar(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
        super(level, x, y, z, vx, vy, vz);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.lifetime = 20;
    }

    public void setColour(float r, float g, float b) {
        this.rCol = this.initialR = r;
        this.gCol = this.initialG = g;
        this.bCol = this.initialB = b;
    }

    public void setFadeColour(float r, float g, float b) {
        this.fadeR = r;
        this.fadeG = g;
        this.fadeB = b;
    }

    public void setScale(float scale) {
        this.quadSize = scale;
    }

    public void setSpinSpeed(float spinSpeed) {
        this.spinSpeed = spinSpeed;
    }

    public void setBehaviour(@Nullable ParticleBehaviour<ParticleAvatar> behaviour) {
        this.behaviour = behaviour;
    }

    public RenderLayer getAvatarRenderLayer() {
        return RenderLayer.TRANSLUCENT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return getAvatarRenderLayer();
    }

    @Override
    public void tick() {
        super.tick();
        this.oRoll = this.roll;
        this.roll += this.spinSpeed;
        float progress = Math.min(1.0F, (float) this.age / Math.max(1, this.lifetime));
        this.rCol = Mth.lerp(progress, this.initialR, this.fadeR);
        this.gCol = Mth.lerp(progress, this.initialG, this.fadeG);
        this.bCol = Mth.lerp(progress, this.initialB, this.fadeB);
        this.alpha = Math.max(0.0F, 1.0F - progress);
        if (this.behaviour != null) {
            this.behaviour.onUpdate(this);
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        Vec3 camPos = camera.getPosition();
        float x = (float) (Mth.lerp(partialTick, this.xo, this.x) - camPos.x());
        float y = (float) (Mth.lerp(partialTick, this.yo, this.y) - camPos.y());
        float z = (float) (Mth.lerp(partialTick, this.zo, this.z) - camPos.z());

        Quaternionf rot = new Quaternionf(camera.rotation());
        if (this.roll != 0.0F) {
            rot.rotateZ(Mth.lerp(partialTick, this.oRoll, this.roll));
        }

        Vector3f[] corners = {
                new Vector3f(-1.0F, -1.0F, 0.0F),
                new Vector3f(-1.0F, 1.0F, 0.0F),
                new Vector3f(1.0F, 1.0F, 0.0F),
                new Vector3f(1.0F, -1.0F, 0.0F)
        };
        for (Vector3f c : corners) {
            c.rotate(rot).mul(this.quadSize).add(x, y, z);
        }

        int light = this.shaded ? this.getLightColor(partialTick) : 0xF000F0;
        buffer.addVertex(corners[0].x, corners[0].y, corners[0].z).setUv(1.0F, 1.0F).setColor(this.rCol, this.gCol, this.bCol, this.alpha).setLight(light);
        buffer.addVertex(corners[1].x, corners[1].y, corners[1].z).setUv(1.0F, 0.0F).setColor(this.rCol, this.gCol, this.bCol, this.alpha).setLight(light);
        buffer.addVertex(corners[2].x, corners[2].y, corners[2].z).setUv(0.0F, 0.0F).setColor(this.rCol, this.gCol, this.bCol, this.alpha).setLight(light);
        buffer.addVertex(corners[3].x, corners[3].y, corners[3].z).setUv(0.0F, 1.0F).setColor(this.rCol, this.gCol, this.bCol, this.alpha).setLight(light);
    }
}
