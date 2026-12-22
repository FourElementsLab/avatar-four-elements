package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.mob.EntityAzula;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders Princess Azula with her Fire Nation royal battle armor skin (64x64 slim)
 * with all 3D second-layer overlays (hair, chest armor, shoulder pauldrons, cuffs, knee guards) enabled.
 */
public class RenderAzula extends HumanoidMobRenderer<EntityAzula, PlayerModel<EntityAzula>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/azula.png");

    public RenderAzula(EntityRendererProvider.Context context) {
        super(context, new BenderHumanModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5F);
    }

    @Override
    public void render(EntityAzula entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        PlayerModel<EntityAzula> m = this.getModel();
        m.hat.visible = true;
        m.jacket.visible = true;
        m.leftSleeve.visible = true;
        m.rightSleeve.visible = true;
        m.leftPants.visible = true;
        m.rightPants.visible = true;
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityAzula entity) {
        return TEXTURE;
    }
}
