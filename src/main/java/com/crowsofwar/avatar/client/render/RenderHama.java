package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.mob.EntityHama;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders Hama the Bloodbender with her Southern Water Tribe robe and silver hair skin.
 */
public class RenderHama extends HumanoidMobRenderer<EntityHama, PlayerModel<EntityHama>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/hama.png");

    public RenderHama(EntityRendererProvider.Context context) {
        super(context, new BenderHumanModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityHama entity) {
        return TEXTURE;
    }
}
