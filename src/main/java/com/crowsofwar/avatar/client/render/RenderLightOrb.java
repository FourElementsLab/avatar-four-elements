package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityLightOrb;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RenderLightOrb extends EntityRenderer<EntityLightOrb> {
    private static final ResourceLocation FILL_DEFAULT = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/sphere.png");
    private static final ResourceLocation HALO = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/spherehalo.png");

    public RenderLightOrb(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityLightOrb entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float radius = Math.max(0.35F, entity.getBbWidth() * 0.6F);
        poseStack.translate(0.0F, radius, 0.0F);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());

        VertexConsumer haloConsumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(HALO));
        RenderUtils.drawBillboardQuad(poseStack, haloConsumer, radius * 1.4F, LightTexture.FULL_BRIGHT, 0x88FFFFFF);

        VertexConsumer coreConsumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(FILL_DEFAULT));
        RenderUtils.drawBillboardQuad(poseStack, coreConsumer, radius, LightTexture.FULL_BRIGHT, 0xFFFFFFFF);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityLightOrb entity) {
        return FILL_DEFAULT;
    }
}
