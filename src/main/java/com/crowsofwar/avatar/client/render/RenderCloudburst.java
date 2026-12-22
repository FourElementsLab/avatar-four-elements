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

/**
 * Classic Avatar Mod 2 double-cube Cloudburst renderer upgraded to crisp opaque white-and-grey pixel art:
 * two nested counter-rotating solid cubes (zero sphere, zero transparency).
 */
public class RenderCloudburst extends EntityRenderer<EntityCloudBall> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/cloudburst.png");

    public RenderCloudburst(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityCloudBall entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float baseSize = Math.max(0.62F, entity.getSize() * 0.62F);
        float spin = (entity.tickCount + partialTick) * 16.0F;
        VertexConsumer consumer = buffer.getBuffer(RenderType.entitySolid(TEXTURE));

        // Outer rotating white cube
        poseStack.pushPose();
        poseStack.translate(0.0F, baseSize * 0.55F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.mulPose(Axis.XP.rotationDegrees(spin * 0.65F));
        RenderUtils.drawTexturedCube(poseStack, consumer, baseSize, packedLight, 0xFFFFFFFF);
        poseStack.popPose();

        // Inner counter-rotating grey cube offset slightly diagonally
        poseStack.pushPose();
        poseStack.translate(0.0F, baseSize * 0.55F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-spin * 1.35F + 45.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin * 0.90F + 35.0F));
        RenderUtils.drawTexturedCube(poseStack, consumer, baseSize * 0.82F, packedLight, 0xFFCBCBCB);
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityCloudBall entity) {
        return TEXTURE;
    }
}
