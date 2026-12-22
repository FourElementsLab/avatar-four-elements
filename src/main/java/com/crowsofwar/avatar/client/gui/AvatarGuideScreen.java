package com.crowsofwar.avatar.client.gui;

import java.util.ArrayList;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketSOpenUnlockGui;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.common.ElementalResonanceHandler;
import com.crowsofwar.avatar.config.ConfigStats;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.MiscData;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * Clean parchment-styled in-game guidebook ("Сувій Аватара") with 4 sections:
 * 1. Elements & Sub-Elements (+ exact HardcoreUnlockHandler conditions)
 * 2. Elemental Combo Reactions
 * 3. Celestial Events & Fire Karma
 * 4. Ancient Energy Sanctuary (Lion Turtle Altar & Spirit Clash)
 */
public class AvatarGuideScreen extends Screen {
    private static final int MAX_BOOK_W = 368;
    private static final int MAX_BOOK_H = 232;

    private static final String[] TAB_KEYS = {
            "avatar.guide.tab.start",
            "avatar.guide.tab.elements",
            "avatar.guide.tab.combos",
            "avatar.guide.tab.celestial",
            "avatar.guide.tab.energy"
    };

    private static final String[][] SECTION_ENTRY_KEYS = {
            {
                    "avatar.guide.start.step1",
                    "avatar.guide.start.step2",
                    "avatar.guide.start.step3",
                    "avatar.guide.start.step4"
            },
            {
                    "avatar.guide.elements.water",
                    "avatar.guide.elements.water_moisture",
                    "avatar.guide.elements.earth",
                    "avatar.guide.elements.fire",
                    "avatar.guide.elements.air",
                    "avatar.guide.elements.ice",
                    "avatar.guide.elements.blood",
                    "avatar.guide.elements.sand",
                    "avatar.guide.elements.metal",
                    "avatar.guide.elements.lava",
                    "avatar.guide.elements.lightning",
                    "avatar.guide.elements.combustion",
                    "avatar.guide.elements.spirit",
                    "avatar.guide.elements.energy"
            },
            {
                    "avatar.guide.combos.steam",
                    "avatar.guide.combos.electro",
                    "avatar.guide.combos.sandstorm",
                    "avatar.guide.combos.firestorm",
                    "avatar.guide.combos.magma",
                    "avatar.guide.combos.tip"
            },
            {
                    "avatar.guide.celestial.full_moon",
                    "avatar.guide.celestial.eclipse",
                    "avatar.guide.celestial.comet",
                    "avatar.guide.karma.blue",
                    "avatar.guide.karma.golden",
                    "avatar.guide.karma.how"
            },
            {
                    "avatar.guide.energy.altar",
                    "avatar.guide.energy.unlock",
                    "avatar.guide.energy.beam",
                    "avatar.guide.energy.clash",
                    "avatar.guide.energy.restore"
            }
    };

    private int bookW = MAX_BOOK_W;
    private int bookH = MAX_BOOK_H;
    private int activeTab = 0;
    private double scrollOffset = 0.0;
    private double targetScroll = 0.0;
    private int maxScroll = 0;
    private final List<FormattedCharSequence> cachedLines = new ArrayList<>();
    private Button awakenButton;
    private int resonanceBlockHeight = 0;
    private int avatarStateBlockHeight = 0;

    public AvatarGuideScreen() {
        super(Component.translatable("avatar.guide.title"));
    }

    @Override
    protected void init() {
        super.init();
        this.bookW = Math.max(260, Math.min(MAX_BOOK_W, this.width - 20));
        this.bookH = Math.max(180, Math.min(MAX_BOOK_H, this.height - 20));

        int left = (this.width - this.bookW) / 2;
        int top = (this.height - this.bookH) / 2;

        int tabAreaX = left + 10;
        int tabAreaW = this.bookW - 20;
        int gap = 3;
        int tabW = (tabAreaW - gap * (TAB_KEYS.length - 1)) / TAB_KEYS.length;

        for (int i = 0; i < TAB_KEYS.length; i++) {
            final int tabIdx = i;
            int tx = tabAreaX + i * (tabW + gap);
            int w = (i == TAB_KEYS.length - 1) ? (tabAreaX + tabAreaW - tx) : tabW;
            this.addRenderableWidget(Button.builder(Component.translatable(TAB_KEYS[i]), btn -> {
                this.activeTab = tabIdx;
                this.scrollOffset = 0.0;
                this.targetScroll = 0.0;
                rebuildLines();
            }).bounds(tx, top + 28, w, 18).build());
        }

        // Scroll Up / Down / Done buttons
        this.addRenderableWidget(Button.builder(Component.literal("▲"), btn -> {
            this.targetScroll = Mth.clamp(this.targetScroll - 36.0, 0.0, this.maxScroll);
        }).bounds(left + this.bookW - 26, top + 54, 16, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("▼"), btn -> {
            this.targetScroll = Mth.clamp(this.targetScroll + 36.0, 0.0, this.maxScroll);
        }).bounds(left + this.bookW - 26, top + this.bookH - 44, 16, 18).build());

        this.awakenButton = this.addRenderableWidget(Button.builder(Component.translatable("avatar.guide.start.awaken_btn"), btn -> {
            AvatarNetwork.sendToServer(new PacketSOpenUnlockGui());
            this.onClose();
        }).bounds(left + 12, top + this.bookH - 22, 118, 18).build());

        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), btn -> this.onClose())
                .bounds(left + this.bookW / 2 - 42, top + this.bookH - 22, 84, 18).build());

        rebuildLines();
    }

    private void rebuildLines() {
        this.cachedLines.clear();
        int contentLeft = 10;
        int contentRight = this.bookW - 30;
        int innerTextW = Math.max(80, (contentRight - contentLeft) - 14);
        boolean hasElement = false;
        if (this.activeTab == 0 && this.minecraft != null && this.minecraft.player != null) {
            BendingData data = BendingData.get(this.minecraft.player);
            if (data != null && !data.getAllBendingIds().isEmpty()) {
                hasElement = true;
                UUID primaryId = data.getActiveBendingId() != null
                        ? data.getActiveBendingId()
                        : data.getAllBendingIds().get(0);
                BendingStyle primary = BendingStyles.get(primaryId);
                UUID oppId = getOppositeId(primaryId);
                BendingStyle opp = oppId != null ? BendingStyles.get(oppId) : null;
                if (primary != null) {
                    Component primaryName = Component.translatable("avatar." + primary.getName());
                    this.cachedLines.addAll(this.font.split(
                            Component.translatable("avatar.guide.start.status_primary", primaryName), innerTextW));
                    if (opp != null) {
                        Component oppName = Component.translatable("avatar." + opp.getName());
                        this.cachedLines.addAll(this.font.split(
                                Component.translatable("avatar.guide.start.status_opposite", oppName), innerTextW));
                    }
                    this.cachedLines.add(FormattedCharSequence.EMPTY);
                }
            } else {
                this.cachedLines.addAll(this.font.split(
                        Component.translatable("avatar.guide.start.no_element"), innerTextW));
                this.cachedLines.add(FormattedCharSequence.EMPTY);
            }
        }
        if (this.awakenButton != null) {
            this.awakenButton.visible = (this.activeTab == 0 && !hasElement);
        }
        for (String key : SECTION_ENTRY_KEYS[this.activeTab]) {
            Component text = Component.translatable(key);
            this.cachedLines.addAll(this.font.split(text, innerTextW));
            this.cachedLines.add(FormattedCharSequence.EMPTY);
        }
        this.resonanceBlockHeight = 0;
        this.avatarStateBlockHeight = 0;
        if (this.activeTab == 0 && hasElement) {
            if (ElementalResonanceHandler.isEnabled()) {
                this.resonanceBlockHeight = 122; // Header + 4 compact 26px elemental resonance rows + divider
            }
            this.avatarStateBlockHeight = 62; // Level + stress bar + timers + trial summary + divider
        }
        int lineStep = this.font.lineHeight + 2;
        int totalH = this.resonanceBlockHeight + this.avatarStateBlockHeight + this.cachedLines.size() * lineStep;
        int viewH = (this.bookH - 26) - 52 - 10;
        this.maxScroll = Math.max(0, totalH - viewH);
        this.targetScroll = Mth.clamp(this.targetScroll, 0.0, this.maxScroll);
        this.scrollOffset = Mth.clamp(this.scrollOffset, 0.0, this.maxScroll);
    }

    private static UUID getOppositeId(UUID id) {
        if (BendingStyleIds.AIR.equals(id)) return BendingStyleIds.EARTH;
        if (BendingStyleIds.EARTH.equals(id)) return BendingStyleIds.AIR;
        if (BendingStyleIds.FIRE.equals(id)) return BendingStyleIds.WATER;
        if (BendingStyleIds.WATER.equals(id)) return BendingStyleIds.FIRE;
        return null;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.maxScroll > 0) {
            this.targetScroll = Mth.clamp(this.targetScroll - scrollY * 22.0, 0.0, this.maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /**
     * Blurs ONLY the game world behind the screen once, then renders the crisp parchment panel
     * behind all buttons and text so nothing in the GUI is ever blurred.
     */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);

        int left = (this.width - this.bookW) / 2;
        int top = (this.height - this.bookH) / 2;

        // Outer ornate wooden/gold border
        graphics.fill(left - 3, top - 3, left + this.bookW + 3, top + this.bookH + 3, 0xFF4A3219);
        graphics.fill(left - 1, top - 1, left + this.bookW + 1, top + this.bookH + 1, 0xFFD4A64A);
        // Warm ancient parchment body
        graphics.fill(left, top, left + this.bookW, top + this.bookH, 0xFFF4E6C3);
        // Header bar
        graphics.fill(left + 6, top + 6, left + this.bookW - 6, top + 24, 0xFFE3CEA0);
        // Content parchment inner panel
        int contentLeft = left + 10;
        int contentTop = top + 52;
        int contentRight = left + this.bookW - 30;
        int contentBottom = top + this.bookH - 26;
        graphics.fill(contentLeft, contentTop, contentRight, contentBottom, 0xFFFBF2DC);
        graphics.fill(contentLeft, contentTop, contentRight, contentTop + 1, 0xFFC4A870);
        graphics.fill(contentLeft, contentBottom - 1, contentRight, contentBottom, 0xFFC4A870);
        graphics.fill(contentLeft, contentTop, contentLeft + 1, contentBottom, 0xFFC4A870);
        graphics.fill(contentRight - 1, contentTop, contentRight, contentBottom, 0xFFC4A870);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Smooth scroll interpolation
        if (Math.abs(this.targetScroll - this.scrollOffset) < 0.25) {
            this.scrollOffset = this.targetScroll;
        } else {
            this.scrollOffset += (this.targetScroll - this.scrollOffset) * 0.35;
        }

        // super.render() calls renderBackground() ONCE first (world blur + parchment), then renders all crisp widgets
        super.render(graphics, mouseX, mouseY, partialTick);

        int left = (this.width - this.bookW) / 2;
        int top = (this.height - this.bookH) / 2;

        // Crisp title without shadow on the warm header bar
        int titleW = this.font.width(this.title);
        graphics.drawString(this.font, this.title, left + (this.bookW - titleW) / 2, top + 11, 0xFF4A2B0C, false);
        if (this.activeTab == 0) {
            graphics.blit(AvatarUiTextures.RANDOM_DESTINY_ICON, left + 10, top + 7, 16, 16, 0, 0, 16, 16, 16, 16);
        }

        // Active tab underline accent
        int tabAreaX = left + 10;
        int tabAreaW = this.bookW - 20;
        int gap = 3;
        int tabW = (tabAreaW - gap * (TAB_KEYS.length - 1)) / TAB_KEYS.length;
        int ax = tabAreaX + this.activeTab * (tabW + gap);
        int aw = (this.activeTab == TAB_KEYS.length - 1) ? (tabAreaX + tabAreaW - ax) : tabW;
        graphics.fill(ax, top + 46, ax + aw, top + 49, 0xFF28A8D8);

        // Clipped scrollable text content strictly inside the inner parchment box
        int contentLeft = left + 10;
        int contentTop = top + 52;
        int contentRight = left + this.bookW - 30;
        int contentBottom = top + this.bookH - 26;

        graphics.enableScissor(contentLeft + 3, contentTop + 3, contentRight - 3, contentBottom - 3);
        int y = contentTop + 6 - (int) Math.round(this.scrollOffset);
        if (this.activeTab == 0 && this.minecraft != null && this.minecraft.player != null) {
            int panelW = (contentRight - contentLeft) - 14;
            if (this.resonanceBlockHeight > 0) {
                renderResonancePanel(graphics, contentLeft + 7, y, panelW);
                y += this.resonanceBlockHeight;
            }
            if (this.avatarStateBlockHeight > 0) {
                renderAvatarStatePanel(graphics, contentLeft + 7, y, panelW);
                y += this.avatarStateBlockHeight;
            }
        }
        int lineStep = this.font.lineHeight + 2;
        for (FormattedCharSequence line : this.cachedLines) {
            if (y + lineStep >= contentTop + 2 && y <= contentBottom - 2) {
                graphics.drawString(this.font, line, contentLeft + 7, y, 0xFF2D1E0E, false);
            }
            y += lineStep;
        }
        graphics.disableScissor();

        // Scrollbar track & thumb between ▲ and ▼ buttons
        if (this.maxScroll > 0) {
            int trackX = left + this.bookW - 20;
            int trackTop = top + 74;
            int trackBottom = top + this.bookH - 46;
            int trackH = Math.max(12, trackBottom - trackTop);
            graphics.fill(trackX, trackTop, trackX + 4, trackBottom, 0xFFD9C598);
            int thumbH = Math.max(14, (int) (trackH * (trackH / (double) (trackH + this.maxScroll))));
            int thumbY = trackTop + (int) ((trackH - thumbH) * (this.scrollOffset / this.maxScroll));
            graphics.fill(trackX, thumbY, trackX + 4, thumbY + thumbH, 0xFF8C6239);
        }
    }

    private void renderResonancePanel(GuiGraphics graphics, int x, int y, int width) {
        BendingData data = BendingData.get(this.minecraft.player);
        if (data == null) {
            return;
        }
        MiscData misc = data.getMiscData();
        float threshold = ElementalResonanceHandler.getRequiredThreshold(data);
        int primaryIdx = ElementalResonanceHandler.getPrimaryElementIndex(data);
        int oppositeIdx = primaryIdx >= 0 ? ElementalResonanceHandler.getOppositeIndex(primaryIdx) : -1;
        boolean asym = ConfigStats.INSTANCE.enableElementAsymmetry.get();

        graphics.drawString(this.font, Component.translatable("avatar.guide.resonance.header"), x, y, 0xFF4A2B0C, false);
        int rowY = y + 12;

        String[] tipKeys = {
                "avatar.guide.resonance.tip.air",
                "avatar.guide.resonance.tip.water",
                "avatar.guide.resonance.tip.earth",
                "avatar.guide.resonance.tip.fire"
        };
        int[] barColors = {
                0xFFD4C18A, // Air warm cream-gold
                0xFF2FA4DF, // Water cyan-blue
                0xFF6BA336, // Earth moss-green
                0xFFE05218  // Fire flame-orange
        };

        for (int i = 0; i < 4; i++) {
            UUID elemId = ElementalResonanceHandler.BASE_ELEMENTS[i];
            boolean unlocked = data.hasBendingId(elemId);
            BendingStyle style = BendingStyles.get(elemId);
            String styleName = style != null ? style.getName() : "airbending";

            // Native 16x16 tab icon
            graphics.blit(AvatarUiTextures.getBendingTabTexture(elemId), x, rowY + 1, 16, 16, 0, 0, 16, 16, 16, 16);

            int textX = x + 20;
            int barW = Math.max(60, width - 22);
            Component elemLabel = Component.translatable("avatar." + styleName);
            String labelStr = elemLabel.getString();
            if (!unlocked && asym && i == oppositeIdx) {
                labelStr = labelStr + " " + Component.translatable("avatar.guide.resonance.opposite_tag").getString();
            }

            // Right-aligned status/percentage
            String statusStr;
            int statusColor;
            float ratio;
            if (unlocked) {
                statusStr = Component.translatable("avatar.guide.resonance.unlocked").getString();
                statusColor = 0xFF267326;
                ratio = 1.0F;
            } else {
                float cur = misc.getResonance(i);
                ratio = Mth.clamp(cur / Math.max(1.0F, threshold), 0.0F, 1.0F);
                statusStr = Math.round(ratio * 100.0F) + "%";
                statusColor = 0xFF5A3E1E;
            }

            graphics.drawString(this.font, labelStr, textX, rowY, 0xFF2D1E0E, false);
            int sw = this.font.width(statusStr);
            graphics.drawString(this.font, statusStr, x + width - sw, rowY, statusColor, false);

            // Crisp Minecraft-style pixel progress bar (5px tall with dark outline)
            int barY = rowY + 10;
            graphics.fill(textX, barY, textX + barW, barY + 5, 0xFF3A2A1A);
            graphics.fill(textX + 1, barY + 1, textX + barW - 1, barY + 4, 0xFFE6D5B0);
            int fillW = (int) ((barW - 2) * ratio);
            if (fillW > 0) {
                graphics.fill(textX + 1, barY + 1, textX + 1 + fillW, barY + 4, unlocked ? 0xFF4CA64C : barColors[i]);
            }

            // Compact 1-line gameplay tip below bar
            if (!unlocked) {
                String tip = Component.translatable(tipKeys[i]).getString();
                if (this.font.width(tip) > barW) {
                    tip = this.font.plainSubstrByWidth(tip, barW - 6) + "...";
                }
                graphics.drawString(this.font, tip, textX, barY + 6, 0xFF6B5335, false);
            }
            rowY += 26;
        }
        // Subtle parchment divider line
        graphics.fill(x, rowY + 1, x + width, rowY + 2, 0xFFC4A870);
    }

    private void renderAvatarStatePanel(GuiGraphics graphics, int x, int y, int width) {
        if (this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        BendingData data = BendingData.get(this.minecraft.player);
        if (data == null) {
            return;
        }
        MiscData misc = data.getMiscData();
        int level = misc.getAvatarStateLevel();
        float stress = Mth.clamp(misc.getAvatarStress(), 0.0F, 100.0F);
        int burnoutTicks = misc.getAvatarBurnoutTicks();
        int cooldownTicks = misc.getAvatarStateCooldownTicks();

        String levelKey = switch (level) {
            case AvatarStateHandler.LEVEL_CONTROLLED -> "avatar.guide.avatar_state.level_controlled";
            case AvatarStateHandler.LEVEL_UNCONTROLLED -> "avatar.guide.avatar_state.level_uncontrolled";
            default -> "avatar.guide.avatar_state.level_locked";
        };
        int levelColor = switch (level) {
            case AvatarStateHandler.LEVEL_CONTROLLED -> 0xFF1F6E8C;
            case AvatarStateHandler.LEVEL_UNCONTROLLED -> 0xFF9C2F1E;
            default -> 0xFF5A4632;
        };

        graphics.drawString(this.font, Component.translatable("avatar.guide.avatar_state.header"), x, y, 0xFF4A2B0C, false);
        String lvlStr = Component.translatable(levelKey).getString();
        int lw = this.font.width(lvlStr);
        graphics.drawString(this.font, lvlStr, x + width - lw, y, levelColor, false);

        // Stress progress bar (changes color at >=70% and >=90%)
        int rowY = y + 12;
        String stressLabel = Component.translatable("avatar.guide.avatar_state.stress", Math.round(stress)).getString();
        graphics.drawString(this.font, stressLabel, x, rowY, 0xFF2D1E0E, false);

        int barY = rowY + 10;
        int barW = Math.max(60, width);
        int stressColor = stress >= 90.0F ? 0xFFC62828 : (stress >= 70.0F ? 0xFFE67E22 : 0xFFD4A024);
        graphics.fill(x, barY, x + barW, barY + 5, 0xFF3A2A1A);
        graphics.fill(x + 1, barY + 1, x + barW - 1, barY + 4, 0xFFE6D5B0);
        int fillW = (int) ((barW - 2) * (stress / 100.0F));
        if (fillW > 0) {
            graphics.fill(x + 1, barY + 1, x + 1 + fillW, barY + 4, stressColor);
        }

        // Timers (burnout / cooldown in MM:SS) or Level 1 -> Level 2 mastery trial progress
        int infoY = barY + 8;
        if (burnoutTicks > 0) {
            String t = formatTicksMmSs(burnoutTicks);
            graphics.drawString(this.font, Component.translatable("avatar.guide.avatar_state.burnout", t), x, infoY, 0xFF9C2F1E, false);
        } else if (cooldownTicks > 0) {
            String t = formatTicksMmSs(cooldownTicks);
            graphics.drawString(this.font, Component.translatable("avatar.guide.avatar_state.cooldown", t), x, infoY, 0xFF6B5335, false);
        } else {
            graphics.drawString(this.font, Component.translatable("avatar.guide.avatar_state.ready"), x, infoY, 0xFF267326, false);
        }

        int trialY = infoY + 11;
        if (level == AvatarStateHandler.LEVEL_UNCONTROLLED) {
            int s = misc.getAvatarUncontrolledSurvivals();
            boolean boss = misc.isAvatarBossDefeatedNoRage();
            boolean altar = misc.isAvatarAltarMeditated();
            int done = (s >= 2 ? 1 : 0) + (boss ? 1 : 0) + (altar ? 1 : 0);
            String trialText = Component.translatable(
                    "avatar.guide.avatar_state.trials",
                    done,
                    Math.min(2, s),
                    boss ? "✓" : "✗",
                    altar ? "✓" : "✗"
            ).getString();
            if (this.font.width(trialText) > width) {
                trialText = this.font.plainSubstrByWidth(trialText, width - 6) + "...";
            }
            graphics.drawString(this.font, trialText, x, trialY, 0xFF4A351E, false);
        } else if (level == AvatarStateHandler.LEVEL_LOCKED) {
            String hint = Component.translatable("avatar.guide.avatar_state.locked_hint").getString();
            if (this.font.width(hint) > width) {
                hint = this.font.plainSubstrByWidth(hint, width - 6) + "...";
            }
            graphics.drawString(this.font, hint, x, trialY, 0xFF6B5335, false);
        } else {
            graphics.drawString(this.font, Component.translatable("avatar.guide.avatar_state.controlled_hint"), x, trialY, 0xFF1F6E8C, false);
        }

        graphics.fill(x, y + 57, x + width, y + 58, 0xFFC4A870);
    }

    private static String formatTicksMmSs(int ticks) {
        int totalSec = Math.max(0, (ticks + 19) / 20);
        int min = totalSec / 60;
        int sec = totalSec % 60;
        return String.format("%02d:%02d", min, sec);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
