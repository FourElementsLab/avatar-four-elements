package com.crowsofwar.avatar.client;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.common.SpiritCutsceneHandler;
import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Client-side Spirit Realm atmosphere, clean cinematic view, and custom misty transition screen:
 * - Stages 1-3: warm golden Spirit World mist (matching canonical diagonal Past Avatar lineup).
 * - Stage 4 ("Cycle Shattered"): cold slate-blue mist.
 */
@EventBusSubscriber(modid = Avatar.MODID, value = Dist.CLIENT)
public final class SpiritRealmClientHandler {
    private static final int FADE_IN_TICKS = 24;

    private static boolean wasInSpiritRealm = false;
    private static boolean exitingSpiritRealm = false;
    private static int fadeTicksRemaining = 0;
    private static int activeStage = 1;

    private SpiritRealmClientHandler() {
    }

    public static void setActiveStage(int stage) {
        if (stage >= 1 && stage <= 4) {
            activeStage = stage;
        }
    }

    private static boolean isColdFog() {
        return activeStage == SpiritCutsceneHandler.STAGE_CYCLE_SHATTERED;
    }

    private static boolean isInSpiritRealm() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        return level != null && level.dimension().equals(SpiritCutsceneHandler.SPIRIT_REALM);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        boolean inSpirit = isInSpiritRealm();
        if (inSpirit != wasInSpiritRealm) {
            exitingSpiritRealm = wasInSpiritRealm && !inSpirit;
            wasInSpiritRealm = inSpirit;
            fadeTicksRemaining = FADE_IN_TICKS;
        }
        if (mc.level == null) {
            wasInSpiritRealm = false;
            exitingSpiritRealm = false;
            fadeTicksRemaining = 0;
            return;
        }
        if (fadeTicksRemaining > 0 && !(mc.screen instanceof ReceivingLevelScreen)) {
            fadeTicksRemaining--;
        }
    }

    @SubscribeEvent
    public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        if (!isInSpiritRealm()) {
            return;
        }
        if (isColdFog()) {
            // Dramatic cold slate-blue mist for Stage 4 (Cycle Shattered)
            event.setRed(0.32F);
            event.setGreen(0.39F);
            event.setBlue(0.47F);
        } else {
            // Warm golden Spirit World mist for Stages 1-3
            event.setRed(0.78F);
            event.setGreen(0.65F);
            event.setBlue(0.38F);
        }
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (!isInSpiritRealm()) {
            return;
        }
        event.setNearPlaneDistance(2.0F);
        event.setFarPlaneDistance(16.5F);
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (isInSpiritRealm()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (!isInSpiritRealm()) {
            return;
        }
        ResourceLocation name = event.getName();
        if (name.equals(VanillaGuiLayers.HOTBAR)
                || name.equals(VanillaGuiLayers.EXPERIENCE_BAR)
                || name.equals(VanillaGuiLayers.EXPERIENCE_LEVEL)
                || name.equals(VanillaGuiLayers.PLAYER_HEALTH)
                || name.equals(VanillaGuiLayers.FOOD_LEVEL)
                || name.equals(VanillaGuiLayers.ARMOR_LEVEL)
                || name.equals(VanillaGuiLayers.AIR_LEVEL)
                || name.equals(VanillaGuiLayers.SELECTED_ITEM_NAME)
                || name.equals(VanillaGuiLayers.CROSSHAIR)
                || name.equals(VanillaGuiLayers.CHAT)
                || name.equals(VanillaGuiLayers.SUBTITLE_OVERLAY)
                || name.equals(VanillaGuiLayers.BOSS_OVERLAY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (isInSpiritRealm() && event.getScreen() instanceof InventoryScreen) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderScreen(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof ReceivingLevelScreen)) {
            return;
        }
        boolean inSpirit = isInSpiritRealm();
        if (!inSpirit && !wasInSpiritRealm && fadeTicksRemaining <= 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics gg = event.getGuiGraphics();
        int w = event.getScreen().width;
        int h = event.getScreen().height;

        int topColor = isColdFog() ? 0xFF6B7D8F : 0xFFC7A661;
        int botColor = isColdFog() ? 0xFFB8CAD8 : 0xFFEAD49A;
        int textColor = isColdFog() ? 0x1D2B36 : 0x3A2A12;
        gg.fillGradient(0, 0, w, h, topColor, botColor);

        float pulse = 0.5F + 0.5F * Mth.sin((System.currentTimeMillis() % 4000L) / 4000.0F * Mth.TWO_PI);
        int glowAlpha = (int) ((0.12F + 0.10F * pulse) * 255.0F);
        int glowColor = (glowAlpha << 24) | (isColdFog() ? 0xE2F6FF : 0xFFF7DA);
        int bandHalf = Math.max(24, h / 8);
        gg.fill(0, h / 2 - bandHalf, w, h / 2 + bandHalf, glowColor);

        Component label = Component.translatable(
                (exitingSpiritRealm && !inSpirit)
                        ? "avatar.spirit_cutscene.loading_exit"
                        : "avatar.spirit_cutscene.loading_enter"
        );
        gg.drawCenteredString(mc.font, label, w / 2, h / 2 - 4, textColor);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (fadeTicksRemaining <= 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ReceivingLevelScreen) {
            return;
        }
        float progress = Mth.clamp(fadeTicksRemaining / (float) FADE_IN_TICKS, 0.0F, 1.0F);
        int alpha = Mth.clamp((int) (progress * progress * 255.0F), 0, 255);
        if (alpha <= 2) {
            return;
        }
        GuiGraphics gg = event.getGuiGraphics();
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        int mistRgb = isColdFog() ? 0x8EA3B5 : 0xD6BA7C;
        gg.fill(0, 0, w, h, (alpha << 24) | mistRgb);
    }
}
