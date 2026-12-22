package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityShockwave;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RenderShockwave extends EntityRenderer<EntityShockwave> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/spherehalo.png");

    public RenderShockwave(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityShockwave entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float radius = Math.max(1.0F, entity.getBbWidth() * 0.5F + (entity.tickCount + partialTick) * 0.25F);
        poseStack.translate(0.0F, 0.1F, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        RenderUtils.drawBillboardQuad(poseStack, consumer, radius, LightTexture.FULL_BRIGHT, 0xAAFFFFFF);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityShockwave entity) {
        return TEXTURE;
    }
}
