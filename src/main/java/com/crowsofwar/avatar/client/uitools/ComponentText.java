package com.crowsofwar.avatar.client.uitools;

import net.minecraft.client.gui.GuiGraphics;

public class ComponentText extends UiComponent {
    private String text;
    private int color = 0xFFFFFF;
    private boolean shadow = true;

    public ComponentText(String text) {
        this.text = text != null ? text : "";
    }

    public ComponentText(String text, int color) {
        this.text = text != null ? text : "";
        this.color = color;
    }

    public String getText() {
        return this.text;
    }

    public void setText(String text) {
        this.text = text != null ? text : "";
    }

    public void setColor(int color) {
        this.color = color;
    }

    public void setShadow(boolean shadow) {
        this.shadow = shadow;
    }

    @Override
    public float width() {
        return this.mc.font.width(this.text);
    }

    @Override
    public float height() {
        return this.mc.font.lineHeight;
    }

    @Override
    protected void componentDraw(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        graphics.drawString(this.mc.font, this.text, 0, 0, this.color, this.shadow);
    }
}
