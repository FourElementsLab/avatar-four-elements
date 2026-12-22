package com.crowsofwar.avatar.client.uitools;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public class UiComponentHandler {
    private final List<UiComponent> components = new ArrayList<>();

    public void add(UiComponent component) {
        if (component != null) {
            this.components.add(component);
        }
    }

    public void remove(UiComponent component) {
        this.components.remove(component);
    }

    public void clear() {
        this.components.clear();
    }

    public List<UiComponent> getComponents() {
        return this.components;
    }

    public void draw(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        for (UiComponent comp : this.components) {
            comp.draw(graphics, partialTicks, mouseX, mouseY);
        }
    }

    public boolean click(double mouseX, double mouseY, int button) {
        for (int i = this.components.size() - 1; i >= 0; i--) {
            UiComponent comp = this.components.get(i);
            if (comp.isMouseHover(mouseX, mouseY) && comp.click(button)) {
                return true;
            }
        }
        return false;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        for (UiComponent comp : this.components) {
            if (comp.isVisible() && comp.isEnabled() && comp.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
        }
        return false;
    }
}
