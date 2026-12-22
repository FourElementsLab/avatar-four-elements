package com.crowsofwar.avatar.client.renderer;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.config.ConfigClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;

/**
 * Renders full-bright emissive cyan-white glowing eyes, Airbender forehead arrow, and arm tattoos
 * on players while the Avatar State is active.
 * Reads ConfigClient live every frame and places quads cleanly in front of the hat/hair overlay layer.
 */
public class RenderLayerAvatarEyes extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation EYES_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/player/avatar_eyes_glow.png");

    public RenderLayerAvatarEyes(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }

    @Override
    public void render(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            AbstractClientPlayer player,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        if (player.isInvisible() || !AvatarStateHandler.isInAvatarState(player)) {
            return;
        }
        if (!ConfigClient.INSTANCE.avatarEyesEnabled.get()) {
            return;
        }

        // Read fresh live config values every frame
        float offsetY = ConfigClient.INSTANCE.avatarEyesOffsetY.get().floatValue();
        float spacing = ConfigClient.INSTANCE.avatarEyesSpacing.get().floatValue();
        float widthScale = ConfigClient.INSTANCE.avatarEyesWidth.get().floatValue();
        float heightScale = ConfigClient.INSTANCE.avatarEyesHeight.get().floatValue();

        PlayerModel<AbstractClientPlayer> model = this.getParentModel();
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(EYES_TEXTURE));

        poseStack.pushPose();
        model.head.translateAndRotate(poseStack);
        Matrix4f mat = poseStack.last().pose();

        // Player hat/hair overlay sits at z = -4.5 / 16.0; place glow cleanly in front at -4.62 / 16.0
        float zFront = -4.62F / 16.0F;

        // 1. Glowing Airbender forehead arrow (UV x=10..14, y=8..11 on 64x64 avatar_eyes_glow.png)
        // Positioned on upper forehead: x = -2..+2 px, y = -8..-5 px
        emitDoubleSidedQuad(
                consumer, mat,
                -2.0F / 16.0F, 2.0F / 16.0F,
                -8.0F / 16.0F, -5.0F / 16.0F,
                zFront,
                10.0F / 64.0F, 14.0F / 64.0F,
                8.0F / 64.0F, 11.0F / 64.0F
        );

        // 1b. Glowing Airbender crown arrow shaft on top of head (UV x=10..14, y=0..8)
        float yTop = -8.62F / 16.0F;
        emitTopQuad(
                consumer, mat,
                -2.0F / 16.0F, 2.0F / 16.0F,
                -4.0F / 16.0F, 4.0F / 16.0F,
                yTop,
                10.0F / 64.0F, 14.0F / 64.0F,
                0.0F / 64.0F, 8.0F / 64.0F
        );

        // 2. Customizable glowing eyes (matches SkillsGui 2D live preview 1:1)
        // Head spans y = -8/16 (top) to 0 (chin); positive offsetY moves eyes UP (-Y)
        float baseCenterY = (-3.5F - offsetY) / 16.0F;
        float halfH = (0.5F * heightScale) / 16.0F;
        float halfW = (1.0F * widthScale) / 16.0F;
        float baseEyeCenterX = (2.0F + spacing * 0.5F) / 16.0F;

        // Left eye (-X) and Right eye (+X)
        emitDoubleSidedQuad(
                consumer, mat,
                -baseEyeCenterX - halfW, -baseEyeCenterX + halfW,
                baseCenterY - halfH, baseCenterY + halfH,
                zFront,
                9.0F / 64.0F, 11.0F / 64.0F,
                12.0F / 64.0F, 13.0F / 64.0F
        );
        emitDoubleSidedQuad(
                consumer, mat,
                baseEyeCenterX - halfW, baseEyeCenterX + halfW,
                baseCenterY - halfH, baseCenterY + halfH,
                zFront,
                13.0F / 64.0F, 15.0F / 64.0F,
                12.0F / 64.0F, 13.0F / 64.0F
        );
        poseStack.popPose();

        // 3. Glowing Airbender arm tattoos (slightly inflated to clear outer sleeve layer)
        VertexConsumer armConsumer = bufferSource.getBuffer(RenderType.eyes(EYES_TEXTURE));
        poseStack.pushPose();
        poseStack.scale(1.06F, 1.06F, 1.06F);
        model.leftArm.render(poseStack, armConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        model.rightArm.render(poseStack, armConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    /**
     * Emits a front-facing (-Z normal) and back-facing quad so the glow is never culled regardless of pose flip.
     */
    private static void emitDoubleSidedQuad(
            VertexConsumer vc, Matrix4f mat,
            float x0, float x1, float y0, float y1, float z,
            float u0, float u1, float v0, float v1
    ) {
        // Front face (facing -Z, outward from player face)
        vc.addVertex(mat, x0, y0, z).setColor(228, 253, 255, 255).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 0.0F, -1.0F);
        vc.addVertex(mat, x0, y1, z).setColor(228, 253, 255, 255).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 0.0F, -1.0F);
        vc.addVertex(mat, x1, y1, z).setColor(228, 253, 255, 255).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 0.0F, -1.0F);
        vc.addVertex(mat, x1, y0, z).setColor(228, 253, 255, 255).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 0.0F, -1.0F);

        // Reverse winding backup
        vc.addVertex(mat, x0, y0, z).setColor(228, 253, 255, 255).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 0.0F, -1.0F);
        vc.addVertex(mat, x1, y0, z).setColor(228, 253, 255, 255).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 0.0F, -1.0F);
        vc.addVertex(mat, x1, y1, z).setColor(228, 253, 255, 255).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 0.0F, -1.0F);
        vc.addVertex(mat, x0, y1, z).setColor(228, 253, 255, 255).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 0.0F, -1.0F);
    }

    private static void emitTopQuad(
            VertexConsumer vc, Matrix4f mat,
            float x0, float x1, float z0, float z1, float y,
            float u0, float u1, float v0, float v1
    ) {
        vc.addVertex(mat, x0, y, z0).setColor(228, 253, 255, 255).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, -1.0F, 0.0F);
        vc.addVertex(mat, x1, y, z0).setColor(228, 253, 255, 255).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, -1.0F, 0.0F);
        vc.addVertex(mat, x1, y, z1).setColor(228, 253, 255, 255).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, -1.0F, 0.0F);
        vc.addVertex(mat, x0, y, z1).setColor(228, 253, 255, 255).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, -1.0F, 0.0F);

        vc.addVertex(mat, x0, y, z0).setColor(228, 253, 255, 255).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, -1.0F, 0.0F);
        vc.addVertex(mat, x0, y, z1).setColor(228, 253, 255, 255).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, -1.0F, 0.0F);
        vc.addVertex(mat, x1, y, z1).setColor(228, 253, 255, 255).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, -1.0F, 0.0F);
        vc.addVertex(mat, x1, y, z0).setColor(228, 253, 255, 255).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, -1.0F, 0.0F);
    }

    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : new PlayerSkin.Model[]{PlayerSkin.Model.WIDE, PlayerSkin.Model.SLIM}) {
            if (event.getSkin(skin) instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new RenderLayerAvatarEyes(playerRenderer));
            }
        }
    }
}
