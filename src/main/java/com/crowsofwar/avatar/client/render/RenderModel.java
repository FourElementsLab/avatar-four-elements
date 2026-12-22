package com.crowsofwar.avatar.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

public abstract class RenderModel<T extends Entity> extends EntityRenderer<T> {
    protected final EntityModel<T> model;
    protected final ResourceLocation texture;

    protected RenderModel(EntityRendererProvider.Context context, EntityModel<T> model, ResourceLocation texture) {
        super(context);
        this.model = model;
        this.texture = texture;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return this.texture;
    }

    protected RenderType getRenderType(T entity) {
        return RenderType.entityTranslucent(getTextureLocation(entity));
    }

    protected void preRenderTransform(T entity, float entityYaw, float partialTick, PoseStack poseStack) {
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.5F, 0.0F);
    }

    protected int getColor(T entity) {
        return 0xFFFFFFFF;
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        preRenderTransform(entity, entityYaw, partialTick, poseStack);
        this.model.setupAnim(entity, 0.0F, 0.0F, entity.tickCount + partialTick, entityYaw, entity.getXRot());
        VertexConsumer consumer = buffer.getBuffer(getRenderType(entity));
        this.model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, getColor(entity));
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }
}
