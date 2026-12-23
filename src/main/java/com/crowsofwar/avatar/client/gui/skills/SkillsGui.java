package com.crowsofwar.avatar.client.gui.skills;

import com.crowsofwar.avatar.Avatar;

import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.client.gui.AvatarGui;
import com.crowsofwar.avatar.client.gui.AvatarUiTextures;
import com.crowsofwar.avatar.client.gui.ContainerSkillsGui;
import com.crowsofwar.avatar.client.uitools.ScreenInfo;
import com.crowsofwar.avatar.client.uitools.UiComponentHandler;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.config.ConfigClient;
import com.crowsofwar.avatar.network.packets.PacketSToggleAvatarState;
import java.util.Locale;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.config.ConfigSkills;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketSSkillsMenu;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * SkillsGui with unique per-element backgrounds, FireKarmaHandler color awareness,
 * gentle parallax/UV drift, translucent atmospheric gradients, and procedural animated particles
 * rendered cleanly behind all cards, tabs, and text.
 */
public class SkillsGui extends AbstractContainerScreen<ContainerSkillsGui> implements AvatarGui {
    private static final int CARD_SPACING = 92;
    private static final int BG_PARTICLE_COUNT = 32;
    private static final ResourceLocation FIRE_KARMA_ICON = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/fire_karma_icon.png");

    private final UUID bendingId;
    private float smoothMouseX = 0.0F;
    private float smoothMouseY = 0.0F;
    private boolean mouseInit = false;
    private final List<AbilityCard> cards = new ArrayList<>();
    private final UiComponentHandler tabHandler = new UiComponentHandler();
    private float scroll = 0.0F;
    private int firstVisibleIndex = 0;
    @Nullable
    private WindowAbility openWindow;
    private boolean avatarStateTabOpen = false;
    private boolean lastAvatarTabVisible = false;
    private final List<PanelButton> avatarButtons = new ArrayList<>();

    private record PanelButton(int x, int y, int w, int h, String label, boolean accent, Runnable action) {
        boolean isHovered(double mx, double my) {
            return mx >= this.x && mx <= this.x + this.w && my >= this.y && my <= this.y + this.h;
        }
    }

    public SkillsGui(ContainerSkillsGui menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.bendingId = menu.getBendingId();
        this.imageWidth = ContainerSkillsGui.INV_PANEL_W;
        this.imageHeight = ContainerSkillsGui.INV_PANEL_H;
    }

    @Override
    protected void init() {
        super.init();
        ScreenInfo.refreshDimensions();
        this.leftPos = this.width - ContainerSkillsGui.INV_PANEL_W;
        this.topPos = this.height - ContainerSkillsGui.INV_PANEL_H;
        rebuildComponents();
    }

    private void rebuildComponents() {
        this.cards.clear();
        this.tabHandler.clear();
        BendingStyle style = BendingStyles.get(this.bendingId);
        if (style == null) {
            return;
        }

        if (this.minecraft != null && this.minecraft.player != null) {
            BendingData data = BendingData.get(this.minecraft.player);
            if (data != null) {
                List<BendingStyle> ownedStyles = new ArrayList<>();
                for (UUID id : data.getAllBendingIds()) {
                    BendingStyle s = BendingStyles.get(id);
                    if (s != null) {
                        ownedStyles.add(s);
                    }
                }
                ownedStyles.sort(Comparator.comparing(BendingStyle::getName));

                boolean showAvatarTab = hasAvatarStateTab();
                this.lastAvatarTabVisible = showAvatarTab;
                if (!showAvatarTab) {
                    this.avatarStateTabOpen = false;
                }
                int tabCount = ownedStyles.size() + (showAvatarTab ? 1 : 0);
                float tabScale = 1.4F;
                float tabStep = 24.0F * tabScale;
                float totalTabW = tabCount * tabStep;
                float startTabX = (this.width - totalTabW) / 2.0F;
                for (int i = 0; i < ownedStyles.size(); i++) {
                    BendingStyle tabStyle = ownedStyles.get(i);
                    boolean active = !this.avatarStateTabOpen && tabStyle.getId().equals(this.bendingId);
                    ComponentBendingTab tab = new ComponentBendingTab(
                            tabStyle,
                            active,
                            clicked -> {
                                this.avatarStateTabOpen = false;
                                AvatarNetwork.sendToServer(new PacketSSkillsMenu(clicked.getId()));
                            }
                    );
                    tab.setScale(tabScale);
                    float tabY = this.height - tab.height() * tabScale;
                    tab.setOffset(startTabX + i * tabStep, tabY);
                    this.tabHandler.add(tab);
                }
                if (showAvatarTab) {
                    ComponentAvatarStateTab avatarTab = new ComponentAvatarStateTab(
                            this.avatarStateTabOpen,
                            () -> {
                                this.openWindow = null;
                                this.avatarStateTabOpen = true;
                                rebuildComponents();
                            }
                    );
                    avatarTab.setScale(tabScale);
                    float tabY = this.height - avatarTab.height() * tabScale;
                    avatarTab.setOffset(startTabX + ownedStyles.size() * tabStep, tabY);
                    this.tabHandler.add(avatarTab);
                }
            }
        }

        for (Ability ability : style.getAllAbilities()) {
            this.cards.add(new AbilityCard(ability, this::openWindow));
        }
        clampScroll();
        updateCardPositions();
    }

    private int getVisibleCardCount() {
        if (this.cards.isEmpty()) {
            return 0;
        }
        int availW = Math.max(AbilityCard.CARD_SIZE, this.width - 56);
        int fit = 1 + Math.max(0, (availW - AbilityCard.CARD_SIZE) / CARD_SPACING);
        return Math.max(1, Math.min(this.cards.size(), fit));
    }

    private int getMaxFirstVisibleIndex() {
        return Math.max(0, this.cards.size() - getVisibleCardCount());
    }

    private int getCarouselViewportWidth() {
        int count = getVisibleCardCount();
        if (count <= 0) {
            return 0;
        }
        return (count - 1) * CARD_SPACING + AbilityCard.CARD_SIZE;
    }

    private int getCarouselViewportLeft() {
        return (this.width - getCarouselViewportWidth()) / 2;
    }

    private int getCarouselContentWidth() {
        if (this.cards.isEmpty()) {
            return 0;
        }
        return (this.cards.size() - 1) * CARD_SPACING + AbilityCard.CARD_SIZE;
    }

    private void clampScroll() {
        int maxIdx = getMaxFirstVisibleIndex();
        this.firstVisibleIndex = Mth.clamp(this.firstVisibleIndex, 0, maxIdx);
        float target = -this.firstVisibleIndex * (float) CARD_SPACING;
        float maxScroll = maxIdx * (float) CARD_SPACING;
        this.scroll = Mth.clamp(this.scroll, -maxScroll, 0.0F);
        if (maxIdx == 0) {
            this.scroll = 0.0F;
        } else if (Math.abs(this.scroll - target) < 0.25F) {
            this.scroll = target;
        }
    }

    private void stepCarousel(int delta) {
        int maxIdx = getMaxFirstVisibleIndex();
        if (maxIdx <= 0) {
            this.firstVisibleIndex = 0;
            this.scroll = 0.0F;
            return;
        }
        this.firstVisibleIndex = Mth.clamp(this.firstVisibleIndex + delta, 0, maxIdx);
    }

    private void updateCardPositions() {
        clampScroll();
        float target = -this.firstVisibleIndex * (float) CARD_SPACING;
        if (Math.abs(this.scroll - target) > 0.25F) {
            this.scroll += (target - this.scroll) * 0.28F;
        } else {
            this.scroll = target;
        }

        float baseX = getCarouselViewportLeft() + this.scroll;
        float baseY = (this.height - AbilityCard.CARD_SIZE) / 2.0F;

        for (int i = 0; i < this.cards.size(); i++) {
            this.cards.get(i).setOffset(baseX + i * CARD_SPACING, baseY);
        }
    }

    public void openWindow(Ability ability) {
        if (ability == null) {
            return;
        }
        this.openWindow = new WindowAbility(ability, this.menu, this::closeWindow);
        this.openWindow.updateSlotState();
    }

    public void openWindowByName(String abilityName) {
        Ability ability = Abilities.get(abilityName);
        if (ability != null) {
            openWindow(ability);
        }
    }

    public void closeWindow() {
        this.openWindow = null;
        this.menu.setSlotsState(false, false, false);
    }

    private boolean hasAvatarStateTab() {
        return this.minecraft != null && AvatarStateHandler.canAccessAvatarState(this.minecraft.player);
    }

    private String formatTitle() {
        if (this.avatarStateTabOpen) {
            return ChatFormatting.AQUA + "" + ChatFormatting.BOLD + I18n.get("avatar.state.tab.title");
        }
        String styleName = BendingStyles.getName(this.bendingId);
        String styleKey = "avatar." + (styleName != null ? styleName : "airbending");
        String localizedStyle = I18n.exists(styleKey) ? I18n.get(styleKey) : (styleName != null ? styleName : "Bending");
        String raw = I18n.get("avatar.ui.skillsMenu");
        raw = raw.replace("[translate=avatar.${bending}]", localizedStyle)
                .replace("${bending}", localizedStyle)
                .trim();
        if (!raw.toLowerCase().contains(ChatFormatting.stripFormatting(localizedStyle).toLowerCase())) {
            raw = localizedStyle + ChatFormatting.RESET + " - " + raw;
        }
        return ChatFormatting.BOLD + raw;
    }

    private FireColor getPlayerFireColor() {
        if (this.minecraft != null && this.minecraft.player != null) {
            return FireKarmaHandler.getFireColor(this.minecraft.player);
        }
        return FireColor.DEFAULT;
    }

    /**
     * Renders the unique elemental background texture with gentle parallax/drift,
     * dynamic atmospheric gradient (with FireKarmaHandler awareness), and lightweight
     * procedural animated particles strictly behind all UI cards and text.
     */
    private void renderAnimatedElementalBackground(GuiGraphics graphics, int mouseX, int mouseY) {
        double timeSec = (System.currentTimeMillis() % 600_000L) / 1000.0;

        float bgW = AvatarUiTextures.getBendingBackgroundWidth(this.bendingId);
        float bgH = AvatarUiTextures.getBendingBackgroundHeight(this.bendingId);
        // Oversize slightly (+8%) so slow drift & mouse parallax never expose screen edges
        float coverScale = Math.max(this.width / bgW, this.height / bgH) * 1.08F;
        int drawW = (int) Math.ceil(bgW * coverScale);
        int drawH = (int) Math.ceil(bgH * coverScale);

        float normMouseX = this.width > 0 ? (mouseX / (float) this.width) - 0.5F : 0.0F;
        float normMouseY = this.height > 0 ? (mouseY / (float) this.height) - 0.5F : 0.0F;
        if (!this.mouseInit) {
            this.smoothMouseX = normMouseX;
            this.smoothMouseY = normMouseY;
            this.mouseInit = true;
        } else {
            this.smoothMouseX += (normMouseX - this.smoothMouseX) * 0.08F;
            this.smoothMouseY += (normMouseY - this.smoothMouseY) * 0.08F;
        }
        // Sub-pixel floating-point translation prevents 1px integer snapping/jitter
        float driftX = (float) (Math.sin(timeSec * 0.28) * 6.0) - this.smoothMouseX * 8.0F;
        float driftY = (float) (Math.cos(timeSec * 0.22) * 3.5) - this.smoothMouseY * 5.0F;
        float baseX = (this.width - drawW) * 0.5F + driftX;
        float baseY = (this.height - drawH) * 0.5F + driftY;

        boolean isFireFamily = BendingStyleIds.FIRE.equals(this.bendingId)
                || BendingStyleIds.LIGHTNING.equals(this.bendingId)
                || BendingStyleIds.COMBUSTION.equals(this.bendingId);
        FireColor fireColor = isFireFamily ? getPlayerFireColor() : FireColor.DEFAULT;

        RenderSystem.enableBlend();
        // Subtle texture tint for FireKarma blue/golden variants
        if (isFireFamily && fireColor == FireColor.BLUE) {
            RenderSystem.setShaderColor(0.68F, 0.80F, 1.0F, 1.0F);
        } else if (isFireFamily && fireColor == FireColor.GOLDEN) {
            RenderSystem.setShaderColor(1.0F, 0.94F, 0.72F, 1.0F);
        } else {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }

        UUID effectiveBgId = this.avatarStateTabOpen ? BendingStyleIds.ENERGY : this.bendingId;
        ResourceLocation bgTex = AvatarUiTextures.getBendingBackgroundTexture(effectiveBgId);
        graphics.pose().pushPose();
        graphics.pose().translate(baseX, baseY, 0.0F);
        graphics.blit(bgTex, 0, 0, drawW, drawH, 0.0F, 0.0F, (int) bgW, (int) bgH, (int) bgW, (int) bgH);
        graphics.pose().popPose();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        // Element-specific translucent atmospheric gradient (alpha 0.25-0.42)
        int topGrad;
        int botGrad;
        if (BendingStyleIds.BLOOD.equals(this.bendingId)) {
            topGrad = 0x5A2A060E;
            botGrad = 0x6A580B18;
        } else if (BendingStyleIds.ICE.equals(this.bendingId)) {
            topGrad = 0x440D2A42;
            botGrad = 0x523E9BBF;
        } else if (BendingStyleIds.WATER.equals(this.bendingId)) {
            topGrad = 0x4C061C38;
            botGrad = 0x580C5A70;
        } else if (BendingStyleIds.LAVA.equals(this.bendingId)) {
            topGrad = 0x521E0C08;
            botGrad = 0x628A300C;
        } else if (BendingStyleIds.METAL.equals(this.bendingId)) {
            topGrad = 0x5018222C;
            botGrad = 0x5A485B6C;
        } else if (BendingStyleIds.SAND.equals(this.bendingId)) {
            topGrad = 0x48382810;
            botGrad = 0x568C6A2E;
        } else if (BendingStyleIds.EARTH.equals(this.bendingId)) {
            topGrad = 0x4C1E2816;
            botGrad = 0x583E4A24;
        } else if (isFireFamily) {
            if (fireColor == FireColor.BLUE) {
                topGrad = 0x58140E42;
                botGrad = 0x62124D8A;
            } else if (fireColor == FireColor.GOLDEN) {
                topGrad = 0x4E3E2204;
                botGrad = 0x5E9E6810;
            } else if (BendingStyleIds.LIGHTNING.equals(this.bendingId)) {
                topGrad = 0x520E1032;
                botGrad = 0x5C24568A;
            } else {
                topGrad = 0x54220806;
                botGrad = 0x626E1A0A;
            }
        } else if (BendingStyleIds.SPIRIT.equals(this.bendingId)) {
            topGrad = 0x460D2A38;
            botGrad = 0x542E8F8A;
        } else if (BendingStyleIds.AIR.equals(this.bendingId)) {
            topGrad = 0x3C4A7696;
            botGrad = 0x489CC4DA;
        } else if (BendingStyleIds.ENERGY.equals(this.bendingId)) {
            topGrad = 0x54081230;
            botGrad = 0x5C122652;
        } else {
            topGrad = 0x44101824;
            botGrad = 0x501C2A3A;
        }
        graphics.fillGradient(0, 0, this.width, this.height, topGrad, botGrad);

        // Energybending pulsing central white-gold cosmic aura
        if (BendingStyleIds.ENERGY.equals(effectiveBgId)) {
            float pulse = 0.5F + 0.5F * (float) Math.sin(timeSec * 1.8);
            int cx = this.width / 2;
            int cy = this.height / 2;
            int outerR = (int) (Math.min(this.width, this.height) * (0.34F + pulse * 0.04F));
            int innerR = (int) (outerR * 0.52F);
            int outerAlpha = (int) ((0.16F + pulse * 0.08F) * 255.0F) << 24;
            int innerAlpha = (int) ((0.22F + pulse * 0.10F) * 255.0F) << 24;
            graphics.fill(cx - outerR, cy - outerR / 2, cx + outerR, cy + outerR / 2, outerAlpha | 0x6CE6FF);
            graphics.fill(cx - innerR, cy - innerR / 2, cx + innerR, cy + innerR / 2, innerAlpha | 0xFFF3B8);
        }

        // Procedural animated elemental background particles (low alpha 0.25-0.45, behind all UI)
        renderBackgroundParticles(graphics, timeSec, isFireFamily, fireColor);
    }

    private void renderBackgroundParticles(GuiGraphics graphics, double timeSec, boolean isFireFamily, FireColor fireColor) {
        if (this.width <= 0 || this.height <= 0) {
            return;
        }
        boolean isWaterFamily = BendingStyleIds.WATER.equals(this.bendingId)
                || BendingStyleIds.ICE.equals(this.bendingId)
                || BendingStyleIds.BLOOD.equals(this.bendingId);
        boolean isAirFamily = BendingStyleIds.AIR.equals(this.bendingId)
                || BendingStyleIds.SPIRIT.equals(this.bendingId);
        boolean isEnergy = this.avatarStateTabOpen || BendingStyleIds.ENERGY.equals(this.bendingId);
        boolean isLava = BendingStyleIds.LAVA.equals(this.bendingId);

        int baseRgb;
        if (BendingStyleIds.BLOOD.equals(this.bendingId)) {
            baseRgb = 0xC8283A;
        } else if (BendingStyleIds.ICE.equals(this.bendingId)) {
            baseRgb = 0xC4F4FF;
        } else if (BendingStyleIds.WATER.equals(this.bendingId)) {
            baseRgb = 0x68E4FF;
        } else if (isLava) {
            baseRgb = 0xFF7B24;
        } else if (BendingStyleIds.METAL.equals(this.bendingId)) {
            baseRgb = 0xB8CBD8;
        } else if (BendingStyleIds.SAND.equals(this.bendingId)) {
            baseRgb = 0xEAD08A;
        } else if (BendingStyleIds.EARTH.equals(this.bendingId)) {
            baseRgb = 0xB4A86A;
        } else if (isFireFamily) {
            if (fireColor == FireColor.BLUE) {
                baseRgb = 0x52D8FF;
            } else if (fireColor == FireColor.GOLDEN) {
                baseRgb = 0xFFE27A;
            } else if (BendingStyleIds.LIGHTNING.equals(this.bendingId)) {
                baseRgb = 0x8CE8FF;
            } else {
                baseRgb = 0xFF8C32;
            }
        } else if (BendingStyleIds.SPIRIT.equals(this.bendingId)) {
            baseRgb = 0x7FFFE0;
        } else if (BendingStyleIds.AIR.equals(this.bendingId)) {
            baseRgb = 0xEEF8FF;
        } else if (isEnergy) {
            baseRgb = 0xFFF4B8;
        } else {
            baseRgb = 0xDCEEFF;
        }

        for (int i = 0; i < BG_PARTICLE_COUNT; i++) {
            // Deterministic pseudo-random seeds per particle (zero allocations)
            float s1 = ((i * 73 + 19) % 97) / 97.0F;
            float s2 = ((i * 41 + 31) % 89) / 89.0F;
            float speed = 0.045F + ((i * 17) % 10) * 0.008F;
            int size = 2 + (i % 3);

            int px;
            int py;
            float alpha;

            if (isEnergy) {
                // Orbiting twinkling cosmic starlight around center
                double angle = timeSec * (0.25 + s1 * 0.35) + i * 1.17;
                double radiusX = this.width * (0.12 + s2 * 0.34);
                double radiusY = this.height * (0.12 + s2 * 0.32);
                px = (int) (this.width * 0.5 + Math.cos(angle) * radiusX);
                py = (int) (this.height * 0.5 + Math.sin(angle) * radiusY);
                float twinkle = 0.5F + 0.5F * (float) Math.sin(timeSec * 2.6 + i * 1.9);
                alpha = 0.25F + twinkle * 0.20F;
                int rgb = (i % 2 == 0) ? 0xFFF4B8 : 0x7AEFFF;
                int argb = ((int) (alpha * 255.0F) << 24) | rgb;
                graphics.fill(px, py, px + size, py + size, argb);
                continue;
            } else if (isAirFamily) {
                // Horizontal gliding wind wisps & cloud streaks
                float prog = (float) ((s1 + timeSec * speed * 1.5) % 1.0);
                px = (int) (prog * (this.width + 40)) - 20;
                py = (int) (s2 * this.height + Math.sin(timeSec * 1.4 + i) * 10.0);
                alpha = 0.25F + 0.16F * (float) Math.sin(prog * Math.PI);
                int streakW = 8 + (i % 5) * 4;
                int argb = ((int) (alpha * 255.0F) << 24) | baseRgb;
                graphics.fill(px, py, px + streakW, py + Math.max(1, size - 1), argb);
                continue;
            } else if (isFireFamily || isLava) {
                // Rising glowing embers / sparks
                float prog = (float) ((s2 + timeSec * speed * 1.6) % 1.0);
                py = (int) ((1.0F - prog) * (this.height + 20)) - 10;
                px = (int) (s1 * this.width + Math.sin(timeSec * 2.2 + i * 1.3) * 14.0);
                alpha = 0.25F + 0.20F * (1.0F - prog);
            } else if (isWaterFamily) {
                // Gently rising bubbles / droplets
                float prog = (float) ((s2 + timeSec * speed * 0.95) % 1.0);
                py = (int) ((1.0F - prog) * (this.height + 20)) - 10;
                px = (int) (s1 * this.width + Math.sin(timeSec * 1.5 + i * 1.7) * 9.0);
                alpha = 0.25F + 0.18F * (float) Math.sin(prog * Math.PI);
            } else {
                // Earth / Metal / Sand: drifting stone dust & floating motes
                float progX = (float) ((s1 + timeSec * speed * 0.7) % 1.0);
                px = (int) (progX * (this.width + 20)) - 10;
                py = (int) (s2 * this.height + Math.cos(timeSec * 1.1 + i) * 12.0);
                alpha = 0.25F + 0.15F * (float) Math.sin(timeSec * 1.8 + i);
            }

            int argb = ((int) (Mth.clamp(alpha, 0.22F, 0.45F) * 255.0F) << 24) | baseRgb;
            graphics.fill(px, py, px + size, py + size, argb);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        boolean canSeeAvatarTab = hasAvatarStateTab();
        if (canSeeAvatarTab != this.lastAvatarTabVisible) {
            if (!canSeeAvatarTab) {
                this.avatarStateTabOpen = false;
            }
            rebuildComponents();
        }
        // 1. Unique animated elemental background + low-alpha particles strictly BEHIND all UI
        renderAnimatedElementalBackground(graphics, mouseX, mouseY);

        // 2. Top centered bold title
        graphics.drawCenteredString(this.font, formatTitle(), this.width / 2, 10, 0xFFFFFF);
        if (this.openWindow == null) {
            renderFireKarmaWidget(graphics, mouseX, mouseY);
        }

        // 3. Bottom bending style tabs
        this.tabHandler.draw(graphics, partialTicks, mouseX, mouseY);

        // 4. Ability cards, Avatar State tab panel, or detail window
        if (this.openWindow != null) {
            this.openWindow.draw(graphics, partialTicks, mouseX, mouseY, this.width, this.height, this.leftPos, this.topPos);
        } else if (this.avatarStateTabOpen) {
            renderAvatarStatePanel(graphics, mouseX, mouseY);
        } else {
            updateCardPositions();
            int viewportLeft = getCarouselViewportLeft();
            int viewportRight = viewportLeft + getCarouselViewportWidth();
            int scissorLeft = Math.max(0, viewportLeft + 6);
            int scissorRight = Math.min(this.width, viewportRight - 6);
            graphics.enableScissor(scissorLeft, 26, scissorRight, this.height - 34);
            for (AbilityCard card : this.cards) {
                card.draw(graphics, partialTicks, mouseX, mouseY);
            }
            graphics.disableScissor();

            int maxIdx = getMaxFirstVisibleIndex();
            if (maxIdx > 0) {
                int arrowY = this.height / 2 - 4;
                int leftArrowX = Math.max(10, viewportLeft - 10);
                int rightArrowX = Math.min(this.width - 10, viewportRight + 10);
                if (this.firstVisibleIndex > 0) {
                    graphics.drawCenteredString(this.font, ChatFormatting.BOLD + "<", leftArrowX, arrowY, 0xFFFFFF);
                }
                if (this.firstVisibleIndex < maxIdx) {
                    graphics.drawCenteredString(this.font, ChatFormatting.BOLD + ">", rightArrowX, arrowY, 0xFFFFFF);
                }
            }
        }
    }

    private void renderAvatarStatePanel(GuiGraphics graphics, int mouseX, int mouseY) {
        this.avatarButtons.clear();
        if (!hasAvatarStateTab()) {
            this.avatarStateTabOpen = false;
            return;
        }

        // Clean full-screen dark translucent overlay matching WindowAbility (no heavy blue boxes)
        graphics.fill(0, 0, this.width, this.height, 0x82000000);

        boolean active = this.minecraft != null && this.minecraft.player != null
                && AvatarStateHandler.isInAvatarState(this.minecraft.player);

        // Two open columns matching WindowAbility proportions (8%..92% width)
        int leftX = Math.max(24, (int) (this.width * 0.08F));
        int leftW = Math.max(130, (int) (this.width * 0.40F));
        int rightX = leftX + leftW + Math.max(18, (int) (this.width * 0.06F));
        int rightW = Math.max(130, this.width - rightX - Math.max(24, (int) (this.width * 0.08F)));
        int topY = Math.max(26, (int) (this.height * 0.11F));
        int bottomSafeY = this.height - 42;

        // =====================================================================
        // LEFT COLUMN: Title, Live Head+Eyes Preview (borderless), Description
        // =====================================================================
        String leftHeader = ChatFormatting.BOLD + I18n.get("avatar.state.tab.header");
        graphics.pose().pushPose();
        graphics.pose().translate(leftX, topY, 0.0F);
        float hdrScale = Math.min(1.20F, (float) leftW / Math.max(1, this.font.width(leftHeader)));
        graphics.pose().scale(hdrScale, hdrScale, 1.0F);
        graphics.drawString(this.font, leftHeader, 0, 0, 0xFFFFFF, true);
        graphics.pose().popPose();

        boolean eyesEnabled = ConfigClient.INSTANCE.avatarEyesEnabled.get();
        double offsetY = ConfigClient.INSTANCE.avatarEyesOffsetY.get();
        double spacing = ConfigClient.INSTANCE.avatarEyesSpacing.get();
        double eyeW = ConfigClient.INSTANCE.avatarEyesWidth.get();
        double eyeH = ConfigClient.INSTANCE.avatarEyesHeight.get();

        // Live 56x56 skin face + glowing eyes directly over the dark backdrop (no neon box)
        int headSize = 56;
        int headX = leftX;
        int headY = topY + 18;
        renderLiveHeadEyesPreview(graphics, headX, headY, headSize, eyesEnabled, offsetY, spacing, eyeW, eyeH);

        // Compact ON/OFF and Reset buttons cleanly next to the head preview
        int eyeBtnX = headX + headSize + 10;
        int eyeBtnW = Math.max(70, Math.min(110, leftX + leftW - eyeBtnX));
        String toggleLabel = I18n.get(eyesEnabled ? "avatar.state.tab.eyes_on" : "avatar.state.tab.eyes_off");
        this.avatarButtons.add(new PanelButton(eyeBtnX, headY + 6, eyeBtnW, 17, toggleLabel, eyesEnabled, () -> {
            ConfigClient.INSTANCE.avatarEyesEnabled.set(!ConfigClient.INSTANCE.avatarEyesEnabled.get());
            ConfigClient.SPEC.save();
        }));
        this.avatarButtons.add(new PanelButton(eyeBtnX, headY + 29, eyeBtnW, 17, I18n.get("avatar.state.tab.eyes_reset"), false, () -> {
            ConfigClient.INSTANCE.avatarEyesEnabled.set(true);
            ConfigClient.INSTANCE.avatarEyesOffsetY.set(0.0);
            ConfigClient.INSTANCE.avatarEyesSpacing.set(0.0);
            ConfigClient.INSTANCE.avatarEyesWidth.set(1.0);
            ConfigClient.INSTANCE.avatarEyesHeight.set(1.0);
            ConfigClient.SPEC.save();
        }));

        // Concise white/light-gray description below the head (matching WindowAbility paragraph style)
        int lineY = headY + headSize + 10;
        String[] descKeys = {
                "avatar.state.tab.desc.bonuses",
                "avatar.state.tab.desc.chi",
                "avatar.state.tab.desc.activation",
                "avatar.state.tab.desc.pulse"
        };
        for (String key : descKeys) {
            var wrapped = this.font.split(Component.translatable(key), leftW);
            for (var line : wrapped) {
                if (lineY + 9 > bottomSafeY) {
                    break;
                }
                graphics.drawString(this.font, line, leftX, lineY, 0xE6EAF0, true);
                lineY += 9;
            }
            lineY += 2;
        }

        // =====================================================================
        // RIGHT COLUMN: Minimalist Eye Steppers (top) + Status & Actions (bottom)
        // =====================================================================
        String rightHeader = ChatFormatting.BOLD + I18n.get("avatar.state.tab.eyes_title");
        graphics.pose().pushPose();
        graphics.pose().translate(rightX, topY, 0.0F);
        graphics.pose().scale(1.15F, 1.15F, 1.0F);
        graphics.drawString(this.font, rightHeader, 0, 0, 0xD8F4FF, true);
        graphics.pose().popPose();

        int ry = topY + 20;
        int stepW = Math.min(rightW, 185);
        ry = addEyeStepperRow(graphics, rightX, ry, stepW, I18n.get("avatar.state.tab.eye_offset_y"), offsetY, -4.0, 4.0, 0.25,
                v -> ConfigClient.INSTANCE.avatarEyesOffsetY.set(v));
        ry = addEyeStepperRow(graphics, rightX, ry, stepW, I18n.get("avatar.state.tab.eye_spacing"), spacing, -2.0, 2.0, 0.25,
                v -> ConfigClient.INSTANCE.avatarEyesSpacing.set(v));
        ry = addEyeStepperRow(graphics, rightX, ry, stepW, I18n.get("avatar.state.tab.eye_width"), eyeW, 0.5, 3.0, 0.1,
                v -> ConfigClient.INSTANCE.avatarEyesWidth.set(v));
        ry = addEyeStepperRow(graphics, rightX, ry, stepW, I18n.get("avatar.state.tab.eye_height"), eyeH, 0.5, 3.0, 0.1,
                v -> ConfigClient.INSTANCE.avatarEyesHeight.set(v));

        // Status line + two simple action buttons cleanly spaced below
        int statusY = Math.min(bottomSafeY - 76, ry + 8);
        String statusText = I18n.get(active ? "avatar.state.tab.status_active" : "avatar.state.tab.status_ready");
        graphics.drawString(this.font, statusText, rightX, statusY, active ? 0x70FFA8 : 0xB8C8D4, true);

        int actY = statusY + 13;
        String toggleStateLabel = I18n.get(active ? "avatar.state.tab.btn_deactivate" : "avatar.state.tab.btn_activate");
        this.avatarButtons.add(new PanelButton(rightX, actY, stepW, 18, toggleStateLabel, active,
                () -> AvatarNetwork.sendToServer(PacketSToggleAvatarState.INSTANCE)));

        // Minimalist mod-style translucent buttons (thin 1px border, no neon glow)
        for (PanelButton btn : this.avatarButtons) {
            boolean hover = btn.isHovered(mouseX, mouseY);
            int border = btn.accent()
                    ? (hover ? 0xDD96EAFF : 0xAA5EC8E6)
                    : (hover ? 0xCCFFFFFF : 0x77AAAAAA);
            int fill = btn.accent()
                    ? (hover ? 0x881A4C66 : 0x66103246)
                    : (hover ? 0x77323A44 : 0x5512161C);
            graphics.fill(btn.x() - 1, btn.y() - 1, btn.x() + btn.w() + 1, btn.y() + btn.h() + 1, border);
            graphics.fill(btn.x(), btn.y(), btn.x() + btn.w(), btn.y() + btn.h(), fill);
            int textW = this.font.width(btn.label());
            graphics.drawString(this.font, btn.label(), btn.x() + (btn.w() - textW) / 2, btn.y() + (btn.h() - 8) / 2, 0xF5F8FA, true);
        }
    }

    private void renderLiveHeadEyesPreview(
            GuiGraphics graphics,
            int x,
            int y,
            int size,
            boolean eyesEnabled,
            double offsetY,
            double spacing,
            double eyeW,
            double eyeH
    ) {
        // Subtle 1px drop shadow only (no heavy frame)
        graphics.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0x66000000);

        if (this.minecraft != null && this.minecraft.player != null) {
            ResourceLocation skin = this.minecraft.player.getSkin().texture();
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            // Base face (u=8, v=8, 8x8 on 64x64 skin) + Hat overlay (u=40, v=8, 8x8)
            graphics.blit(skin, x, y, size, size, 8.0F, 8.0F, 8, 8, 64, 64);
            graphics.blit(skin, x, y, size, size, 40.0F, 8.0F, 8, 8, 64, 64);
        }

        if (!eyesEnabled) {
            return;
        }

        // Exact 1:1 pixel math matching RenderLayerAvatarEyes.java (8x8 head pixels)
        float pxScale = size / 8.0F;
        float centerY = (float) (4.5 - offsetY);
        float halfH = (float) (0.5 * eyeH);
        float halfW = (float) (1.0 * eyeW);
        float eyeOffsetX = (float) (2.0 + spacing * 0.5);

        float[] centersX = {4.0F - eyeOffsetX, 4.0F + eyeOffsetX};
        graphics.enableScissor(x, y, x + size, y + size);
        for (float cx : centersX) {
            int ex0 = x + Math.round((cx - halfW) * pxScale);
            int ex1 = x + Math.round((cx + halfW) * pxScale);
            int ey0 = y + Math.round((centerY - halfH) * pxScale);
            int ey1 = y + Math.round((centerY + halfH) * pxScale);
            if (ex1 <= ex0) ex1 = ex0 + 1;
            if (ey1 <= ey0) ey1 = ey0 + 1;

            graphics.fill(ex0 - 1, ey0 - 1, ex1 + 1, ey1 + 1, 0x994CE6FF);
            graphics.fill(ex0, ey0, ex1, ey1, 0xFFDCFCFF);
        }
        graphics.disableScissor();
    }

    private int addEyeStepperRow(GuiGraphics graphics, int x, int y, int w, String label,
                                 double value, double min, double max, double step,
                                 java.util.function.DoubleConsumer setter) {
        String valText = String.format(Locale.ROOT, "%.2f", value);
        graphics.drawString(this.font, label, x, y + 4, 0xE4E8EE, true);
        int btnS = 14;
        int plusX = x + w - btnS;
        int valW = 32;
        int minusX = plusX - valW - btnS - 4;
        graphics.drawCenteredString(this.font, valText, minusX + btnS + 2 + valW / 2, y + 4, 0xFFFFFF);

        this.avatarButtons.add(new PanelButton(minusX, y, btnS, 15, "-", false, () -> {
            double next = Math.round(Mth.clamp(value - step, min, max) * 100.0) / 100.0;
            setter.accept(next);
            ConfigClient.SPEC.save();
        }));
        this.avatarButtons.add(new PanelButton(plusX, y, btnS, 15, "+", false, () -> {
            double next = Math.round(Mth.clamp(value + step, min, max) * 100.0) / 100.0;
            setter.accept(next);
            ConfigClient.SPEC.save();
        }));
        return y + 20;
    }

    private boolean isKarmaWidgetVisible() {
        if (this.minecraft == null || this.minecraft.player == null || this.avatarStateTabOpen) {
            return false;
        }
        return FireKarmaHandler.isFireStyle(this.bendingId);
    }

    private int getKarmaWidgetX() {
        return this.width - 82;
    }

    private int getKarmaWidgetY() {
        return 6;
    }

    private boolean isMouseOverKarmaWidget(double mouseX, double mouseY) {
        int x = getKarmaWidgetX();
        int y = getKarmaWidgetY();
        return mouseX >= x && mouseX <= x + 76 && mouseY >= y && mouseY <= y + 16;
    }

    private void renderFireKarmaWidget(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!isKarmaWidgetVisible() || this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        BendingData data = BendingData.get(this.minecraft.player);
        if (data == null) {
            return;
        }
        int karma = Mth.clamp(data.getMiscData().getFireKarma(), FireKarmaHandler.MIN_KARMA, FireKarmaHandler.MAX_KARMA);
        FireColor color = FireKarmaHandler.getFireColor(data);
        boolean hover = isMouseOverKarmaWidget(mouseX, mouseY);

        int x = getKarmaWidgetX();
        int y = getKarmaWidgetY();
        int w = 76;
        int h = 16;

        // Minimal translucent pill (no heavy frame)
        graphics.fill(x, y, x + w, y + h, hover ? 0x88141216 : 0x55100E12);

        // Compact 14x14 Yin-Yang flame medallion
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, hover ? 1.0F : 0.92F);
        graphics.blit(FIRE_KARMA_ICON, x + 1, y + 1, 14, 14, 0.0F, 0.0F, 64, 64, 64, 64);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        // Compact 3-zone thin bar (56x3) + small numeric value on hover or right-aligned
        int barX = x + 18;
        int barW = 54;
        int barY = y + 10;
        int barH = 3;

        String valStr = (karma > 0 ? "+" : "") + karma;
        int valCol = switch (color) {
            case BLUE -> 0xFF5CE1FF;
            case GOLDEN -> 0xFFFFDF59;
            default -> 0xFFFF9B47;
        };
        graphics.pose().pushPose();
        graphics.pose().translate(barX + barW - this.font.width(valStr) * 0.75F, y + 2, 0.0F);
        graphics.pose().scale(0.75F, 0.75F, 1.0F);
        graphics.drawString(this.font, valStr, 0, 0, valCol, true);
        graphics.pose().popPose();

        int segBlueW = Math.round(barW * 0.30F);
        int segGoldStart = barX + Math.round(barW * 0.70F);
        graphics.fill(barX, barY, barX + segBlueW, barY + barH, 0xCC1E8EC8);
        graphics.fill(barX + segBlueW, barY, segGoldStart, barY + barH, 0xCCBF5B1C);
        graphics.fill(segGoldStart, barY, barX + barW, barY + barH, 0xCCD9A626);

        float norm = (karma - FireKarmaHandler.MIN_KARMA) / (float) (FireKarmaHandler.MAX_KARMA - FireKarmaHandler.MIN_KARMA);
        int markerX = barX + Mth.clamp(Math.round(norm * (barW - 1)), 0, barW - 1);
        graphics.fill(markerX, barY - 1, markerX + 1, barY + barH + 1, 0xFFFFFFFF);
    }

    private List<Component> buildKarmaTooltip() {
        List<Component> lines = new ArrayList<>();
        if (this.minecraft == null || this.minecraft.player == null) {
            return lines;
        }
        BendingData data = BendingData.get(this.minecraft.player);
        if (data == null) {
            return lines;
        }
        int karma = Mth.clamp(data.getMiscData().getFireKarma(), FireKarmaHandler.MIN_KARMA, FireKarmaHandler.MAX_KARMA);
        FireColor color = FireKarmaHandler.getFireColor(data);
        String sign = karma > 0 ? "+" : "";
        ChatFormatting fmt = switch (color) {
            case BLUE -> ChatFormatting.AQUA;
            case GOLDEN -> ChatFormatting.GOLD;
            default -> ChatFormatting.YELLOW;
        };
        lines.add(Component.literal(ChatFormatting.BOLD + I18n.get("avatar.karma.title", sign + karma)));
        lines.add(Component.literal(fmt + I18n.get(color.getTranslationKey())));
        String bonusKey = switch (color) {
            case BLUE -> "avatar.karma.bonus.blue";
            case GOLDEN -> "avatar.karma.bonus.golden";
            default -> "avatar.karma.bonus.default";
        };
        lines.add(Component.literal(ChatFormatting.GRAY + I18n.get(bonusKey)));
        lines.add(Component.literal(ChatFormatting.DARK_GRAY + I18n.get("avatar.karma.thresholds")));
        return lines;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.render(graphics, mouseX, mouseY, partialTicks);
        if (this.openWindow != null) {
            List<Component> treeTip = this.openWindow.getTreeTooltip(mouseX, mouseY);
            if (treeTip != null && !treeTip.isEmpty()) {
                graphics.renderTooltip(this.font, treeTip, Optional.empty(), mouseX, mouseY);
            } else {
                this.renderTooltip(graphics, mouseX, mouseY);
            }
        } else if (isKarmaWidgetVisible() && isMouseOverKarmaWidget(mouseX, mouseY)) {
            graphics.renderTooltip(this.font, buildKarmaTooltip(), Optional.empty(), mouseX, mouseY);
        } else if (!this.avatarStateTabOpen && mouseX >= 16 && mouseX <= this.width - 16) {
            for (AbilityCard card : this.cards) {
                if (card.isMouseHover(mouseX, mouseY)) {
                    List<Component> tip = buildCardTooltip(card.getAbility());
                    graphics.renderTooltip(this.font, tip, Optional.empty(), mouseX, mouseY);
                    break;
                }
            }
        }
    }

    private List<Component> buildCardTooltip(Ability ability) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(ChatFormatting.BOLD + I18n.get("avatar.ability." + ability.getName())));
        if (this.minecraft != null && this.minecraft.player != null) {
            BendingData data = BendingData.get(this.minecraft.player);
            if (data != null) {
                AbilityData ad = data.getAbilityData(ability.getName());
                if (ad.isLocked() && !this.minecraft.player.isCreative()) {
                    lines.add(Component.literal(ChatFormatting.RED + I18n.get("avatar.ui.locked")));
                    if (ConfigSkills.isHardcoreCanonUnlock()) {
                        lines.add(Component.literal(ChatFormatting.GOLD + I18n.get("avatar.hardcore.gui_hint")));
                    }
                } else {
                    lines.add(Component.literal(ChatFormatting.GREEN + "Lv. " + (ad.getLevel() + 1) + " (" + (int) ad.getXp() + "%)"));
                }
            }
        }
        return lines;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.openWindow == null && !this.avatarStateTabOpen && Math.abs(scrollY) > 0.01) {
            stepCarousel(scrollY > 0 ? -1 : 1);
            updateCardPositions();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.openWindow != null) {
            if (this.openWindow.handleClick(mouseX, mouseY, button)) {
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        int arrowY = this.height / 2;
        int viewportLeft = getCarouselViewportLeft();
        int viewportRight = viewportLeft + getCarouselViewportWidth();
        if (button == 0 && !this.avatarStateTabOpen && Math.abs(mouseY - arrowY) <= 24) {
            if (mouseX <= Math.max(24, viewportLeft + 6) && this.firstVisibleIndex > 0) {
                stepCarousel(-1);
                updateCardPositions();
                return true;
            }
            if (mouseX >= Math.min(this.width - 24, viewportRight - 6) && this.firstVisibleIndex < getMaxFirstVisibleIndex()) {
                stepCarousel(1);
                updateCardPositions();
                return true;
            }
        }

        if (this.tabHandler.click(mouseX, mouseY, button)) {
            return true;
        }

        if (this.avatarStateTabOpen) {
            if (button == 0) {
                for (PanelButton btn : this.avatarButtons) {
                    if (btn.isHovered(mouseX, mouseY)) {
                        btn.action().run();
                        return true;
                    }
                }
            }
            return true;
        }

        if (mouseX >= viewportLeft + 6 && mouseX <= viewportRight - 6) {
            for (AbilityCard card : this.cards) {
                if (card.isMouseHover(mouseX, mouseY) && card.click(button)) {
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.openWindow != null) {
            if (this.openWindow.isEditingKeybind()) {
                return this.openWindow.keyPressed(keyCode, scanCode, modifiers);
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
                closeWindow();
                return true;
            }
            if (this.openWindow.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (this.avatarStateTabOpen && keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.avatarStateTabOpen = false;
            rebuildComponents();
            return true;
        }
        if (this.avatarStateTabOpen) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_A) {
            stepCarousel(-1);
            updateCardPositions();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT || keyCode == GLFW.GLFW_KEY_D) {
            stepCarousel(1);
            updateCardPositions();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
