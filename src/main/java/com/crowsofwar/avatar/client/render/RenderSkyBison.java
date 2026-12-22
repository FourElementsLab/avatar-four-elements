package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import com.crowsofwar.avatar.item.BisonArmorTier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class RenderSkyBison extends MobRenderer<EntitySkyBison, ModelFlyingBison> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/flyingbison.png");
    private static final ResourceLocation SADDLE_TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/flyingbison_saddle.png");
    private static final ResourceLocation ARMOR_WOVEN = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/bison_armor_woven.png");
    private static final ResourceLocation ARMOR_CHAIN = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/bison_armor_chain.png");
    private static final ResourceLocation ARMOR_WROUGHT = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/bison_armor_wrought.png");
    private static final ResourceLocation ARMOR_LEGENDARY = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/mob/bison_armor_legendary.png");

    public RenderSkyBison(EntityRendererProvider.Context context) {
        super(context, new ModelFlyingBison(context.bakeLayer(AvatarModelLayers.FLYING_BISON)), 1.6F);
        ModelFlyingBison armorModel = new ModelFlyingBison(context.bakeLayer(AvatarModelLayers.BISON_ARMOR));
        ModelBisonSaddle saddleModel = new ModelBisonSaddle(context.bakeLayer(AvatarModelLayers.BISON_SADDLE));

        // 1. Form-fitting Sky Bison armor layer (animates in lockstep with ModelFlyingBison)
        this.addLayer(new RenderLayer<>(this) {
            @Override
            public void render(
                    PoseStack poseStack,
                    MultiBufferSource buffer,
                    int packedLight,
                    EntitySkyBison entity,
                    float limbSwing,
                    float limbSwingAmount,
                    float partialTick,
                    float ageInTicks,
                    float netHeadYaw,
                    float headPitch
            ) {
                BisonArmorTier tier = entity.getArmorTier();
                if (tier != null) {
                    this.getParentModel().copyPropertiesTo(armorModel);
                    armorModel.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
                    VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(getArmorTexture(tier)));
                    armorModel.renderToBuffer(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
                }
            }
        });

        // 2. Saddle layer (exact 128x64 UV map)
        this.addLayer(new RenderLayer<>(this) {
            @Override
            public void render(
                    PoseStack poseStack,
                    MultiBufferSource buffer,
                    int packedLight,
                    EntitySkyBison entity,
                    float limbSwing,
                    float limbSwingAmount,
                    float partialTick,
                    float ageInTicks,
                    float netHeadYaw,
                    float headPitch
            ) {
                if (entity.getSaddleTier() != null) {
                    VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(SADDLE_TEXTURE));
                    saddleModel.renderToBuffer(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
                }
            }
        });
    }

    private static ResourceLocation getArmorTexture(BisonArmorTier tier) {
        return switch (tier) {
            case WOVEN -> ARMOR_WOVEN;
            case CHAIN -> ARMOR_CHAIN;
            case WROUGHT -> ARMOR_WROUGHT;
            case LEGENDARY -> ARMOR_LEGENDARY;
        };
    }

    @Override
    protected void scale(EntitySkyBison entity, PoseStack poseStack, float partialTickTime) {
        float s = entity.isBaby() ? 0.6F : 1.8F;
        if (entity.isOrderedToSit() && !entity.isFlying()) {
            poseStack.translate(0.0, 0.34, 0.0);
        }
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(EntitySkyBison entity) {
        return TEXTURE;
    }
}
