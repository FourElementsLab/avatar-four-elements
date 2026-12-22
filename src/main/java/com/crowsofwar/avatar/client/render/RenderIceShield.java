package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityIceShield;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RenderIceShield extends RenderModel<EntityIceShield> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/ice-shield.png");

    public RenderIceShield(EntityRendererProvider.Context context) {
        super(context, new ModelIceShield(context.bakeLayer(AvatarModelLayers.ICE_SHIELD)), TEXTURE);
    }

    @Override
    protected int getColor(EntityIceShield entity) {
        return 0xBBFFFFFF;
    }
}
