package com.crowsofwar.avatar.client.uitools;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public abstract class UiComponent {
    protected final Minecraft mc = Minecraft.getInstance();
    private Frame frame = Frame.SCREEN;
    private StartingPosition position = StartingPosition.TOP_LEFT;
    private StartingPosition pivot = StartingPosition.TOP_LEFT;
    private float offsetX = 0.0F;
    private float offsetY = 0.0F;
    private float scale = 1.0F;
    private float zLevel = 0.0F;
    private boolean visible = true;
    private boolean enabled = true;
    private UiTransform transform = null;

    public abstract float width();

    public abstract float height();

    protected abstract void componentDraw(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY);

    public final void draw(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        if (!this.visible) {
            return;
        }
        if (this.transform != null) {
            this.transform.update(partialTicks);
        }
        Measurement.Vec2 pos = coordinates();
        float s = scale();
        graphics.pose().pushPose();
        graphics.pose().translate(pos.x(), pos.y(), this.zLevel);
        graphics.pose().scale(s, s, 1.0F);
        RenderSystem.enableBlend();
        this.componentDraw(graphics, partialTicks, mouseX, mouseY);
        graphics.pose().popPose();
    }

    public Measurement.Vec2 coordinates() {
        if (this.transform != null) {
            return this.transform.coordinates();
        }
        Measurement.Vec2 frameMin = this.frame.getCoordsMin();
        Measurement.Vec2 frameDim = this.frame.getDimensions();
        float x = frameMin.x() + frameDim.x() * this.position.getX() - width() * this.scale * this.pivot.getX() + this.offsetX;
        float y = frameMin.y() + frameDim.y() * this.position.getY() - height() * this.scale * this.pivot.getY() + this.offsetY;
        return new Measurement.Vec2(x, y);
    }

    public boolean isMouseHover(double mouseX, double mouseY) {
        if (!this.visible || !this.enabled) {
            return false;
        }
        Measurement.Vec2 pos = coordinates();
        float w = width() * scale();
        float h = height() * scale();
        return mouseX >= pos.x() && mouseX <= pos.x() + w && mouseY >= pos.y() && mouseY <= pos.y() + h;
    }

    public boolean click(int button) {
        return false;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return false;
    }

    public void setFrame(Frame frame) {
        this.frame = frame != null ? frame : Frame.SCREEN;
    }

    public Frame getFrame() {
        return this.frame;
    }

    public void setPosition(StartingPosition position) {
        this.position = position;
    }

    public void setPivot(StartingPosition pivot) {
        this.pivot = pivot;
    }

    public void setOffset(float x, float y) {
        this.offsetX = x;
        this.offsetY = y;
    }

    public void setOffset(Measurement x, Measurement y) {
        this.offsetX = x.pixels();
        this.offsetY = y.pixels();
    }

    public void setScale(float scale) {
        this.scale = scale;
    }

    public float scale() {
        return this.transform != null ? this.transform.scale() : this.scale;
    }

    public void setZLevel(float zLevel) {
        this.zLevel = zLevel;
    }

    public boolean isVisible() {
        return this.visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void setTransform(UiTransform transform) {
        this.transform = transform;
    }
}
