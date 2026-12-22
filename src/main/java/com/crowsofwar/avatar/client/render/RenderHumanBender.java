package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.mob.EntityHumanBender;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class RenderHumanBender<T extends EntityHumanBender> extends HumanoidMobRenderer<T, PlayerModel<T>> {
    private final ResourceLocation[] locations;

    public RenderHumanBender(EntityRendererProvider.Context context, String texturePrefix, int variants) {
        this(context, texturePrefix, variants, false);
    }

    public RenderHumanBender(EntityRendererProvider.Context context, String texturePrefix, int variants, boolean slim) {
        super(context, new BenderHumanModel<>(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim), 0.5F);
        int count = Math.max(1, variants);
        this.locations = new ResourceLocation[count];
        for (int i = 0; i < count; i++) {
            this.locations[i] = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/" + texturePrefix + "_" + i + ".png");
        }
    }

    public RenderHumanBender(EntityRendererProvider.Context context, ResourceLocation exactTexture) {
        super(context, new BenderHumanModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.locations = new ResourceLocation[]{exactTexture};
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        int idx = Math.floorMod(entity.getSkin(), this.locations.length);
        return this.locations[idx];
    }
}
