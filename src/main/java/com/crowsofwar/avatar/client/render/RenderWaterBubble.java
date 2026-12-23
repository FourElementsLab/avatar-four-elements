package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.EntityWaterBubble;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RenderWaterBubble extends EntityRenderer<EntityWaterBubble> {
    private static final ResourceLocation WATER_TEXTURE = ResourceLocation.withDefaultNamespace("textures/block/water_still.png");
    private static final int WATER_FRAMES = 32;

    public RenderWaterBubble(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityWaterBubble entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float size = Math.max(0.8F, entity.getBbWidth());
        poseStack.translate(0.0F, size * 0.5F, 0.0F);
        float spin = (entity.tickCount + partialTick) * 6.0F;
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));

        int frame = (entity.tickCount / 2) % WATER_FRAMES;
        float v0 = (float) frame / WATER_FRAMES;
        float v1 = (float) (frame + 1) / WATER_FRAMES;

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(WATER_TEXTURE));
        RenderUtils.drawTexturedCube(poseStack, consumer, size, 0.0F, 1.0F, v0, v1, packedLight, 0xAA3F76E4);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityWaterBubble entity) {
        return WATER_TEXTURE;
    }
}
