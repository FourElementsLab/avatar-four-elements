package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.mob.EntityCombustionMan;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders EntityCombustionMan (Sparky Sparky Boom Man) with his tall, imposing physique
 * and canonical third-eye forehead tattoo + prosthetic right arm/leg skin.
 */
public class RenderCombustionMan extends HumanoidMobRenderer<EntityCombustionMan, PlayerModel<EntityCombustionMan>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/combustion_man.png");

    public RenderCombustionMan(EntityRendererProvider.Context context) {
        super(context, new BenderHumanModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.55F);
    }

    @Override
    protected void scale(EntityCombustionMan entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.12F, 1.14F, 1.12F);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityCombustionMan entity) {
        return TEXTURE;
    }
}
