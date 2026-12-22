package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityEarthspike;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class RenderEarthspikes extends RenderModel<EntityEarthspike> {
    private static final ResourceLocation TEXTURE_GRASS = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/earthspike/earthspike.png");
    private static final ResourceLocation TEXTURE_DIRT = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/earthspike/earthspike_dirt.png");
    private static final ResourceLocation TEXTURE_SAND = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/earthspike/earthspike_sand.png");
    private static final ResourceLocation TEXTURE_SANDSTONE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/earthspike/earthspike_sandstone.png");
    private static final ResourceLocation TEXTURE_STONE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/earthspike/earthspike_stone.png");

    public RenderEarthspikes(EntityRendererProvider.Context context) {
        super(context, new ModelEarthspikes(context.bakeLayer(AvatarModelLayers.EARTHSPIKES)), TEXTURE_STONE);
    }

    @Override
    protected void preRenderTransform(EntityEarthspike entity, float entityYaw, float partialTick, PoseStack poseStack) {
        float w = Math.max(0.05F, entity.getEntityWidth());
        float h = Math.max(0.05F, entity.getEntityHeight());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        poseStack.scale(w, h, w);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.5F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityEarthspike entity) {
        BlockPos below = entity.blockPosition().below();
        Block belowBlock = entity.level().getBlockState(below).getBlock();
        if (belowBlock == Blocks.GRASS_BLOCK) {
            return TEXTURE_GRASS;
        }
        if (belowBlock == Blocks.DIRT || belowBlock == Blocks.COARSE_DIRT || belowBlock == Blocks.PODZOL || belowBlock == Blocks.ROOTED_DIRT) {
            return TEXTURE_DIRT;
        }
        if (belowBlock == Blocks.SAND || belowBlock == Blocks.RED_SAND) {
            return TEXTURE_SAND;
        }
        if (belowBlock == Blocks.SANDSTONE || belowBlock == Blocks.RED_SANDSTONE) {
            return TEXTURE_SANDSTONE;
        }
        return TEXTURE_STONE;
    }

    @Override
    protected RenderType getRenderType(EntityEarthspike entity) {
        return RenderType.entityCutoutNoCull(getTextureLocation(entity));
    }
}
