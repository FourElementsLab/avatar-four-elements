package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.client.render.ostrich.ModelOstrichHorse;
import com.crowsofwar.avatar.client.render.ostrich.ModelOstrichHorseChain;
import com.crowsofwar.avatar.client.render.ostrich.ModelOstrichHorsePlate;
import com.crowsofwar.avatar.client.render.ostrich.ModelOstrichHorseWild;
import com.crowsofwar.avatar.client.render.ostrich.ModelOstrichHorseWoven;
import com.crowsofwar.avatar.entity.mob.EntityOstrichHorse;
import com.crowsofwar.avatar.item.OstrichEquipmentTier;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class RenderOstrichHorse extends MobRenderer<EntityOstrichHorse, ModelOstrichHorse> {
    private static final ResourceLocation TEXTURE_WILD = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/ostrich_wild.png");
    private static final ResourceLocation TEXTURE_WOVEN = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/ostrich_woven.png");
    private static final ResourceLocation TEXTURE_CHAIN = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/ostrich_chain.png");
    private static final ResourceLocation TEXTURE_PLATE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/ostrich_plate.png");

    private final ModelOstrichHorseWild modelWild;
    private final ModelOstrichHorseWoven modelWoven;
    private final ModelOstrichHorseChain modelChain;
    private final ModelOstrichHorsePlate modelPlate;

    public RenderOstrichHorse(EntityRendererProvider.Context context) {
        super(context, new ModelOstrichHorseWild(context.bakeLayer(AvatarModelLayers.OSTRICH_HORSE_WILD)), 0.7F);
        this.modelWild = (ModelOstrichHorseWild) this.model;
        this.modelWoven = new ModelOstrichHorseWoven(context.bakeLayer(AvatarModelLayers.OSTRICH_HORSE_WOVEN));
        this.modelChain = new ModelOstrichHorseChain(context.bakeLayer(AvatarModelLayers.OSTRICH_HORSE_CHAIN));
        this.modelPlate = new ModelOstrichHorsePlate(context.bakeLayer(AvatarModelLayers.OSTRICH_HORSE_PLATE));
    }

    @Override
    public void render(EntityOstrichHorse entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        OstrichEquipmentTier tier = entity.getEquipment();
        if (tier != null) {
            this.model = switch (tier) {
                case WOVEN -> this.modelWoven;
                case CHAIN -> this.modelChain;
                case PLATE -> this.modelPlate;
            };
        } else if (entity.isSaddled()) {
            this.model = this.modelWoven;
        } else {
            this.model = this.modelWild;
        }
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityOstrichHorse entity) {
        OstrichEquipmentTier tier = entity.getEquipment();
        if (tier != null) {
            return switch (tier) {
                case WOVEN -> TEXTURE_WOVEN;
                case CHAIN -> TEXTURE_CHAIN;
                case PLATE -> TEXTURE_PLATE;
            };
        }
        return entity.isSaddled() ? TEXTURE_WOVEN : TEXTURE_WILD;
    }
}
