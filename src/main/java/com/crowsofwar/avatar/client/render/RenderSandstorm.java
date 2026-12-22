package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntitySandstorm;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RenderSandstorm extends RenderModel<EntitySandstorm> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/sandstorm.png");

    public RenderSandstorm(EntityRendererProvider.Context context) {
        super(context, new ModelSandstorm(context.bakeLayer(AvatarModelLayers.SANDSTORM)), TEXTURE);
    }

    @Override
    protected void preRenderTransform(EntitySandstorm entity, float entityYaw, float partialTick, PoseStack poseStack) {
        float spin = (entity.tickCount + partialTick) * 18.0F;
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.5F, 0.0F);
    }

    @Override
    protected int getColor(EntitySandstorm entity) {
        return 0xDDFFFFFF;
    }
}
