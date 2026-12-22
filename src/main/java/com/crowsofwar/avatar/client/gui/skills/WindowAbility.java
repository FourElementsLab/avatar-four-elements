package com.crowsofwar.avatar.client.gui.skills;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.client.gui.AvatarUiTextures;
import com.crowsofwar.avatar.client.gui.ContainerSkillsGui;
import com.crowsofwar.avatar.client.uitools.ComponentLongText;
import com.crowsofwar.avatar.client.uitools.ComponentOverlay;
import com.crowsofwar.avatar.client.uitools.ComponentText;
import com.crowsofwar.avatar.client.uitools.Frame;
import com.crowsofwar.avatar.client.uitools.ScreenInfo;
import com.crowsofwar.avatar.client.uitools.UiComponent;
import com.crowsofwar.avatar.client.uitools.UiComponentHandler;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketSUseScroll;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.Nullable;

/**
 * Exact 1:1 port of src_decompiled WindowAbility:
 * - Full-screen dark overlay over the bending background (no artificial gray box)
 * - Top-left back arrow button from skillmenu.png (u=0/16, v=240, 16x16)
 * - Left column (10%..42% width): bold ability title, Tier label, plain card image, wrapped description
 * - Right column (46%..92% width):
 *     * Locked: bold unlock title, unlockDesc, scroll slot (u=40,v=0) + lock button (u=196/216/236,v=100)
 *     * Unlocked: ComponentAbilityTree (Roman numerals + green XP bars + tooltips) + red checkmark button (u=112/130/148,v=0)
 *     * Keybind editor (ComponentAbilityKeybind)
 * - Bottom-right corner: original player inventory backdrop skillmenu.png (u=0, v=54, 169x83)
 */
public class WindowAbility {
    private final Minecraft mc = Minecraft.getInstance();
    private final Ability ability;
    private final ContainerSkillsGui container;
    private final Runnable onClose;
    private final ComponentOverlay overlay = new ComponentOverlay(0x99000000);
    private final ComponentAbilityTree treeView;
    private final ComponentAbilityKeybind keybind;
    private final UiComponentHandler handler = new UiComponentHandler();

    private int backBtnX = 6;
    private int backBtnY = 6;
    private int actionBtnX;
    private int actionBtnY;
    private int actionBtnW;
    private int actionBtnH;
    private boolean actionBtnEnabled;

    public WindowAbility(Ability ability, ContainerSkillsGui container, Runnable onClose) {
        this.ability = ability;
        this.container = container;
        this.onClose = onClose;
        this.treeView = new ComponentAbilityTree(ability);
        this.keybind = new ComponentAbilityKeybind(ability);
        this.handler.add(this.treeView);
        this.handler.add(this.keybind);
    }

    public Ability getAbility() {
        return this.ability;
    }

    public boolean isEditingKeybind() {
        return this.keybind.isEditing();
    }

    private AbilityData getAbilityData() {
        BendingData data = this.mc.player != null ? BendingData.get(this.mc.player) : null;
        return data != null ? data.getAbilityData(this.ability.getName()) : null;
    }

    public void updateSlotState() {
        AbilityData ad = getAbilityData();
        boolean locked = ad == null || ad.isLocked();
        if (locked) {
            this.container.setSlotsState(true, true, false);
        } else {
            boolean canUpgrade = ad.getLevel() < 3 && (ad.getXp() >= 100.0F || (this.mc.player != null && this.mc.player.isCreative()));
            boolean branching = ad.getLevel() == 2 && canUpgrade;
            this.container.setSlotsState(true, canUpgrade, branching);
        }
    }

    public void draw(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY, int screenW, int screenH, int invLeft, int invTop) {
        updateSlotState();
        AbilityData ad = getAbilityData();
        boolean locked = ad == null || ad.isLocked();
        boolean hasSlot0 = this.container.getSlot(0).hasItem();
        boolean hasSlot1 = this.container.getSlot(1).hasItem();
        boolean creative = this.mc.player != null && this.mc.player.isCreative();

        // Full-screen translucent dark overlay
        this.overlay.draw(graphics, partialTicks, mouseX, mouseY);

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        // Top-left back button from skillmenu.png (u=0 normal, u=16 hover, v=240, 16x16)
        boolean hoverBack = mouseX >= this.backBtnX && mouseX <= this.backBtnX + 16 && mouseY >= this.backBtnY && mouseY <= this.backBtnY + 16;
        graphics.blit(AvatarUiTextures.SKILLS_GUI, this.backBtnX, this.backBtnY, hoverBack ? 16 : 0, 240, 16, 16, 256, 256);

        // Layout columns matching src_decompiled 10%..90% frame
        int leftX = Math.max(24, (int) (screenW * 0.08F));
        int leftW = Math.max(110, (int) (screenW * 0.34F));
        int rightX = leftX + leftW + Math.max(16, (int) (screenW * 0.05F));
        int rightW = Math.max(130, screenW - rightX - 16);
        int topY = Math.max(18, (int) (screenH * 0.10F));

        // --- LEFT COLUMN ---
        // Bold ability title (1.35x)
        String title = ChatFormatting.BOLD + I18n.get("avatar.ability." + this.ability.getName());
        graphics.pose().pushPose();
        graphics.pose().translate(leftX + leftW / 2.0F, topY, 0.0F);
        float titleScale = Math.min(1.35F, (float) leftW / Math.max(1, this.mc.font.width(title)));
        graphics.pose().scale(titleScale, titleScale, 1.0F);
        graphics.drawCenteredString(this.mc.font, title, 0, 0, 0xFFFFFF);
        graphics.pose().popPose();

        // Plain card illustration
        int imgSize = Math.min(84, Math.max(56, screenH / 3));
        int imgX = leftX + (leftW - imgSize) / 2;
        int imgY = topY + 20;
        ResourceLocation cardTex = AvatarUiTextures.getPlainCardTexture(this.ability);
        int texDim = cardTex.getPath().endsWith("_plain.png") ? 192 : 256;
        graphics.blit(cardTex, imgX, imgY, imgSize, imgSize, 0.0F, 0.0F, texDim, texDim, texDim, texDim);

        // Wrapped description below illustration
        String descKey = "avatar.ability." + this.ability.getName() + ".desc";
        String descText = I18n.exists(descKey) ? I18n.get(descKey) : "";
        ComponentLongText desc = new ComponentLongText(descText, leftW);
        desc.setColor(0xE8E8F0);
        desc.setOffset(leftX, imgY + imgSize + 8);
        desc.draw(graphics, partialTicks, mouseX, mouseY);

        // --- RIGHT COLUMN ---
        if (locked) {
            this.treeView.setVisible(false);

            // Unlock title (1.4x bold)
            String unlockHeading = ChatFormatting.BOLD + I18n.get("avatar.ui.unlock");
            graphics.pose().pushPose();
            graphics.pose().translate(rightX, topY, 0.0F);
            graphics.pose().scale(1.35F, 1.35F, 1.0F);
            graphics.drawString(this.mc.font, unlockHeading, 0, 0, 0xFFFFFF, true);
            graphics.pose().popPose();

            // Unlock description with GoreCore placeholder replacement
            String unlockDesc = formatUnlockDesc();
            ComponentLongText unlockTextComp = new ComponentLongText(unlockDesc, rightW);
            unlockTextComp.setColor(0xDDDDDD);
            unlockTextComp.setOffset(rightX, topY + 20);
            unlockTextComp.draw(graphics, partialTicks, mouseX, mouseY);

            // Lock button from skillmenu.png (u=196 normal, 216 hover, 236 disabled, v=100, 20x20)
            this.actionBtnX = invLeft + ContainerSkillsGui.SCROLL_SLOT_0_X + 24;
            this.actionBtnY = invTop + ContainerSkillsGui.SCROLL_SLOT_0_Y - 2;
            this.actionBtnW = 20;
            this.actionBtnH = 20;
            this.actionBtnEnabled = hasSlot0 || creative;
            boolean hoverBtn = isHoverAction(mouseX, mouseY);
            int btnU = !this.actionBtnEnabled ? 236 : (hoverBtn ? 216 : 196);
            graphics.blit(AvatarUiTextures.SKILLS_GUI, this.actionBtnX, this.actionBtnY, btnU, 100, 20, 20, 256, 256);
        } else {
            this.treeView.setVisible(true);
            float treeScale = rightW >= 180 ? 1.25F : 1.0F;
            this.treeView.setScale(treeScale);
            this.treeView.setOffset(rightX, topY + 12);
            this.treeView.draw(graphics, partialTicks, mouseX, mouseY);

            // Red checkmark upgrade button from skillmenu.png (u=112 normal, 130 hover, 148 disabled, v=0, 18x18)
            this.actionBtnX = invLeft + (this.container.isScrollSlot1Active() ? ContainerSkillsGui.SCROLL_SLOT_1_X + 24 : ContainerSkillsGui.SCROLL_SLOT_0_X + 24);
            this.actionBtnY = invTop + ContainerSkillsGui.SCROLL_SLOT_0_Y - 1;
            this.actionBtnW = 18;
            this.actionBtnH = 18;
            this.actionBtnEnabled = (ad.getLevel() < 3) && (hasSlot0 || hasSlot1 || creative);
            boolean hoverBtn = isHoverAction(mouseX, mouseY);
            int btnU = !this.actionBtnEnabled ? 148 : (hoverBtn ? 130 : 112);
            graphics.blit(AvatarUiTextures.SKILLS_GUI, this.actionBtnX, this.actionBtnY, btnU, 0, 18, 18, 256, 256);
        }

        // Keybind editor below tree / unlock block
        int kbY = Math.min(invTop - 52, topY + 76);
        this.keybind.setOffset(rightX, Math.max(topY + 62, kbY));
        this.keybind.draw(graphics, partialTicks, mouseX, mouseY);

        // --- BOTTOM-RIGHT INVENTORY PANEL & SCROLL SLOTS ---
        // Original skillmenu.png player inventory (u=0, v=54, 169x83)
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.blit(AvatarUiTextures.SKILLS_GUI, invLeft, invTop, 0, 54, ContainerSkillsGui.INV_PANEL_W, ContainerSkillsGui.INV_PANEL_H, 256, 256);

        // Scroll slot backdrops (skillmenu.png u=40, v=0, 18x18) directly behind active scroll slots
        if (this.container.isScrollSlot0Active()) {
            graphics.blit(AvatarUiTextures.SKILLS_GUI, invLeft + ContainerSkillsGui.SCROLL_SLOT_0_X - 1, invTop + ContainerSkillsGui.SCROLL_SLOT_0_Y - 1, 40, 0, 18, 18, 256, 256);
        }
        if (this.container.isScrollSlot1Active()) {
            graphics.blit(AvatarUiTextures.SKILLS_GUI, invLeft + ContainerSkillsGui.SCROLL_SLOT_1_X - 1, invTop + ContainerSkillsGui.SCROLL_SLOT_1_Y - 1, 40, 0, 18, 18, 256, 256);
        }
    }

    @Nullable
    public List<Component> getTreeTooltip(double mouseX, double mouseY) {
        if (this.treeView.isVisible()) {
            return this.treeView.getTooltipLines(mouseX, mouseY);
        }
        return null;
    }

    private String formatUnlockDesc() {
        BendingStyle style = BendingStyles.get(this.ability.getBendingId());
        String styleName = style != null ? style.getName().toLowerCase() : "airbending";
        String localizedStyle = ChatFormatting.stripFormatting(
                I18n.exists("avatar." + styleName) ? I18n.get("avatar." + styleName) : styleName
        );
        UUID parentId = style != null ? style.getParentBendingId() : null;
        String formatted;
        if (parentId != null && I18n.exists("avatar.ui.unlockDescSpecialty")) {
            String parentName = BendingStyles.getName(parentId);
            String localizedParent = ChatFormatting.stripFormatting(
                    parentName != null && I18n.exists("avatar." + parentName)
                            ? I18n.get("avatar." + parentName)
                            : (parentName != null ? parentName : "")
            );
            formatted = I18n.get("avatar.ui.unlockDescSpecialty")
                    .replace("[translate=avatar.${bendingMain}]", localizedParent)
                    .replace("[translate=avatar.${bendingSpecialty}]", localizedStyle)
                    .replace("${bendingMain}", localizedParent)
                    .replace("${bendingSpecialty}", localizedStyle);
        } else {
            String raw = I18n.exists("avatar.ui.unlockDesc") ? I18n.get("avatar.ui.unlockDesc") : "Place a scroll in the slot to unlock this ability.";
            formatted = raw.replace("[translate=avatar.${bending}]", localizedStyle).replace("${bending}", localizedStyle);
        }
        return ComponentLongText.formatLegacyTags(formatted);
    }

    private boolean isHoverAction(double mouseX, double mouseY) {
        return mouseX >= this.actionBtnX && mouseX <= this.actionBtnX + this.actionBtnW
                && mouseY >= this.actionBtnY && mouseY <= this.actionBtnY + this.actionBtnH;
    }

    public boolean handleClick(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (mouseX >= this.backBtnX && mouseX <= this.backBtnX + 16 && mouseY >= this.backBtnY && mouseY <= this.backBtnY + 16) {
                this.mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                if (this.onClose != null) this.onClose.run();
                return true;
            }
            if (this.actionBtnEnabled && isHoverAction(mouseX, mouseY)) {
                this.mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                AvatarNetwork.sendToServer(new PacketSUseScroll(this.ability.getName()));
                return true;
            }
        }
        if (this.keybind.isMouseHover(mouseX, mouseY) && this.keybind.click(button)) {
            return true;
        }
        return false;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return this.keybind.keyPressed(keyCode, scanCode, modifiers);
    }
}
