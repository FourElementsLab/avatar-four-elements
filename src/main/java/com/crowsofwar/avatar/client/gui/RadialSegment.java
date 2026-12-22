package com.crowsofwar.avatar.client.gui;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Radial segment renderer with dynamic FireColor theming (Orange / Azula Blue / Warm Golden Dragon)
 * and safely bounded ability icons matching SkillsGui scaling proportions.
 */
public class RadialSegment {
    private static final ResourceLocation FIRE_BLUE_SEGMENT =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/radial/firebending_blue_segment.png");
    private static final ResourceLocation FIRE_GOLDEN_SEGMENT =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/radial/firebending_golden_segment.png");

    private final RadialMenu menu;
    private final MenuTheme theme;
    private final int index;
    private final int totalSegments;
    private final float angle;
    private final float stepAngle;
    @Nullable
    private final Ability ability;
    private final BendingStyle style;

    public RadialSegment(RadialMenu menu, MenuTheme theme, int index, int totalSegments, @Nullable Ability ability, BendingStyle style) {
        this.menu = menu;
        this.theme = theme;
        this.index = index;
        this.totalSegments = Math.max(1, totalSegments);
        this.stepAngle = 360.0F / this.totalSegments;
        this.angle = (this.stepAngle * 0.5F) + index * this.stepAngle;
        this.ability = ability;
        this.style = style;
    }

    public int getIndex() {
        return this.index;
    }

    public float getAngle() {
        return this.angle;
    }

    @Nullable
    public Ability getAbility() {
        return this.ability;
    }

    public boolean isMouseHover(double mouseX, double mouseY, int screenW, int screenH) {
        double wheelScale = this.menu.getWheelScale(screenH);
        double mouseCenteredX = mouseX - screenW / 2.0;
        double mouseCenteredY = mouseY - this.menu.getWheelCenterY(screenH);
        double r = Math.hypot(mouseCenteredX, mouseCenteredY) / wheelScale;
        double currentAngle = Math.toDegrees(Math.atan2(mouseCenteredY, mouseCenteredX)) + 90.0;
        double minAngle = this.angle - this.stepAngle;
        if (minAngle < 0.0) {
            minAngle += 360.0;
        }
        double maxAngle = this.angle;
        boolean addCurrentAngle = currentAngle < 0.0;
        if (minAngle > maxAngle) {
            maxAngle += 360.0;
            addCurrentAngle = true;
        }
        if (addCurrentAngle) {
            currentAngle += 360.0;
        }
        return r >= 145.0 && r <= 390.0 && currentAngle >= minAngle && currentAngle <= maxAngle;
    }

    public void draw(GuiGraphics graphics, boolean hover, int screenW, int screenH, float alpha, float scale) {
        RenderSystem.enableBlend();

        boolean isFireMenu = BendingStyleIds.FIRE.equals(this.style.getId()) || BendingStyleIds.COMBUSTION.equals(this.style.getId());
        FireColor fireColor = FireColor.DEFAULT;
        if (isFireMenu) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.player != null) {
                fireColor = FireKarmaHandler.getFireColor(mc.player);
            }
        }

        // 1. Segment wedge (256x256 texture)
        graphics.pose().pushPose();
        float wheelScale = this.menu.getWheelScale(screenH);
        float wheelCenterY = this.menu.getWheelCenterY(screenH);
        graphics.pose().translate(screenW / 2.0F, wheelCenterY, 0.0F);
        graphics.pose().scale(wheelScale * 0.9F, wheelScale * 0.9F, 1.0F);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(this.angle));
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.pose().translate(-RadialMenu.SEGMENT_X, -RadialMenu.SEGMENT_Y, 0.0F);

        float segTint = hover ? 1.15F : 0.88F;
        float segAlpha = hover ? Math.min(1.0F, alpha + 0.2F) : alpha;
        RenderSystem.setShaderColor(segTint, segTint, segTint, segAlpha);
        ResourceLocation segTex = AvatarUiTextures.getBendingRadialTexture(this.style);
        if (isFireMenu && fireColor == FireColor.BLUE) {
            segTex = FIRE_BLUE_SEGMENT;
        } else if (isFireMenu && fireColor == FireColor.GOLDEN) {
            segTex = FIRE_GOLDEN_SEGMENT;
        }
        graphics.blit(segTex, 0, 0, 0, 0, 256, 256, 256, 256);
        graphics.pose().popPose();

        // 2. Ability icon dead-centered on the exact transformed medallion center (128, 128) and bounded inside the rim
        if (this.ability != null) {
            float segScale = wheelScale * 0.9F * scale;
            double aRad = Math.toRadians(this.angle);
            double lx = (128.0 - RadialMenu.SEGMENT_X) * segScale;
            double ly = (128.0 - RadialMenu.SEGMENT_Y) * segScale;
            float cx = screenW / 2.0F + (float) (lx * Math.cos(aRad) - ly * Math.sin(aRad));
            float cy = wheelCenterY + (float) (lx * Math.sin(aRad) + ly * Math.cos(aRad));

            // Scale ability icon proportionally with wheelScale so it stays cleanly inside the medallion
            float ratio = wheelScale / RadialMenu.MENU_SCALE;
            float iconPx = 28.0F * ratio * scale * (hover ? 1.08F : 1.0F);
            float iconScale = iconPx / 256.0F;

            graphics.pose().pushPose();
            graphics.pose().translate(cx - iconPx * 0.5F, cy - iconPx * 0.5F, 2.0F);
            graphics.pose().scale(iconScale, iconScale, 1.0F);

            float iconAlpha = hover ? 1.0F : Math.min(1.0F, alpha + 0.25F);
            if (isFireMenu && fireColor == FireColor.BLUE) {
                RenderSystem.setShaderColor(hover ? 0.55F : 0.42F, hover ? 0.95F : 0.85F, 1.0F, iconAlpha);
            } else if (isFireMenu && fireColor == FireColor.GOLDEN) {
                RenderSystem.setShaderColor(1.0F, hover ? 0.92F : 0.85F, hover ? 0.58F : 0.32F, iconAlpha);
            } else {
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, iconAlpha);
            }
            ResourceLocation iconTex = AvatarUiTextures.getAbilityTexture(this.ability);
            graphics.blit(iconTex, 0, 0, 0, 0, 256, 256, 256, 256);
            graphics.pose().popPose();

            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.player != null && !mc.player.isCreative()) {
                BendingData data = BendingData.get(mc.player);
                AbilityData ad = data != null ? data.getAbilityData(this.ability.getName()) : null;
                if (ad != null && ad.isLocked()) {
                    float badgePx = Math.max(9.0F, 11.0F * scale);
                    float bx = cx + iconPx * 0.16F;
                    float by = cy + iconPx * 0.12F;
                    graphics.pose().pushPose();
                    graphics.pose().translate(bx, by, 3.0F);
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, Math.min(1.0F, alpha + 0.3F));
                    graphics.blit(AvatarUiTextures.ABILITY_LOCKED_SEAL, 0, 0, (int) badgePx, (int) badgePx, 0.0F, 0.0F, 16, 16, 16, 16);
                    graphics.pose().popPose();
                }
            }
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
