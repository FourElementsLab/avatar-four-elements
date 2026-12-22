package com.crowsofwar.avatar.client.uitools;

import net.minecraft.client.gui.GuiGraphics;

public class ComponentOverlay extends UiComponent {
    private int color;

    public ComponentOverlay() {
        this(0x99000000);
    }

    public ComponentOverlay(int argbColor) {
        this.color = argbColor;
    }

    public void setColor(int argbColor) {
        this.color = argbColor;
    }

    @Override
    public float width() {
        return ScreenInfo.guiWidth();
    }

    @Override
    public float height() {
        return ScreenInfo.guiHeight();
    }

    @Override
    protected void componentDraw(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        graphics.fill(0, 0, ScreenInfo.guiWidth(), ScreenInfo.guiHeight(), this.color);
    }
}
