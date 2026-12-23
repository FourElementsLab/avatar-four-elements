package com.crowsofwar.avatar.client.gui;

import com.crowsofwar.avatar.common.SpiritCutsceneHandler;

import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.client.AvatarShaderUtils;
import com.crowsofwar.avatar.client.uitools.ScreenInfo;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.config.ConfigClient;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityAirBubble;
import com.crowsofwar.avatar.entity.EntityIcePrison;
import com.crowsofwar.avatar.entity.EntityIceShield;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.Chi;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.Vision;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.InputEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Main Avatar HUD overlay registered via RegisterGuiLayersEvent.
 * Uses exact 1.12.2 src_decompiled layout:
 * - Chi bar in bottom-right corner (never overlaps hotbar) using 256x256 chi_<element>.png UVs (v=36,27,45)
 * - Shield hearts above left side of hotbar using 256x256 shield_health.png
 * - Status control icons scaled 0.5x around crosshair
 * - Radial menu centered on screen
 * - Ice prison overlay and Vision post-processing shader
 */
public class AvatarUiRenderer implements LayeredDraw.Layer {
    public static final AvatarUiRenderer INSTANCE = new AvatarUiRenderer();

    private RadialMenu currentBendingMenu;
    private RadialSegment fadingSegment;
    private long timeFadeStart;
    private long errorMsgFade = -1L;
    private String errorMsg = "";

    private AvatarUiRenderer() {
    }

    public static void openBendingGui(UUID bendingId) {
        BendingStyle controller = BendingStyles.get(bendingId);
        if (controller == null) {
            return;
        }
        BendingMenuInfo menu = BendingMenuInfo.fromStyle(controller);
        INSTANCE.currentBendingMenu = new RadialMenu(controller, menu.getTheme(), menu.getButtons());
        Minecraft.getInstance().mouseHandler.releaseMouse();
    }

    public static void closeBendingGui() {
        INSTANCE.currentBendingMenu = null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) {
            mc.mouseHandler.grabMouse();
        }
    }

    public static boolean hasBendingGui() {
        return INSTANCE.currentBendingMenu != null;
    }

    public static void tick() {
        if (INSTANCE.currentBendingMenu != null) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) {
                INSTANCE.currentBendingMenu = null;
                return;
            }
            INSTANCE.currentBendingMenu.tick();
        }
    }

    public void onMouseButton(InputEvent.MouseButton.Pre event) {
        if (this.currentBendingMenu == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null) {
            this.currentBendingMenu = null;
            return;
        }
        if (event.getAction() == GLFW.GLFW_PRESS) {
            int button = event.getButton();
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT || button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                event.setCanceled(true);
                int screenW = mc.getWindow().getGuiScaledWidth();
                int screenH = mc.getWindow().getGuiScaledHeight();
                double mouseX = mc.mouseHandler.xpos() * screenW / Math.max(1, mc.getWindow().getScreenWidth());
                double mouseY = mc.mouseHandler.ypos() * screenH / Math.max(1, mc.getWindow().getScreenHeight());
                if (this.currentBendingMenu.handleMouseClick(button, mouseX, mouseY, screenW, screenH)) {
                    this.currentBendingMenu = null;
                    if (mc.screen == null) {
                        mc.mouseHandler.grabMouse();
                    }
                }
            }
        }
    }

    public void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        if (this.currentBendingMenu == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null) {
            this.currentBendingMenu = null;
            return;
        }
        double delta = event.getScrollDeltaY();
        if (Math.abs(delta) > 0.01) {
            event.setCanceled(true);
            this.currentBendingMenu.handleMouseScroll(delta);
        }
    }

    public static void fade(RadialSegment segment) {
        INSTANCE.fadingSegment = segment;
        INSTANCE.timeFadeStart = System.currentTimeMillis();
    }

    public static void displayErrorMessage(String message) {
        INSTANCE.errorMsgFade = System.currentTimeMillis();
        INSTANCE.errorMsg = message != null ? message : "";
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || player.level().dimension().equals(SpiritCutsceneHandler.SPIRIT_REALM)) {
            return;
        }
        ScreenInfo.refreshDimensions();
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();

        renderRadialMenu(graphics, mc, screenW, screenH);
        renderChiBar(graphics, mc, player, screenW, screenH);
        renderChiMsg(graphics, mc, screenW, screenH);
        renderShieldHealth(graphics, mc, player, screenW, screenH);
        renderStatusControls(graphics, mc, player, screenW, screenH);
        renderPrisonCracks(graphics, mc, player, screenW, screenH);
        applyVisionShader(player);
    }

    private void renderRadialMenu(GuiGraphics graphics, Minecraft mc, int screenW, int screenH) {
        double mouseX = mc.mouseHandler.xpos() * screenW / Math.max(1, mc.getWindow().getScreenWidth());
        double mouseY = mc.mouseHandler.ypos() * screenH / Math.max(1, mc.getWindow().getScreenHeight());

        if (this.currentBendingMenu != null) {
            if (this.currentBendingMenu.updateScreen(mouseX, mouseY, screenW, screenH)) {
                this.currentBendingMenu = null;
                if (mc.screen == null) {
                    mc.mouseHandler.grabMouse();
                }
            } else {
                this.currentBendingMenu.drawScreen(graphics, mouseX, mouseY, screenW, screenH);
            }
        }

        if (this.fadingSegment != null) {
            float duration = 500.0F;
            long elapsed = System.currentTimeMillis() - this.timeFadeStart;
            if (elapsed > duration) {
                this.fadingSegment = null;
            } else {
                float progress = elapsed / duration;
                float scale = 1.0F + (float) Math.sqrt(elapsed / 10000.0F);
                float alpha = (1.0F - progress) * ConfigClient.INSTANCE.radialMenuAlpha.get().floatValue();
                this.fadingSegment.draw(graphics, true, screenW, screenH, alpha, scale);
            }
        }
    }

    private void renderChiBar(GuiGraphics graphics, Minecraft mc, Player player, int screenW, int screenH) {
        BendingData data = BendingData.get(player);
        if (data == null || data.getAllBendingIds().isEmpty() || data.getActiveBendingId() == null) {
            return;
        }
        Chi chi = data.chi();
        float total = chi.getTotalChi();
        float max = Math.max(1.0F, chi.getMaxChi());
        float available = chi.getAvailableChi();
        float unavailable = Math.max(0.0F, total - available);

        float widthScale = 1.1F;
        float heightScale = 1.1F;
        float height = 9.0F * heightScale;
        int xPos = 115;
        int yPos = 3;

        float alpha = ConfigClient.INSTANCE.chiBarAlpha.get().floatValue();
        ResourceLocation chiTex = AvatarUiTextures.getChiTexture(data.getActiveBendingId());

        graphics.pose().pushPose();
        graphics.pose().translate(screenW - xPos, screenH - height - yPos, 0.0F);
        graphics.pose().scale(widthScale, heightScale, 1.0F);

        RenderSystem.enableBlend();
        // Background bar (v = 36)
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        graphics.blit(chiTex, 0, 0, 0, 36, 100, 9, 256, 256);

        // Total chi fill (v = 27)
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, Math.min(1.0F, alpha * 1.5F));
        int totalW = Math.max(0, Math.min(99, (int) (99.0F * (available + unavailable) / max)));
        if (totalW > 0) {
            graphics.blit(chiTex, 0, 0, 0, 27, totalW, 9, 256, 256);
        }

        // Unavailable chi overlay (v = 45)
        int unavailW = Math.max(0, Math.min(98, (int) (98.0F * unavailable / max)));
        if (unavailW > 0) {
            graphics.blit(chiTex, 0, 0, 0, 45, unavailW, 9, 256, 256);
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int textAlpha = Math.max(4, Math.min(255, (int) (alpha * 255.0F))) << 24;
        MenuTheme theme = MenuTheme.forBending(data.getActiveBendingId());
        String label = (int) total + "/" + (int) max + ", " + (int) available;
        graphics.drawString(mc.font, label, 25, -10, (theme.getTextColor() & 0x00FFFFFF) | textAlpha, true);

        graphics.pose().popPose();
    }

    private void renderChiMsg(GuiGraphics graphics, Minecraft mc, int screenW, int screenH) {
        if (this.errorMsgFade < 0L || this.errorMsg.isEmpty()) {
            return;
        }
        float seconds = (System.currentTimeMillis() - this.errorMsgFade) / 1000.0F;
        if (seconds >= 2.0F) {
            this.errorMsgFade = -1L;
            return;
        }
        float alpha = seconds < 1.0F ? 1.0F : Math.max(0.0F, 1.0F - (seconds - 1.0F));
        int alphaI = Math.max(4, (int) (alpha * 255.0F));
        String translated = I18n.exists(this.errorMsg) ? I18n.get(this.errorMsg) : this.errorMsg;
        String text = ChatFormatting.BOLD + translated;
        graphics.drawCenteredString(mc.font, text, screenW / 2, screenH - mc.font.lineHeight - 40, (alphaI << 24) | 0xFFFFFF);
    }

    private void renderShieldHealth(GuiGraphics graphics, Minecraft mc, Player player, int screenW, int screenH) {
        EntityAirBubble airBubble = AvatarEntity.lookupControlledEntity(player.level(), EntityAirBubble.class, player);
        if (airBubble != null && airBubble.getOwner() == player) {
            boolean unbreakable = airBubble.getMaxHealth() < 0.0F;
            float maxHp = unbreakable ? 2.0F : Math.max(1.0F, airBubble.getMaxHealth());
            float hp = unbreakable ? 2.0F : airBubble.getHealth();
            drawShieldHearts(graphics, mc, player, screenW, screenH, hp, maxHp, 0, unbreakable);
        }
        EntityIceShield iceShield = AvatarEntity.lookupControlledEntity(player.level(), EntityIceShield.class, player);
        if (iceShield != null && iceShield.getOwner() == player) {
            boolean unbreakable = iceShield.getMaxHealth() < 0.0F;
            float maxHp = unbreakable ? 2.0F : Math.max(1.0F, iceShield.getMaxHealth());
            float hp = unbreakable ? 2.0F : iceShield.getHealth();
            drawShieldHearts(graphics, mc, player, screenW, screenH, hp, maxHp, 9, unbreakable);
        }
    }

    private void drawShieldHearts(GuiGraphics graphics, Minecraft mc, Player player, int screenW, int screenH, float health, float maxHealth, int textureV, boolean unbreakable) {
        int x = screenW / 2 - 91;
        int y = screenH - (player.isCreative() ? 39 : (player.getArmorValue() > 0 ? 59 : 49));
        int hearts = unbreakable ? 1 : Math.max(1, (int) Math.ceil(maxHealth / 2.0F));

        RenderSystem.enableBlend();
        if (unbreakable) {
            // Single luminous gold shield + infinity symbol for unbreakable Level 4-1 shield
            float pulse = 0.88F + 0.12F * Mth.sin(player.tickCount * 0.16F);
            RenderSystem.setShaderColor(1.0F * pulse, 0.82F * pulse, 0.22F * pulse, 1.0F);
        } else {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        for (int i = 0; i < hearts; i++) {
            int hx = x + i * 9;
            graphics.blit(AvatarUiTextures.SHIELD_HEALTH, hx, y, 0, textureV, 9, 9, 256, 256);
            int diff = (int) (health - i * 2);
            if (diff >= 2) {
                graphics.blit(AvatarUiTextures.SHIELD_HEALTH, hx, y, 18, textureV, 9, 9, 256, 256);
            } else if (diff == 1) {
                graphics.blit(AvatarUiTextures.SHIELD_HEALTH, hx, y, 27, textureV, 9, 9, 256, 256);
            }
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        if (unbreakable && mc != null && mc.font != null) {
            graphics.drawString(mc.font, "∞", x + 11, y + 1, 0xFFD84A, true);
        }
    }

    private void renderStatusControls(GuiGraphics graphics, Minecraft mc, Player player, int screenW, int screenH) {
        BendingData data = BendingData.get(player);
        if (data == null || data.getAllStatusControls().isEmpty()) {
            return;
        }
        int cx = screenW / 2;
        int cy = screenH / 2;
        float scale = 0.5F;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        for (StatusControl sc : data.getAllStatusControls()) {
            StatusControl.CrosshairPosition pos = sc.getPosition();
            graphics.pose().pushPose();
            graphics.pose().scale(scale, scale, 1.0F);
            int x = (int) ((cx - pos.xOffset()) / scale);
            int y = (int) ((cy - pos.yOffset()) / scale);
            graphics.blit(AvatarUiTextures.STATUS_CONTROL_ICONS, x, y, sc.getTextureU(), sc.getTextureV(), 16, 16, 256, 256);
            graphics.pose().popPose();
        }

    }

    private void renderPrisonCracks(GuiGraphics graphics, Minecraft mc, Player player, int screenW, int screenH) {
        var prisons = player.level().getEntitiesOfClass(
                EntityIcePrison.class,
                player.getBoundingBox().inflate(3.0),
                p -> p.getImprisoned() == player
        );
        if (prisons.isEmpty()) {
            return;
        }
        EntityIcePrison prison = prisons.get(0);
        float maxTime = Math.max(1.0F, prison.getMaxImprisonedTime());
        float percent = 1.0F - Math.max(0.0F, Math.min(1.0F, prison.getImprisonedTime() / maxTime));
        int crackIndex = (int) (percent * percent * percent * (AvatarUiTextures.BLOCK_BREAK.length + 1)) - 1;

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(0.8F, 0.92F, 1.0F, 0.35F);
        graphics.blit(AvatarUiTextures.ICE, 0, 0, screenW, screenH, 0.0F, 0.0F, 16, 16, 16, 16);
        if (crackIndex >= 0 && crackIndex < AvatarUiTextures.BLOCK_BREAK.length) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.5F);
            graphics.blit(AvatarUiTextures.BLOCK_BREAK[crackIndex], 0, 0, screenW, screenH, 0.0F, 0.0F, 16, 16, 16, 16);
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void applyVisionShader(Player player) {
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }
        Vision vision = data.getVision();
        if (vision != null) {
            AvatarShaderUtils.useShader(vision.getShaderLocation());
        } else if (AvatarShaderUtils.isUsingAvatarShader()) {
            AvatarShaderUtils.stopUsingShader();
        }
    }
}
