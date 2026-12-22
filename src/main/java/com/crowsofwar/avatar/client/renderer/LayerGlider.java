package com.crowsofwar.avatar.client.renderer;

import com.crowsofwar.avatar.bending.bending.spirit.SpiritProjectionHandler;
import com.crowsofwar.avatar.client.event.GliderRenderHandler;
import com.crowsofwar.avatar.client.model_loaders.obj.AvatarObjModels;
import com.crowsofwar.avatar.config.ConfigClient;
import com.crowsofwar.avatar.registry.AvatarDataComponents;
import com.crowsofwar.avatar.registry.AvatarItems;
import com.crowsofwar.avatar.util.data.GliderData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Renders the deployed airbender glider clearly behind/above the player's back & shoulders
 * in third-person perspective, with smooth wing unfold/fold animation and banking sway.
 */
public class LayerGlider extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public LayerGlider(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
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
        if (player.isInvisible() || SpiritProjectionHandler.isProjecting(player) || !ConfigClient.INSTANCE.enableRendering3PP.get()) {
            return;
        }
        ItemStack held = findHeldGlider(player);
        GliderData glider = GliderData.get(player);
        boolean stackDeployed = !held.isEmpty() && held.getOrDefault(AvatarDataComponents.GLIDER_DEPLOYED.get(), false);
        boolean deployed = glider.isGliderDeployed() || glider.isPlayerGliding() || stackDeployed;
        boolean gliding = glider.isGliderDeployed() && glider.isPlayerGliding();

        GliderRenderHandler.AnimState st = GliderRenderHandler.updateAnimState(player, deployed, gliding);
        if (st.deployProgress <= 0.02F) {
            return;
        }

        ResourceLocation texture = held.is(AvatarItems.MASTER_GLIDER.get())
                ? AvatarObjModels.GLIDER_ADVANCED_TEXTURE
                : AvatarObjModels.GLIDER_BASIC_TEXTURE;

        float ease = st.deployProgress * st.deployProgress * (3.0F - 2.0F * st.deployProgress);
        float glideEase = st.glideProgress * st.glideProgress * (3.0F - 2.0F * st.glideProgress);
        float bob = Mth.sin(ageInTicks * 0.16F) * 1.4F * ease;

        poseStack.pushPose();
        // Attach to player's torso so glider follows crouching, standing, and horizontal flight cleanly
        this.getParentModel().body.translateAndRotate(poseStack);

        // Position clearly behind the player's back (+Z) and slightly above the shoulders (-Y in model space);
        // when gliding horizontally, +Z points straight UP above the player's back like the canonical glider!
        float backOffset = Mth.lerp(glideEase, 0.28F, 0.42F);
        float verticalOffset = Mth.lerp(glideEase, -0.18F, -0.08F);
        poseStack.translate(0.0F, verticalOffset, backOffset);

        // Flip OBJ (+Y nose forward toward head -Y, flat wings parallel to back) + smooth pitch/roll sway
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0F + st.smoothPitch * 0.35F + bob - (1.0F - ease) * 20.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(st.smoothRoll * 0.45F * ease));

        float spanX = 0.26F + 1.04F * ease;
        float scaleYZ = 0.85F + 0.35F * ease;
        poseStack.scale(spanX, scaleYZ, scaleYZ);

        AvatarObjModels.renderGliderModel(poseStack, bufferSource, packedLight, texture);
        poseStack.popPose();
    }

    private static ItemStack findHeldGlider(AbstractClientPlayer player) {
        ItemStack main = player.getMainHandItem();
        if (main.is(AvatarItems.BASIC_GLIDER.get()) || main.is(AvatarItems.MASTER_GLIDER.get())) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        if (off.is(AvatarItems.BASIC_GLIDER.get()) || off.is(AvatarItems.MASTER_GLIDER.get())) {
            return off;
        }
        return ItemStack.EMPTY;
    }

    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new LayerGlider(playerRenderer));
            }
        }
    }
}
