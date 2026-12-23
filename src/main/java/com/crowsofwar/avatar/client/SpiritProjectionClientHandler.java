package com.crowsofwar.avatar.client;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.spirit.SpiritProjectionHandler;
import com.crowsofwar.avatar.registry.AvatarParticles;
import net.minecraft.core.particles.DustParticleOptions;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/**
 * Client-side Astral Projection hooks:
 * 1. MovementInputUpdateEvent: guarantees noPhysics == true during LocalPlayer.move() so the spirit glides through walls.
 * 2. RenderPlayerEvent.Pre: cancels vanilla player rendering (completely hiding armor, shield, held items, cape, elytra)
 *    and draws a clean translucent cyan-white ghostly spirit silhouette instead.
 * 3. RenderHandEvent: cancels first-person hand/item/shield rendering while in Astral form.
 */
@EventBusSubscriber(modid = Avatar.MODID, value = Dist.CLIENT)
public class SpiritProjectionClientHandler {
    private static final int GHOST_TINT_ARGB = 0x6E8EEBFF; // Translucent luminous cyan-white
    private static final DustParticleOptions SPIRIT_AURA_DUST = new DustParticleOptions(new Vector3f(0.32F, 0.90F, 1.0F), 0.85F);

    @SubscribeEvent
    public static void onMovementInputUpdate(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (SpiritProjectionHandler.isProjecting(player)) {
            SpiritProjectionHandler.enforceSpiritPhysics(player);
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (!SpiritProjectionHandler.isProjecting(player)) {
            return;
        }
        // Cancel vanilla player render so HumanoidArmorLayer, ItemInHandLayer, CapeLayer, and ElytraLayer never draw
        event.setCanceled(true);

        if (!(player instanceof AbstractClientPlayer acp)) {
            return;
        }
        PoseStack poseStack = event.getPoseStack();
        float partialTick = event.getPartialTick();
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();

        float bodyYaw = Mth.rotLerp(partialTick, acp.yBodyRotO, acp.yBodyRot);
        float headYaw = Mth.rotLerp(partialTick, acp.yHeadRotO, acp.yHeadRot);
        float netHeadYaw = Mth.wrapDegrees(headYaw - bodyYaw);
        float headPitch = Mth.lerp(partialTick, acp.xRotO, acp.getXRot());
        float ageInTicks = acp.tickCount + partialTick;
        float bob = Mth.sin(ageInTicks * 0.1F) * 0.06F;

        model.setAllVisible(true);
        model.crouching = false;
        model.riding = false;
        model.attackTime = 0.0F;
        model.setupAnim(acp, 0.0F, 0.0F, ageInTicks, netHeadYaw, headPitch);

        ResourceLocation skin = acp.getSkin().texture();
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucentEmissive(skin));

        poseStack.pushPose();
        poseStack.translate(0.0F, 1.501F + bob, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.scale(-0.9375F, -0.9375F, 0.9375F);
        model.renderToBuffer(poseStack, consumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, GHOST_TINT_ARGB);
        poseStack.popPose();
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && SpiritProjectionHandler.isProjecting(mc.player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide || !SpiritProjectionHandler.isProjecting(player)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        // Never spawn aura particles inside the local player's first-person camera view
        if (player == mc.player && mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        if (player.tickCount % 4 == 0) {
            for (int i = 0; i < 2; i++) {
                double ox = (player.getRandom().nextDouble() - 0.5) * 0.6;
                double oy = 0.25 + player.getRandom().nextDouble() * 1.1;
                double oz = (player.getRandom().nextDouble() - 0.5) * 0.6;
                player.level().addParticle(SPIRIT_AURA_DUST, player.getX() + ox, player.getY() + oy, player.getZ() + oz, 0.0, 0.015, 0.0);
            }
        }
        if (player.tickCount % 10 == 0) {
            double ox = (player.getRandom().nextDouble() - 0.5) * 0.5;
            double oy = 0.3 + player.getRandom().nextDouble() * 0.9;
            double oz = (player.getRandom().nextDouble() - 0.5) * 0.5;
            player.level().addParticle(AvatarParticles.AIR.get(), player.getX() + ox, player.getY() + oy, player.getZ() + oz, 0.0, 0.02, 0.0);
        }
    }
}
