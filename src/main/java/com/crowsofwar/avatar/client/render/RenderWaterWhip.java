package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.EntityWaterWhip;
import com.crowsofwar.avatar.util.AvatarPlayerTick;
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
 * Renders EntityWaterWhip as a continuous 3D square-section volumetric water tube
 * (instead of flat crossed planes), tapering smoothly from the bender's hand to a foaming crest tip.
 */
public class RenderWaterWhip extends EntityRenderer<EntityWaterWhip> {
    private static final ResourceLocation WATER_TEXTURE = ResourceLocation.withDefaultNamespace("textures/block/water_still.png");
    private static final int WATER_FRAMES = 32;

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
        float masteryScale = Mth.clamp(AvatarPlayerTick.getMasteryVisualScale(owner), 0.90F, 1.35F);

        int frame = (entity.tickCount / 2) % WATER_FRAMES;
        float v0 = (float) frame / WATER_FRAMES;
        float v1 = (float) (frame + 1) / WATER_FRAMES;

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(WATER_TEXTURE));
        int segments = swinging ? 14 : 10;
        Vector3f[] pts = new Vector3f[segments + 1];
        float[] widths = new float[segments + 1];
        int[] colors = new int[segments + 1];

        for (int i = 0; i <= segments; i++) {
            float s = (float) i / segments;
            Vec3 worldPt = swinging
                    ? entity.sampleWhipPoint(handPos, progress, s)
                    : entity.sampleIdlePoint(handPos, idleTime, s);
            Vec3 rel = worldPt.subtract(entityPos);
            pts[i] = new Vector3f((float) rel.x, (float) rel.y, (float) rel.z);
            float baseWidth = swinging
                    ? Mth.lerp(s, 0.165F, 0.055F)
                    : Mth.lerp(s, 0.105F, 0.042F);
            widths[i] = baseWidth * masteryScale;
            colors[i] = (s > 0.78F) ? 0xE6C6F4FF : 0xD83B8CFF;
        }

        poseStack.pushPose();
        float uScroll = -idleTime * 0.08F;
        RenderUtils.drawBoxChain(
                poseStack,
                consumer,
                pts,
                widths,
                colors,
                uScroll,
                0.65F,
                v0,
                v1,
                packedLight,
                true
        );

        // Foaming water crest cube at the whip tip
        Vector3f tip = pts[segments];
        poseStack.translate(tip.x, tip.y, tip.z);
        RenderUtils.drawTexturedCube(poseStack, consumer, (swinging ? 0.17F : 0.10F) * masteryScale, 0.0F, 1.0F, v0, v1, packedLight, 0xF0E6FAFF);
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
        return WATER_TEXTURE;
    }
}
