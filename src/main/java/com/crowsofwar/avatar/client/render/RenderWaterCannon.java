package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.EntityWaterCannon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class RenderWaterCannon extends EntityRenderer<EntityWaterCannon> {
    private static final ResourceLocation WATER_TEXTURE = ResourceLocation.withDefaultNamespace("textures/block/water_still.png");
    private static final int WATER_FRAMES = 32;

    public RenderWaterCannon(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityWaterCannon entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float size = Math.max(0.55F, entity.getEntityWidth() * 0.8F);
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        float spin = (entity.tickCount + partialTick) * 18.0F;
        poseStack.translate(0.0F, size * 0.5F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin));
        poseStack.scale(0.85F, 0.85F, 1.8F);

        int frame = (entity.tickCount / 2) % WATER_FRAMES;
        float v0 = (float) frame / WATER_FRAMES;
        float v1 = (float) (frame + 1) / WATER_FRAMES;

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(WATER_TEXTURE));
        RenderUtils.drawTexturedCube(poseStack, consumer, size, 0.0F, 1.0F, v0, v1, packedLight, 0xCC3F76E4);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityWaterCannon entity) {
        return WATER_TEXTURE;
    }
}
