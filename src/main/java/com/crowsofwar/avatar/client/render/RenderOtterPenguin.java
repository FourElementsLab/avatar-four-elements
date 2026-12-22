package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.mob.EntityOtterPenguin;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class RenderOtterPenguin extends MobRenderer<EntityOtterPenguin, ModelOtterPenguin> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/otterpenguin.png");

    public RenderOtterPenguin(EntityRendererProvider.Context context) {
        super(context, new ModelOtterPenguin(context.bakeLayer(AvatarModelLayers.OTTER_PENGUIN)), 0.45F);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityOtterPenguin entity) {
        return TEXTURE;
    }
}
