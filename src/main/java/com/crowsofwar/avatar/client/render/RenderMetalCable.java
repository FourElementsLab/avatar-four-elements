package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityMetalCable;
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

public class RenderMetalCable extends EntityRenderer<EntityMetalCable> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/metal_cable.png");

    public RenderMetalCable(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityMetalCable entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        int color = entity.isBindMode() ? 0xFFDDEEFF : 0xFFB8C4CC;

        // Cable head
        RenderUtils.drawTexturedCube(poseStack, consumer, 0.20F, packedLight, color);

        // Taut cable line anchored precisely to the bender's hand in both 1st and 3rd person
        LivingEntity owner = entity.getOwner();
        if (owner != null) {
            Vec3 handPos = getHandWorldPosition(owner, partialTick);
            Vec3 entityPos = entity.getPosition(partialTick).add(0.0, entity.getBbHeight() * 0.5, 0.0);
            Vec3 rel = handPos.subtract(entityPos);
            RenderUtils.drawRibbonSegment(
                    poseStack,
                    consumer,
                    new Vector3f(0.0F, 0.0F, 0.0F),
                    new Vector3f((float) rel.x, (float) rel.y, (float) rel.z),
                    0.055F,
                    packedLight,
                    color
            );
        }
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static Vec3 getHandWorldPosition(LivingEntity owner, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        int armSign = owner.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;

        if (owner == mc.player && mc.options.getCameraType().isFirstPerson()) {
            Vec3 eyePos = owner.getEyePosition(partialTick);
            Vec3 look = owner.getViewVector(partialTick).normalize();
            Vec3 worldUp = new Vec3(0.0, 1.0, 0.0);
            Vec3 right = look.cross(worldUp);
            if (right.lengthSqr() < 1.0E-4) {
                right = new Vec3(1.0, 0.0, 0.0);
            } else {
                right = right.normalize();
            }
            Vec3 up = right.cross(look).normalize();
            return eyePos
                    .add(look.scale(0.42))
                    .add(right.scale(0.30 * armSign))
                    .add(up.scale(-0.22));
        }

        // Third-person or remote player / mob hand offset based on interpolated body yaw
        float bodyYawRad = Mth.lerp(partialTick, owner.yBodyRotO, owner.yBodyRot) * Mth.DEG_TO_RAD;
        double sin = Mth.sin(bodyYawRad);
        double cos = Mth.cos(bodyYawRad);
        double sideOffset = 0.36 * armSign;
        double forwardOffset = 0.28;
        Vec3 basePos = owner.getPosition(partialTick);
        double handX = basePos.x - cos * sideOffset - sin * forwardOffset;
        double handY = basePos.y + owner.getBbHeight() * (owner.isCrouching() ? 0.48 : 0.60);
        double handZ = basePos.z - sin * sideOffset + cos * forwardOffset;
        return new Vec3(handX, handY, handZ);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityMetalCable entity) {
        return TEXTURE;
    }
}
