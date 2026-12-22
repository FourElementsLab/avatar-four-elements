package com.crowsofwar.avatar.client.event;

import com.crowsofwar.avatar.bending.bending.spirit.SpiritProjectionHandler;
import com.crowsofwar.avatar.client.model_loaders.obj.AvatarObjModels;
import com.crowsofwar.avatar.config.ConfigClient;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.glider.PacketSServerGliding;
import com.crowsofwar.avatar.registry.AvatarDataComponents;
import com.crowsofwar.avatar.registry.AvatarItems;
import com.crowsofwar.avatar.util.data.GliderData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/**
 * Handles third-person gliding posture, separate deploy vs. gliding interpolation
 * (so deployed gliders stay visible on the player's back even before takeoff),
 * dynamic banking roll/pitch sway, first-person glider wing overlay, and hand hiding.
 */
public final class GliderRenderHandler {
    private static final GliderRenderHandler INSTANCE = new GliderRenderHandler();
    private boolean pushedPose = false;

    public static final class AnimState {
        public float deployProgress = 0.0F;
        public float glideProgress = 0.0F;
        public float smoothRoll = 0.0F;
        public float smoothPitch = 0.0F;
        public long lastNanos = System.nanoTime();
    }

    private static final Map<Integer, AnimState> ANIM_STATES = new ConcurrentHashMap<>();

    private GliderRenderHandler() {
    }

    public static GliderRenderHandler getInstance() {
        return INSTANCE;
    }

    public static AnimState updateAnimState(Player player, boolean deployed, boolean gliding) {
        AnimState st = ANIM_STATES.computeIfAbsent(player.getId(), id -> new AnimState());
        long now = System.nanoTime();
        float dt = Mth.clamp((now - st.lastNanos) / 1_000_000_000.0F, 0.001F, 0.08F);
        st.lastNanos = now;

        float targetDeploy = (deployed || gliding) ? 1.0F : 0.0F;
        float deploySpeed = targetDeploy > 0.5F ? 7.0F : 8.0F;
        st.deployProgress += (targetDeploy - st.deployProgress) * Mth.clamp(dt * deploySpeed, 0.0F, 1.0F);
        if (Math.abs(targetDeploy - st.deployProgress) < 0.005F) {
            st.deployProgress = targetDeploy;
        }

        float targetGlide = gliding ? 1.0F : 0.0F;
        float glideSpeed = gliding ? 6.5F : 8.0F;
        st.glideProgress += (targetGlide - st.glideProgress) * Mth.clamp(dt * glideSpeed, 0.0F, 1.0F);
        if (Math.abs(targetGlide - st.glideProgress) < 0.005F) {
            st.glideProgress = targetGlide;
        }

        // Dynamic banking roll from yaw turn rate & nose tilt from vertical velocity
        float yawDelta = Mth.wrapDegrees(player.getYRot() - player.yRotO);
        float targetRoll = gliding ? Mth.clamp(-yawDelta * 2.8F, -24.0F, 24.0F) : 0.0F;
        float vy = (float) player.getDeltaMovement().y;
        float targetPitch = gliding ? Mth.clamp(vy * 32.0F, -18.0F, 18.0F) : 0.0F;

        float swayRate = Mth.clamp(dt * 8.0F, 0.0F, 1.0F);
        st.smoothRoll += (targetRoll - st.smoothRoll) * swayRate;
        st.smoothPitch += (targetPitch - st.smoothPitch) * swayRate;
        return st;
    }

    public void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (SpiritProjectionHandler.isProjecting(player)) {
            return;
        }
        GliderData glider = GliderData.get(player);
        boolean deployed = glider.isGliderDeployed() || isHoldingDeployedGlider(player);
        boolean gliding = glider.isGliderDeployed() && glider.isPlayerGliding();
        AnimState st = updateAnimState(player, deployed, gliding);
        if (st.glideProgress <= 0.02F) {
            return;
        }
        if (Minecraft.getInstance().screen instanceof InventoryScreen) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        float partialTick = event.getPartialTick();
        float yaw = Mth.lerp(partialTick, player.yRotO, player.getYRot());
        float pitch = Mth.lerp(partialTick, player.xRotO, player.getXRot());
        float ease = st.glideProgress * st.glideProgress * (3.0F - 2.0F * st.glideProgress);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees((pitch + 85.0F + st.smoothPitch * 0.45F) * ease));
        poseStack.mulPose(Axis.ZP.rotationDegrees(st.smoothRoll * 0.65F * ease));
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        this.pushedPose = true;
    }

    public void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (this.pushedPose) {
            this.pushedPose = false;
            event.getPoseStack().popPose();
        }
    }

    public void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !ConfigClient.INSTANCE.enableRenderingFPP.get()) {
            return;
        }
        if (mc.options.getCameraType() != CameraType.FIRST_PERSON || SpiritProjectionHandler.isProjecting(player)) {
            return;
        }
        GliderData glider = GliderData.get(player);
        boolean deployed = glider.isGliderDeployed() || isHoldingDeployedGlider(player);
        boolean gliding = glider.isGliderDeployed() && glider.isPlayerGliding();
        AnimState st = updateAnimState(player, deployed, gliding);
        if (st.glideProgress <= 0.02F) {
            return;
        }

        ItemStack held = player.getMainHandItem();
        if (!held.is(AvatarItems.BASIC_GLIDER.get()) && !held.is(AvatarItems.MASTER_GLIDER.get())) {
            held = player.getOffhandItem();
        }
        ResourceLocation texture = held.is(AvatarItems.MASTER_GLIDER.get())
                ? AvatarObjModels.GLIDER_ADVANCED_TEXTURE
                : AvatarObjModels.GLIDER_BASIC_TEXTURE;

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float yaw = Mth.lerp(partialTick, player.yRotO, player.getYRot());
        float ease = st.glideProgress * st.glideProgress * (3.0F - 2.0F * st.glideProgress);
        float bob = Mth.sin((player.tickCount + partialTick) * 0.16F) * 1.4F * ease;

        poseStack.pushPose();
        // Match original FPP canopy placement overhead facing forward along the player's yaw
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        poseStack.mulPose(Axis.ZP.rotationDegrees(st.smoothRoll * 0.55F * ease));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F + st.smoothPitch * 0.5F + bob - (1.0F - ease) * 32.0F));
        poseStack.translate(0.0F, 0.35F, player.isShiftKeyDown() ? -0.8F : -0.5F);
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
        poseStack.translate(0.0F, 0.85F, 1.05F);
        poseStack.scale(0.18F + 0.82F * ease, 0.85F + 0.15F * ease, 0.85F + 0.15F * ease);
        AvatarObjModels.renderGliderModel(poseStack, buffer, LightTexture.FULL_BRIGHT, texture);
        poseStack.popPose();
        buffer.endBatch();
    }

    public void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        GliderData glider = GliderData.get(player);
        if (glider.isGliderDeployed() && glider.isPlayerGliding() && event.getHand() == InteractionHand.OFF_HAND) {
            event.setCanceled(true);
        }
    }

    public void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        if (Math.abs(event.getScrollDeltaY()) < 0.01) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        GliderData glider = GliderData.get(player);
        if (glider.isGliderDeployed()) {
            glider.setGliderDeployed(false);
            glider.setPlayerGliding(false);
            ItemStack main = player.getMainHandItem();
            if (main.is(AvatarItems.BASIC_GLIDER.get()) || main.is(AvatarItems.MASTER_GLIDER.get())) {
                main.set(AvatarDataComponents.GLIDER_DEPLOYED.get(), false);
            }
            AvatarNetwork.sendToServer(new PacketSServerGliding((byte) 0));
        }
    }

    private static boolean isHoldingDeployedGlider(Player player) {
        ItemStack main = player.getMainHandItem();
        if ((main.is(AvatarItems.BASIC_GLIDER.get()) || main.is(AvatarItems.MASTER_GLIDER.get()))
                && main.getOrDefault(AvatarDataComponents.GLIDER_DEPLOYED.get(), false)) {
            return true;
        }
        ItemStack off = player.getOffhandItem();
        return (off.is(AvatarItems.BASIC_GLIDER.get()) || off.is(AvatarItems.MASTER_GLIDER.get()))
                && off.getOrDefault(AvatarDataComponents.GLIDER_DEPLOYED.get(), false);
    }
}
