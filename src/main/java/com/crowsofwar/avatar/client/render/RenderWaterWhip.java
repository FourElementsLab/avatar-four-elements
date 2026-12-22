package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityWaterWhip;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Renders EntityWaterWhip both as a gently undulating coiled water ribbon in the bender's hand
 * while ready, and as a full-range 14-segment sweeping 3D water whip during each lash.
 */
public class RenderWaterWhip extends EntityRenderer<EntityWaterWhip> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/water_whip.png");

    public RenderWaterWhip(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityWaterWhip entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        LivingEntity owner = entity.getOwner();
        if (owner == null) {
            return;
        }

        Vec3 entityPos = entity.getPosition(partialTick);
        Vec3 handPos = getHandWorldPosition(owner, partialTick);

        boolean swinging = entity.isSwinging();
        int duration = Math.max(1, entity.getWhipDuration());
        float progress = swinging
                ? Mth.clamp((entity.getSwingTick() - 1 + partialTick) / duration, 0.0F, 1.0F)
                : 0.0F;
        float idleTime = entity.tickCount + partialTick;

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        int segments = swinging ? 14 : 10;
        Vec3[] pts = new Vec3[segments + 1];
        for (int i = 0; i <= segments; i++) {
            float s = (float) i / segments;
            Vec3 worldPt = swinging
                    ? entity.sampleWhipPoint(handPos, progress, s)
                    : entity.sampleIdlePoint(handPos, idleTime, s);
            pts[i] = worldPt.subtract(entityPos);
        }

        poseStack.pushPose();
        for (int i = 0; i < segments; i++) {
            float s = (float) i / segments;
            float width = swinging
                    ? Mth.lerp(s, 0.21F, 0.065F)
                    : Mth.lerp(s, 0.13F, 0.045F);
            int color = (s > 0.78F) ? 0xEEB8F0FF : 0xDC3C98FF;
            RenderUtils.drawRibbonSegment(
                    poseStack,
                    consumer,
                    new Vector3f((float) pts[i].x, (float) pts[i].y, (float) pts[i].z),
                    new Vector3f((float) pts[i + 1].x, (float) pts[i + 1].y, (float) pts[i + 1].z),
                    width,
                    packedLight,
                    color
            );
        }

        // Foaming water crest at the whip tip
        Vec3 tip = pts[segments];
        poseStack.translate(tip.x, tip.y, tip.z);
        RenderUtils.drawTexturedCube(poseStack, consumer, swinging ? 0.16F : 0.09F, packedLight, 0xF0E6FAFF);
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    public static Vec3 getHandWorldPosition(LivingEntity owner, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        int armSign = owner.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;

        if (owner == mc.player && mc.options.getCameraType().isFirstPerson()) {
            Vec3 eyePos = owner.getEyePosition(partialTick);
            Vec3 look = owner.getViewVector(partialTick).normalize();
            Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
            if (right.lengthSqr() < 1.0E-4) {
                right = new Vec3(1.0, 0.0, 0.0);
            } else {
                right = right.normalize();
            }
            Vec3 up = right.cross(look).normalize();
            return eyePos
                    .add(look.scale(0.45))
                    .add(right.scale(0.32 * armSign))
                    .add(up.scale(-0.24));
        }

        float bodyYawRad = Mth.lerp(partialTick, owner.yBodyRotO, owner.yBodyRot) * Mth.DEG_TO_RAD;
        double sin = Mth.sin(bodyYawRad);
        double cos = Mth.cos(bodyYawRad);
        double sideOffset = 0.36 * armSign;
        double forwardOffset = 0.30;
        Vec3 basePos = owner.getPosition(partialTick);
        return new Vec3(
                basePos.x - cos * sideOffset - sin * forwardOffset,
                basePos.y + owner.getBbHeight() * (owner.isCrouching() ? 0.48 : 0.62),
                basePos.z - sin * sideOffset + cos * forwardOffset
        );
    }

    @Override
    public ResourceLocation getTextureLocation(EntityWaterWhip entity) {
        return TEXTURE;
    }
}
