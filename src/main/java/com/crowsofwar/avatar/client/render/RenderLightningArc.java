package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.ControlPoint;
import com.crowsofwar.avatar.entity.EntityLightningArc;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class RenderLightningArc extends RenderArc<EntityLightningArc> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/lightning-ribbon.png");

    public RenderLightningArc(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected float getRibbonWidth(EntityLightningArc entity) {
        return 0.14F * Math.max(0.6F, entity.getSizeMultiplier());
    }

    @Override
    protected int getRibbonColor(EntityLightningArc entity) {
        return 0xFFFFFFFF;
    }

    @Override
    public void render(EntityLightningArc entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        List<ControlPoint> points = entity.getControlPoints();
        if (points.size() < 2) {
            return;
        }
        poseStack.pushPose();
        double ox = Mth.lerp(partialTick, entity.xo, entity.getX());
        double oy = Mth.lerp(partialTick, entity.yo, entity.getY());
        double oz = Mth.lerp(partialTick, entity.zo, entity.getZ());

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        float coreWidth = getRibbonWidth(entity);
        float glowWidth = coreWidth * 2.1F;
        float turb = entity.getTurbulence() * 0.34F;
        int outerColor = 0xAA44CCFF;
        int coreColor = 0xFFFFFFFF;

        Vector3f prev = null;
        for (int i = 0; i < points.size(); i++) {
            ControlPoint cp = points.get(i);
            Vec3 pLast = cp.lastPosition();
            Vec3 pCurr = cp.position();
            float rx = (float) (Mth.lerp(partialTick, pLast.x, pCurr.x) - ox);
            float ry = (float) (Mth.lerp(partialTick, pLast.y, pCurr.y) - oy);
            float rz = (float) (Mth.lerp(partialTick, pLast.z, pCurr.z) - oz);

            float t = (i == 0 || i == points.size() - 1) ? 0.0F : 1.0F;
            float phase = entity.tickCount * 2.7F + i * 2.3F;
            float jx = t * (float) Math.sin(phase) * turb;
            float jy = t * (float) Math.cos(phase * 1.17F) * turb;
            float jz = t * (float) Math.sin(phase * 0.83F + 1.4F) * turb;
            Vector3f curr = new Vector3f(rx + jx, ry + jy, rz + jz);

            if (prev != null) {
                // Outer electric cyan glow
                RenderUtils.drawRibbonSegment(poseStack, consumer, prev, curr, glowWidth, LightTexture.FULL_BRIGHT, outerColor);
                // Bright white-blue core
                RenderUtils.drawRibbonSegment(poseStack, consumer, prev, curr, coreWidth, LightTexture.FULL_BRIGHT, coreColor);
            }
            prev = curr;
        }
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(EntityLightningArc entity) {
        return TEXTURE;
    }
}
