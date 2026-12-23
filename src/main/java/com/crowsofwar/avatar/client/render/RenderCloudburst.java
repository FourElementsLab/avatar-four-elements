package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityCloudBall;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RenderCloudburst extends EntityRenderer<EntityCloudBall> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/air-bubble.png");

    public RenderCloudburst(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityCloudBall entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float size = Math.max(0.65F, entity.getSize() * 0.65F);
        float spin = (entity.tickCount + partialTick) * 12.0F;
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));

        poseStack.pushPose();
        poseStack.translate(0.0F, size * 0.5F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.mulPose(Axis.XP.rotationDegrees(spin * 0.6F));
        RenderUtils.drawTexturedCube(poseStack, consumer, size, packedLight, 0xDDFFFFFF);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.0F, size * 0.5F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-spin * 1.4F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin * 0.8F));
        RenderUtils.drawTexturedCube(poseStack, consumer, size * 0.6F, packedLight, 0xEEFFFFFF);
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityCloudBall entity) {
        return TEXTURE;
    }
}
