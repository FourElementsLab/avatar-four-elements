package com.crowsofwar.avatar.client.gui.skills;

import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.client.gui.AvatarUiTextures;
import com.crowsofwar.avatar.client.uitools.UiComponent;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Bottom bending-style tab matching src_decompiled ComponentBendingTab:
 * Uses skillmenu.png (u=236/216, v=0/23, 20x23/20x20) + textures/gui/tab/<style>.png (16x16).
 */
public class ComponentBendingTab extends UiComponent {
    private final BendingStyle style;
    private final boolean fullTab;
    private final Consumer<BendingStyle> onClick;

    public ComponentBendingTab(BendingStyle style, boolean active, Consumer<BendingStyle> onClick) {
        this.style = style;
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

    @Override
    protected void componentDraw(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        boolean hover = isMouseHover(mouseX, mouseY);
        int tabU = this.fullTab ? 236 : 216;
        int tabV = hover ? 23 : 0;
        int tabH = this.fullTab ? 23 : 20;

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.blit(AvatarUiTextures.SKILLS_GUI, 0, 0, tabU, tabV, 20, tabH, 256, 256);

        // Tab icon (16x16 texture centered inside 20x20 tab)
        int iconSize = 14;
        int ix = (20 - iconSize) / 2;
        int iy = (20 - iconSize) / 2 + (this.fullTab ? 1 : 0);
        graphics.blit(AvatarUiTextures.getBendingTabTexture(this.style.getId()), ix, iy, iconSize, iconSize, 0.0F, 0.0F, 16, 16, 16, 16);
    }

    @Override
    public boolean click(int button) {
        if (button == 0 && this.onClick != null) {
            this.onClick.accept(this.style);
            return true;
        }
        return false;
    }
}
