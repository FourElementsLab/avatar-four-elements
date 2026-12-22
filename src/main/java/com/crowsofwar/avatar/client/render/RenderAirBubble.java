package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityAirBubble;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Clean Vanilla-styled Air Bubble renderer:
 * - Slightly blocky, faceted Minecraft wind dome (5 stacks x 8 slices).
 * - Crisp, less transparent white-silver wind texture without inner discs.
 * - Stays anchored visually on the physical body during Spirit Projection.
 */
public class RenderAirBubble extends EntityRenderer<EntityAirBubble> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/air-bubble.png");

    public RenderAirBubble(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityAirBubble entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        LivingEntity owner = entity.getOwner();
        boolean attachedToOwner = owner != null && entity.distanceToSqr(owner) <= 4.0;

        Minecraft mc = Minecraft.getInstance();
        boolean isFirstPersonInside = attachedToOwner
                && mc.player == owner
                && mc.options.getCameraType().isFirstPerson();

        if (isFirstPersonInside) {
            return;
        }

        poseStack.pushPose();

        float centerY = 0.95F;
        if (attachedToOwner && owner != null) {
            double ex = Mth.lerp(partialTick, entity.xo, entity.getX());
            double ey = Mth.lerp(partialTick, entity.yo, entity.getY());
            double ez = Mth.lerp(partialTick, entity.zo, entity.getZ());
            double ox = Mth.lerp(partialTick, owner.xo, owner.getX());
            double oy = Mth.lerp(partialTick, owner.yo, owner.getY());
            double oz = Mth.lerp(partialTick, owner.zo, owner.getZ());
            poseStack.translate(ox - ex, oy - ey, oz - ez);
            centerY = owner.getBbHeight() * 0.52F;
        }

        float time = entity.tickCount + partialTick;
        float radius = Mth.clamp(entity.getShieldSize() * 0.68F, 1.25F, 2.35F);
        float pulse = 1.0F + 0.015F * Mth.sin(time * 0.22F);

        poseStack.translate(0.0F, centerY, 0.0F);
        poseStack.scale(pulse, pulse, pulse);

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentCull(TEXTURE));

        // Single slightly-blocky faceted Minecraft wind dome (5 stacks x 8 slices, no inner discs)
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 3.6F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.08F) * 4.0F));
        RenderUtils.drawTexturedSphere(poseStack, consumer, radius, 5, 8, packedLight, 0xF4FFFFFF, false);
        poseStack.popPose();

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityAirBubble entity) {
        return TEXTURE;
    }
}
