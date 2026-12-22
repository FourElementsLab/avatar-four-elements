package com.crowsofwar.avatar.client.render.iceprison;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.client.render.AvatarModelLayers;
import com.crowsofwar.avatar.entity.EntityIcePrison;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class RenderIcePrison extends EntityRenderer<EntityIcePrison> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/ice-prison.png");
    private final EntityModel<EntityIcePrison>[] models;

    @SuppressWarnings("unchecked")
    public RenderIcePrison(EntityRendererProvider.Context context) {
        super(context);
        this.models = new EntityModel[]{
                new ModelIcePrison1(context.bakeLayer(AvatarModelLayers.ICE_PRISON_1)),
                new ModelIcePrison2(context.bakeLayer(AvatarModelLayers.ICE_PRISON_2)),
                new ModelIcePrison3(context.bakeLayer(AvatarModelLayers.ICE_PRISON_3)),
                new ModelIcePrison4(context.bakeLayer(AvatarModelLayers.ICE_PRISON_4))
        };
    }

    @Override
    public void render(EntityIcePrison entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        // Smoothly rise up from the floor over the first 6 ticks so the ice encases the target from the ground up
        float rise = Math.min(1.0F, (entity.tickCount + partialTick) / 6.0F);
        poseStack.translate(0.0F, -(1.0F - rise) * 1.75F, 0.0F);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.5F, 0.0F);

        float maxTime = Math.max(1.0F, entity.getMaxImprisonedTime());
        float ratio = 1.0F - Math.max(0.0F, Math.min(1.0F, entity.getImprisonedTime() / maxTime));
        int stage = Math.max(0, Math.min(this.models.length - 1, (int) (ratio * this.models.length)));
        EntityModel<EntityIcePrison> model = this.models[stage];
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, 0xCCFFFFFF);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityIcePrison entity) {
        return TEXTURE;
    }
}
