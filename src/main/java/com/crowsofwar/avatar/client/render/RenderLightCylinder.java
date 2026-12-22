package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityLightCylinder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

public class RenderLightCylinder extends EntityRenderer<EntityLightCylinder> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/sphere.png");

    public RenderLightCylinder(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityLightCylinder entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        float width = Math.max(0.4F, entity.getBbWidth() * 0.5F);
        float height = Math.max(1.5F, entity.getBbHeight());
        RenderUtils.drawRibbonSegment(poseStack, consumer, new Vector3f(0, 0, 0), new Vector3f(0, height, 0), width, LightTexture.FULL_BRIGHT, 0xAAFFFFFF);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityLightCylinder entity) {
        return TEXTURE;
    }
}
