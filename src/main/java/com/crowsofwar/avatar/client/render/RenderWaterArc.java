package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.EntityWaterArc;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RenderWaterArc extends RenderArc<EntityWaterArc> {
    private static final ResourceLocation WATER_TEXTURE = ResourceLocation.withDefaultNamespace("textures/block/water_overlay.png");

    public RenderWaterArc(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected float getRibbonWidth(EntityWaterArc entity) {
        return 0.28F;
    }

    @Override
    protected int getRibbonColor(EntityWaterArc entity) {
        return 0xBB3F76E4;
    }

    @Override
    protected boolean isFullBright() {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(EntityWaterArc entity) {
        return WATER_TEXTURE;
    }
}
