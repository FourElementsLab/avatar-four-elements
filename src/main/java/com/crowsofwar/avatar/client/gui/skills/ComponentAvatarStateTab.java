package com.crowsofwar.avatar.client.gui.skills;

import com.crowsofwar.avatar.client.gui.AvatarUiTextures;
import com.crowsofwar.avatar.client.uitools.UiComponent;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Bottom tab for the dedicated Avatar State panel inside SkillsGui.
 * Shown only when the player has unlocked all 4 base elements, is in Avatar State, or is in Creative mode.
 */
public class ComponentAvatarStateTab extends UiComponent {
    private final boolean fullTab;
    private final Runnable onClick;

    public ComponentAvatarStateTab(boolean active, Runnable onClick) {
        this.fullTab = active;
        this.onClick = onClick;
    }

    @Override
    public float width() {
        return 20.0F;
    }

    @Override
    public float height() {
        return this.fullTab ? 23.0F : 20.0F;
    }

    private boolean isAvailable() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && AvatarStateHandler.canAccessAvatarState(mc.player);
    }

    @Override
    protected void componentDraw(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        if (!isAvailable()) {
            return;
        }
        boolean hover = isMouseHover(mouseX, mouseY);
        int tabU = this.fullTab ? 236 : 216;
        int tabV = hover ? 23 : 0;
        int tabH = this.fullTab ? 23 : 20;

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.blit(AvatarUiTextures.SKILLS_GUI, 0, 0, tabU, tabV, 20, tabH, 256, 256);

        int iconSize = 14;
        int ix = (20 - iconSize) / 2;
        int iy = (20 - iconSize) / 2 + (this.fullTab ? 1 : 0);
        graphics.blit(AvatarUiTextures.AVATAR_STATE_TAB, ix, iy, iconSize, iconSize, 0.0F, 0.0F, 16, 16, 16, 16);
    }

    @Override
    public boolean click(int button) {
        if (!isAvailable()) {
            return false;
        }
        if (button == 0 && this.onClick != null) {
            this.onClick.run();
            return true;
        }
        return false;
    }
}
