package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.blocks.tiles.TempBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class RenderTempBlock implements BlockEntityRenderer<TempBlockEntity> {
    private static final ResourceLocation LAVA_STILL_SPRITE = ResourceLocation.withDefaultNamespace("block/lava_still");
    private final BlockRenderDispatcher blockRenderer;

    public RenderTempBlock(BlockEntityRendererProvider.Context context) {
        this.blockRenderer = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(TempBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState renderState = blockEntity.getRenderBlock();
        if (renderState == null || renderState.isAir()) {
            return;
        }
        poseStack.pushPose();
        if (renderState.is(Blocks.LAVA)) {
            renderLavaCube(poseStack, bufferSource);
        } else {
            int light = (renderState.is(Blocks.MAGMA_BLOCK) || renderState.is(Blocks.SOUL_FIRE)) ? LightTexture.FULL_BRIGHT : packedLight;
            this.blockRenderer.renderSingleBlock(renderState, poseStack, bufferSource, light, packedOverlay);
        }
        poseStack.popPose();
    }

    private static void renderLavaCube(PoseStack poseStack, MultiBufferSource bufferSource) {
        TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(LAVA_STILL_SPRITE);
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entitySolid(InventoryMenu.BLOCK_ATLAS));
        PoseStack.Pose pose = poseStack.last();
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();
        int light = LightTexture.FULL_BRIGHT;

        // Top
        quad(vc, pose, 0, 0.94F, 0, 0, 0.94F, 1, 1, 0.94F, 1, 1, 0.94F, 0, u0, v0, u1, v1, 0, 1, 0, light);
        // Bottom
        quad(vc, pose, 0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 0, 1, u0, v0, u1, v1, 0, -1, 0, light);
        // North
        quad(vc, pose, 1, 0.94F, 0, 1, 0, 0, 0, 0, 0, 0, 0.94F, 0, u0, v0, u1, v1, 0, 0, -1, light);
        // South
        quad(vc, pose, 0, 0.94F, 1, 0, 0, 1, 1, 0, 1, 1, 0.94F, 1, u0, v0, u1, v1, 0, 0, 1, light);
        // West
        quad(vc, pose, 0, 0.94F, 0, 0, 0, 0, 0, 0, 1, 0, 0.94F, 1, u0, v0, u1, v1, -1, 0, 0, light);
        // East
        quad(vc, pose, 1, 0.94F, 1, 1, 0, 1, 1, 0, 0, 1, 0.94F, 0, u0, v0, u1, v1, 1, 0, 0, light);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1,
                             float nx, float ny, float nz, int light) {
        vc.addVertex(pose, x0, y0, z0).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x1, y1, z1).setColor(255, 255, 255, 255).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x2, y2, z2).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x3, y3, z3).setColor(255, 255, 255, 255).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
