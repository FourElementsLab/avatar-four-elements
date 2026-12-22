package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityLightningSpear;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class RenderLightningSpear extends RenderModel<EntityLightningSpear> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/lightning_spear.png");

    public RenderLightningSpear(EntityRendererProvider.Context context) {
        super(context, new ModelLightningSpear(context.bakeLayer(AvatarModelLayers.LIGHTNING_SPEAR)), TEXTURE);
    }

    @Override
    protected RenderType getRenderType(EntityLightningSpear entity) {
        return RenderType.entityTranslucentEmissive(TEXTURE);
    }

    @Override
    public void render(EntityLightningSpear entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, buffer, LightTexture.FULL_BRIGHT);
    }

    @Override
    protected void preRenderTransform(EntityLightningSpear entity, float entityYaw, float partialTick, PoseStack poseStack) {
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        poseStack.translate(0.0F, entity.getBbHeight() * 0.5F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        float spin = (entity.tickCount + partialTick) * 18.0F;
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin));
    }
}
