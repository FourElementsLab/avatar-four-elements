package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityAirblade;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class RenderAirBlade extends RenderModel<EntityAirblade> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/air-blade.png");

    public RenderAirBlade(EntityRendererProvider.Context context) {
        super(context, new ModelAirBlade(context.bakeLayer(AvatarModelLayers.AIR_BLADE)), TEXTURE);
    }

    @Override
    protected void preRenderTransform(EntityAirblade entity, float entityYaw, float partialTick, PoseStack poseStack) {
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        poseStack.translate(0.0F, 0.35F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
        poseStack.translate(0.0F, -10.0F / 16.0F, 0.0F);
    }
}
