package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

public class RenderNothing<T extends Entity> extends EntityRenderer<T> {
    private static final ResourceLocation EMPTY = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/white.png");

    public RenderNothing(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // Intentionally renders nothing (particles/effects handle visuals)
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return EMPTY;
    }
}
