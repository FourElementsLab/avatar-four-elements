package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityIceShard;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class RenderIceShard extends RenderModel<EntityIceShard> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/ice-shard.png");

    public RenderIceShard(EntityRendererProvider.Context context) {
        super(context, new ModelIceShard(context.bakeLayer(AvatarModelLayers.ICE_SHARD)), TEXTURE);
    }

    @Override
    protected void preRenderTransform(EntityIceShard entity, float entityYaw, float partialTick, PoseStack poseStack) {
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(-entityYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
    }
}
