package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.EntityWallSegment;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

public class RenderWallSegment extends EntityRenderer<EntityWallSegment> {
    private final BlockRenderDispatcher blockRenderer;

    public RenderWallSegment(EntityRendererProvider.Context context) {
        super(context);
        this.blockRenderer = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(EntityWallSegment entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        int height = entity.getSegmentHeight();
        int offset = entity.getBlocksOffset();
        for (int i = 0; i < height; i++) {
            BlockState state = entity.getBlock(i);
            if (state == null || state.isAir() || state.getRenderShape() == RenderShape.INVISIBLE) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(-0.5F, (float) (i + offset), -0.5F);
            this.blockRenderer.renderSingleBlock(state, poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityWallSegment entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
