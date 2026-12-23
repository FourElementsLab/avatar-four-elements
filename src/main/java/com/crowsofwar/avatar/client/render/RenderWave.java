package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityWave;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RenderWave extends RenderModel<EntityWave> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/wave.png");

    public RenderWave(EntityRendererProvider.Context context) {
        super(context, new ModelWave(context.bakeLayer(AvatarModelLayers.WAVE)), TEXTURE);
    }

    @Override
    protected void preRenderTransform(EntityWave entity, float entityYaw, float partialTick, PoseStack poseStack) {
        super.preRenderTransform(entity, entityYaw, partialTick, poseStack);
        float scale = Math.max(0.75F, entity.getBbWidth() * 0.5F);
        poseStack.scale(scale, scale, scale);
    }

    @Override
    protected int getColor(EntityWave entity) {
        return 0xCCFFFFFF;
    }
}
