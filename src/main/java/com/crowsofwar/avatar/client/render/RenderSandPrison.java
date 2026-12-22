package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntitySandPrison;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RenderSandPrison extends RenderModel<EntitySandPrison> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/sand-prison.png");

    public RenderSandPrison(EntityRendererProvider.Context context) {
        super(context, new ModelSandPrison(context.bakeLayer(AvatarModelLayers.SAND_PRISON)), TEXTURE);
    }

    @Override
    protected void preRenderTransform(EntitySandPrison entity, float entityYaw, float partialTick, PoseStack poseStack) {
        // Rise smoothly out of the floor over the first 6 ticks
        float rise = Math.min(1.0F, (entity.tickCount + partialTick) / 6.0F);
        poseStack.translate(0.0F, -(1.0F - rise) * 1.15F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        poseStack.scale(-1.6F, -1.6F, 1.6F);
        // ModelSandPrison base slabs sit near y = +0.06 in model space (NOT +1.5),
        // so translating by -0.06 anchors the base cleanly on the floor instead of the target's head.
        poseStack.translate(0.0F, -0.06F, 0.0F);
    }

    @Override
    protected RenderType getRenderType(EntitySandPrison entity) {
        return RenderType.entityCutoutNoCull(getTextureLocation(entity));
    }
}
