package com.crowsofwar.avatar.client.gui.skills;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.client.ClientInput;
import com.crowsofwar.avatar.client.uitools.UiComponent;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import org.lwjgl.glfw.GLFW;

/**
 * Exact 1:1 port of src_decompiled ComponentAbilityKeybind:
 * Two-line clickable text showing current keybind or editing prompt using avatar.key.* translations.
 */
public class ComponentAbilityKeybind extends UiComponent {
    private final Ability ability;
    private boolean editing = false;
    private String text1 = "";
    private String text2 = "";
    private int color = 0xFFFFFF;

    public ComponentAbilityKeybind(Ability ability) {
        this.ability = ability;
        updateText();
    }

    public boolean isEditing() {
        return this.editing;
    }

    private void updateText() {
        String bind = ClientInput.getInstance().getAbilityKeybindDisplayName(this.ability);
        String stateKey;
        if (this.editing) {
            this.color = 0xFF55AA;
            stateKey = "editing";
        } else if (!bind.isEmpty()) {
            this.color = 0xFFFFFF;
            stateKey = "set";
        } else {
            this.color = 0xFFFFFF;
            stateKey = "none";
        }
        this.text1 = I18n.get("avatar.key." + stateKey + "1", bind);
        this.text2 = I18n.get("avatar.key." + stateKey + "2", "");
    }

    @Override
    public float width() {
        return Math.max(this.mc.font.width(this.text1), this.mc.font.width(this.text2));
    }

    @Override
    public float height() {
        return this.mc.font.lineHeight * 2 + 2;
    }

    @Override
    protected void componentDraw(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        updateText();
        int c = isMouseHover(mouseX, mouseY) && !this.editing ? 0xFFFFAA : this.color;
        graphics.drawString(this.mc.font, this.text1, 0, 0, c, true);
        graphics.drawString(this.mc.font, this.text2, 0, this.mc.font.lineHeight + 2, c, true);
    }

    @Override
    public boolean click(int button) {
        if (button == 0) {
            this.editing = !this.editing;
            updateText();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!this.editing) {
            return false;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            ClientInput.getInstance().setAbilityKeybind(this.ability, InputConstants.UNKNOWN.getValue());
        } else {
            ClientInput.getInstance().setAbilityKeybind(this.ability, keyCode);
        }
        this.editing = false;
        updateText();
        return true;
    }
}
