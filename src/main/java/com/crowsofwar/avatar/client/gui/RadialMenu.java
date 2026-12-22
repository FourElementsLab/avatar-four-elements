package com.crowsofwar.avatar.client.gui;


import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.client.ClientInput;
import com.crowsofwar.avatar.client.event.BendingAnimationHandler;
import com.crowsofwar.avatar.client.controls.AvatarControl;
import com.crowsofwar.avatar.config.ConfigClient;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketSSetActiveBending;
import com.crowsofwar.avatar.network.packets.PacketSSkillsMenu;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.network.packets.PacketSUseAbility;
import com.crowsofwar.avatar.util.Raytrace;
import com.crowsofwar.avatar.util.RaytraceResult;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

/**
 * Exact 1:1 port of src_decompiled RadialMenu:
 * - Shows bold bending style title in the center when no segment is hovered
 * - Shows ability name + properly resolved level/XP, Level 4 path title, or Locked hint
 * - Supports left-click selection, Alt release, number keys 1..8, and right-click to open SkillsGui
 */
public class RadialMenu {
    public static final int SEGMENT_X = 254;
    public static final int SEGMENT_Y = 397;
    public static final float MENU_SCALE = 0.29F;

    private final BendingStyle controller;
    private final Minecraft mc = Minecraft.getInstance();
    private final RadialSegment[] segments;
    private final Ability[] controls;
    private final MenuTheme theme;
    private RadialSegment prevMouseover;
    private int ticksExisted = 0;

    public RadialMenu(BendingStyle controller, MenuTheme theme, Ability... abilities) {
        this.controller = controller;
        this.theme = theme;
        int count = abilities != null ? Math.max(8, abilities.length) : 8;
        this.segments = new RadialSegment[count];
        this.controls = new Ability[count];
        if (abilities != null) {
            for (int i = 0; i < abilities.length; i++) {
                this.controls[i] = abilities[i];
            }
        }
        for (int i = 0; i < count; i++) {
            this.segments[i] = new RadialSegment(this, theme, i, count, this.controls[i], controller);
        }
    }

    private boolean hasSubElementRow() {
        if (this.mc.player == null) {
            return false;
        }
        BendingData data = BendingData.get(this.mc.player);
        if (data == null || data.getAllBendingIds().size() <= 1) {
            return false;
        }
        UUID activeParent = this.controller.getParentBendingId() != null
                ? this.controller.getParentBendingId()
                : this.controller.getId();
        return !getUnlockedFamilySubStyles(data, activeParent).isEmpty();
    }

    private int getTopBarBottomY() {
        if (this.mc.player == null) {
            return 6;
        }
        BendingData data = BendingData.get(this.mc.player);
        if (data == null || data.getAllBendingIds().size() <= 1) {
            return 6;
        }
        // Row 1: y=4..22 (16px icon + 2px pad); Row 2 (if subs): y=26..44
        return hasSubElementRow() ? 46 : 24;
    }

    public float getWheelScale(int screenH) {
        int topSafe = getTopBarBottomY() + 4;
        int bottomSafe = screenH - (hasSubElementRow() ? 36 : 26);
        float availH = Math.max(96.0F, bottomSafe - topSafe);
        // At MENU_SCALE = 0.29F, full wheel diameter is ~208px
        float fitScale = (availH / 208.0F) * MENU_SCALE;
        return Math.min(MENU_SCALE, Math.max(0.18F, fitScale));
    }

    public float getWheelCenterY(int screenH) {
        int topSafe = getTopBarBottomY() + 4;
        int bottomSafe = screenH - (hasSubElementRow() ? 36 : 26);
        return (topSafe + bottomSafe) * 0.5F;
    }

    public void tick() {
        this.ticksExisted++;
    }

    public void drawScreen(GuiGraphics graphics, double mouseX, double mouseY, int screenW, int screenH) {
        float scale = this.ticksExisted <= 10 ? 0.5F + (float) Math.sqrt(this.ticksExisted / 40.0F) : 1.0F;
        float alpha = ConfigClient.INSTANCE.radialMenuAlpha.get().floatValue();

        RadialSegment hoveredSegment = null;
        for (int i = 0; i < this.segments.length; i++) {
            RadialSegment seg = this.segments[i];
            if (seg != null) {
                boolean hover = seg.isMouseHover(mouseX, mouseY, screenW, screenH);
                seg.draw(graphics, hover, screenW, screenH, scale * alpha, scale * 0.9F);
                if (hover) {
                    hoveredSegment = seg;
                    displaySegmentDetails(graphics, this.controls[i], screenW, screenH);
                }
            }
        }

        if (hoveredSegment == null) {
            int cx = screenW / 2;
            int cy = Math.round(getWheelCenterY(screenH));
            String styleName = ChatFormatting.BOLD + I18n.get("avatar." + this.controller.getName());
            drawFittedCenterText(graphics, styleName, null, cx, cy, MenuTheme.forBending(this.controller.getId()).getTextColor());
        }

        drawGroupedElementBar(graphics, mouseX, mouseY, screenW, screenH);
    }
    private List<BendingStyle> getUnlockedBaseStyles(BendingData data) {
        List<BendingStyle> bases = new ArrayList<>();
        for (UUID id : data.getAllBendingIds()) {
            BendingStyle s = BendingStyles.get(id);
            if (s != null && s.getParentBendingId() == null) {
                bases.add(s);
            }
        }
        bases.sort(Comparator.comparing(BendingStyle::getName));
        return bases;
    }

    private List<BendingStyle> getUnlockedFamilySubStyles(BendingData data, UUID parentId) {
        List<BendingStyle> subs = new ArrayList<>();
        for (UUID id : data.getAllBendingIds()) {
            BendingStyle s = BendingStyles.get(id);
            if (s != null && parentId.equals(s.getParentBendingId())) {
                subs.add(s);
            }
        }
        subs.sort(Comparator.comparing(BendingStyle::getName));
        return subs;
    }

    private void drawGroupedElementBar(GuiGraphics graphics, double mouseX, double mouseY, int screenW, int screenH) {
        if (this.mc.player == null) {
            return;
        }
        BendingData data = BendingData.get(this.mc.player);
        if (data == null || data.getAllBendingIds().size() <= 1) {
            return;
        }
        UUID activeParent = this.controller.getParentBendingId() != null
                ? this.controller.getParentBendingId()
                : this.controller.getId();
        List<BendingStyle> bases = getUnlockedBaseStyles(data);
        List<BendingStyle> subs = getUnlockedFamilySubStyles(data, activeParent);

        int iconSize = 16;
        int gap = 5;
        int cx = screenW / 2;

        // Row 1: Base elements + Energy (compact at top)
        int row1W = bases.size() * iconSize + Math.max(0, bases.size() - 1) * gap;
        int row1X = cx - row1W / 2;
        int row1Y = 5;
        drawStyleStrip(graphics, bases, row1X, row1Y, iconSize, gap, mouseX, mouseY, activeParent);

        // Row 2: Sub-elements of the active base family (cleanly above the radial wheel)
        if (!subs.isEmpty()) {
            int row2W = subs.size() * iconSize + Math.max(0, subs.size() - 1) * gap;
            int row2X = cx - row2W / 2;
            int row2Y = row1Y + iconSize + 5;
            drawStyleStrip(graphics, subs, row2X, row2Y, iconSize, gap, mouseX, mouseY, null);
            // Place hint text cleanly at bottom above hotbar so it never overlaps the wheel
            String hint = I18n.get("avatar.radial.sub_hint");
            graphics.drawCenteredString(this.mc.font, hint, cx, screenH - 33, 0xCCDDDDDD);
        }
    }

    private void drawStyleStrip(GuiGraphics graphics, List<BendingStyle> styles, int startX, int y,
                                int size, int gap, double mouseX, double mouseY, UUID highlightFamilyParent) {
        RenderSystem.enableBlend();
        for (int i = 0; i < styles.size(); i++) {
            BendingStyle st = styles.get(i);
            int x = startX + i * (size + gap);
            boolean isActive = st.getId().equals(this.controller.getId());
            boolean isFamily = highlightFamilyParent != null && highlightFamilyParent.equals(st.getId());
            boolean hovered = mouseX >= x - 2 && mouseX <= x + size + 2 && mouseY >= y - 2 && mouseY <= y + size + 2;

            int bg = isActive ? 0xCC224466 : (isFamily ? 0x99303040 : 0x8812141A);
            graphics.fill(x - 2, y - 2, x + size + 2, y + size + 2, bg);
            if (isActive || hovered) {
                int border = isActive ? 0xFFFFD84D : 0xAAFFFFFF;
                graphics.fill(x - 2, y - 2, x + size + 2, y - 1, border);
                graphics.fill(x - 2, y + size + 1, x + size + 2, y + size + 2, border);
            }
            ResourceLocation tex = AvatarUiTextures.getBendingIconTexture(st.getId(), 0);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (isActive || hovered) ? 1.0F : 0.72F);
            graphics.blit(tex, x, y, size, size, 0.0F, 0.0F, 64, 64, 64, 64);
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private boolean tryClickGroupedBar(double mouseX, double mouseY, int screenW) {
        if (this.mc.player == null) {
            return false;
        }
        BendingData data = BendingData.get(this.mc.player);
        if (data == null || data.getAllBendingIds().size() <= 1) {
            return false;
        }
        UUID activeParent = this.controller.getParentBendingId() != null
                ? this.controller.getParentBendingId()
                : this.controller.getId();
        List<BendingStyle> bases = getUnlockedBaseStyles(data);
        List<BendingStyle> subs = getUnlockedFamilySubStyles(data, activeParent);
        int iconSize = 16;
        int gap = 5;
        int cx = screenW / 2;

        int row1W = bases.size() * iconSize + Math.max(0, bases.size() - 1) * gap;
        int row1X = cx - row1W / 2;
        int row1Y = 5;
        for (int i = 0; i < bases.size(); i++) {
            int x = row1X + i * (iconSize + gap);
            if (mouseX >= x - 2 && mouseX <= x + iconSize + 2 && mouseY >= row1Y - 2 && mouseY <= row1Y + iconSize + 2) {
                switchActiveStyle(data, bases.get(i).getId());
                return true;
            }
        }
        if (!subs.isEmpty()) {
            int row2W = subs.size() * iconSize + Math.max(0, subs.size() - 1) * gap;
            int row2X = cx - row2W / 2;
            int row2Y = row1Y + iconSize + 5;
            for (int i = 0; i < subs.size(); i++) {
                int x = row2X + i * (iconSize + gap);
                if (mouseX >= x - 2 && mouseX <= x + iconSize + 2 && mouseY >= row2Y - 2 && mouseY <= row2Y + iconSize + 2) {
                    switchActiveStyle(data, subs.get(i).getId());
                    return true;
                }
            }
        }
        return false;
    }

    private void switchActiveStyle(BendingData data, UUID targetId) {
        if (targetId == null || targetId.equals(this.controller.getId()) || !data.hasBendingId(targetId)) {
            return;
        }
        data.setActiveBendingId(targetId);
        AvatarNetwork.sendToServer(new PacketSSetActiveBending(targetId));
        playClickSound(1.15F);
        AvatarUiRenderer.openBendingGui(targetId);
    }

    public void handleMouseScroll(double scrollDelta) {
        if (this.mc.player == null) {
            return;
        }
        BendingData data = BendingData.get(this.mc.player);
        if (data == null) {
            return;
        }
        UUID parentId = this.controller.getParentBendingId() != null
                ? this.controller.getParentBendingId()
                : this.controller.getId();
        List<BendingStyle> family = new ArrayList<>();
        BendingStyle parent = BendingStyles.get(parentId);
        if (parent != null && data.hasBendingId(parentId)) {
            family.add(parent);
        }
        family.addAll(getUnlockedFamilySubStyles(data, parentId));
        List<BendingStyle> list = family.size() > 1 ? family : getUnlockedBaseStyles(data);
        if (list.size() <= 1) {
            return;
        }
        int idx = list.indexOf(this.controller);
        if (idx < 0) {
            idx = 0;
        }
        int step = scrollDelta > 0 ? 1 : -1;
        int nextIdx = (idx + step + list.size()) % list.size();
        switchActiveStyle(data, list.get(nextIdx).getId());
    }

    private void displaySegmentDetails(GuiGraphics graphics, Ability ability, int screenW, int screenH) {
        if (this.mc.player == null) {
            return;
        }
        int cx = screenW / 2;
        int cy = Math.round(getWheelCenterY(screenH));
        String nameKey = ability == null ? "avatar.ability.undefined" : "avatar.ability." + ability.getName();
        String secondLine = I18n.get("avatar.radial.undefined");

        BendingData data = BendingData.get(this.mc.player);
        if (data != null && ability != null) {
            AbilityData abilityData = data.getAbilityData(ability.getName());
            boolean creative = this.mc.player.isCreative();
            if (abilityData.isLocked() && !creative) {
                nameKey = "avatar.radial.locked1";
                String skillsKey = ClientInput.getInstance().getDisplayName(AvatarControl.KEY_SKILLS);
                String keyLabel = (skillsKey != null && !skillsKey.isEmpty()) ? skillsKey : "K";
                secondLine = I18n.get("avatar.radial.locked2")
                        .replace("${level}", keyLabel)
                        .replace("${key}", keyLabel);
            } else if (abilityData.isLocked()) {
                secondLine = I18n.get("avatar.radial.lockedCreative2");
            } else if (abilityData.getLevel() >= 3) {
                String pathSuffix = abilityData.getPath() == AbilityData.AbilityTreePath.SECOND ? "2" : "1";
                String lvl4Key = nameKey + ".lvl4_" + pathSuffix;
                String rawLvl4 = I18n.exists(lvl4Key) ? I18n.get(lvl4Key).trim() : "";
                if (rawLvl4.contains(" ;; ")) {
                    rawLvl4 = rawLvl4.substring(0, rawLvl4.indexOf(" ;; ")).trim();
                }
                if (rawLvl4.isEmpty()) {
                    rawLvl4 = I18n.exists("avatar.ui.level3") ? I18n.get("avatar.ui.level3") : "MAX";
                }
                secondLine = rawLvl4;
            } else {
                int lvl = Math.max(0, Math.min(3, abilityData.getLevel()));
                String levelText = I18n.exists("avatar.ui.level" + lvl)
                        ? I18n.get("avatar.ui.level" + lvl)
                        : ("Level " + (lvl + 1));
                secondLine = I18n.get("avatar.radial.xp")
                        .replace("[translate=avatar.ui.level${level}]", levelText)
                        .replace("${level}", levelText)
                        .replace("${xp}", String.valueOf((int) abilityData.getXp()))
                        .replace("%%", "%");
            }
        }

        String title = I18n.get(nameKey);
        drawFittedCenterText(graphics, title, secondLine, cx, cy, 0xFFFFFF);
    }


    private void drawFittedCenterText(GuiGraphics graphics, String title, String subtitle, int cx, int cy, int titleColor) {
        final float maxInnerWidth = 64.0F;
        final float scale = 0.72F;
        int wrapPx = Math.max(48, (int) (maxInnerWidth / scale));

        List<FormattedCharSequence> titleLines = this.mc.font.split(Component.literal(title), wrapPx);
        List<FormattedCharSequence> subLines = (subtitle != null && !subtitle.isEmpty())
                ? this.mc.font.split(Component.literal(subtitle), wrapPx)
                : List.of();

        int lineH = this.mc.font.lineHeight + 1;
        int totalLines = titleLines.size() + subLines.size();
        int gap = subLines.isEmpty() ? 0 : 3;
        float totalH = totalLines * lineH + gap;

        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy, 5.0F);
        graphics.pose().scale(scale, scale, 1.0F);

        float y = -totalH * 0.5F;
        for (FormattedCharSequence line : titleLines) {
            int lw = this.mc.font.width(line);
            graphics.drawString(this.mc.font, line, (int) (-lw * 0.5F), (int) y, titleColor, true);
            y += lineH;
        }
        if (!subLines.isEmpty()) {
            y += gap;
            for (FormattedCharSequence line : subLines) {
                int lw = this.mc.font.width(line);
                graphics.drawString(this.mc.font, line, (int) (-lw * 0.5F), (int) y, 0xD8E4F0, true);
                y += lineH;
            }
        }
        graphics.pose().popPose();
    }

    private void playClickSound(float pitch) {
        this.mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
    }

    private void executeSegment(int index) {
        if (this.mc.player == null || index < 0 || index >= this.controls.length) {
            return;
        }
        Ability ability = this.controls[index];
        BendingData data = BendingData.get(this.mc.player);
        if (ability == null || data == null) {
            return;
        }
        if (this.mc.player.isCreative() || data.canUse(ability.getBendingId(), ability.getName())) {
            RaytraceResult raytrace = Raytrace.getTargetBlock(this.mc.player, ability.getRaytrace());
            boolean switchPath = AvatarControl.KEY_SWITCH.isDown();
            BendingAnimationHandler.getInstance().triggerAbilityAnim(ability.getName());
            AvatarNetwork.sendToServer(new PacketSUseAbility(ability.getName(), raytrace, switchPath, this.mc.player.getUUID()));
            AvatarUiRenderer.fade(this.segments[index]);
            playClickSound(0.8F);
        } else {
            AvatarUiRenderer.displayErrorMessage("avatar.radial.locked1");
            playClickSound(0.5F);
        }
    }

    private RadialSegment findHoveredSegment(double mouseX, double mouseY, int screenW, int screenH) {
        for (RadialSegment segment : this.segments) {
            if (segment != null && segment.isMouseHover(mouseX, mouseY, screenW, screenH)) {
                return segment;
            }
        }
        return null;
    }

    /**
     * Handles LMB / RMB clicks intercepted via InputEvent.MouseButton.Pre while the radial menu is open.
     *
     * @return true if the radial menu should close.
     */
    public boolean handleMouseClick(int button, double mouseX, double mouseY, int screenW, int screenH) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && tryClickGroupedBar(mouseX, mouseY, screenW)) {
            return false;
        }
        RadialSegment hovered = findHoveredSegment(mouseX, mouseY, screenW, screenH);
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            if (hovered != null && hovered.getAbility() != null) {
                AvatarNetwork.sendToServer(new PacketSSkillsMenu(this.controller.getId()));
                return true;
            }
            // Right-clicking center/empty area cycles sub-elements in current family
            handleMouseScroll(1.0);
            return false;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (hovered != null && hovered.getAbility() != null) {
                executeSegment(hovered.getIndex());
            }
            return true;
        }
        return false;
    }

    /**
     * @return true if the radial menu should close.
     */
    public boolean updateScreen(double mouseX, double mouseY, int screenW, int screenH) {
        if (this.mc.player == null || this.mc.screen != null) {
            return true;
        }

        RadialSegment currentMouseover = findHoveredSegment(mouseX, mouseY, screenW, screenH);
        if (currentMouseover != this.prevMouseover && currentMouseover != null) {
            playClickSound(1.3F);
        }
        this.prevMouseover = currentMouseover;

        KeyMapping[] hotbarKeys = this.mc.options.keyHotbarSlots;
        for (int i = 0; i < Math.min(this.controls.length, hotbarKeys.length); i++) {
            if (hotbarKeys[i].isDown() && this.controls[i] != null) {
                executeSegment(i);
                return true;
            }
        }

        if (!AvatarControl.KEY_USE_BENDING.isDown()) {
            if (currentMouseover != null && currentMouseover.getAbility() != null) {
                executeSegment(currentMouseover.getIndex());
            }
            return true;
        }
        return false;
    }
}
