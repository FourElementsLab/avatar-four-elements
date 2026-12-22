package com.crowsofwar.avatar.client.gui;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import java.util.List;

public class BendingMenuInfo {
    private final MenuTheme theme;
    private final Ability[] buttons;

    public BendingMenuInfo(MenuTheme theme, Ability... buttons) {
        this.theme = theme;
        this.buttons = buttons != null ? buttons : new Ability[0];
    }

    public static BendingMenuInfo fromStyle(BendingStyle style) {
        List<Ability> abilities = style.getAllAbilities();
        int count = Math.min(8, abilities.size());
        Ability[] arr = new Ability[count];
        for (int i = 0; i < count; i++) {
            arr[i] = abilities.get(i);
        }
        return new BendingMenuInfo(MenuTheme.forBending(style.getId()), arr);
    }

    public MenuTheme getTheme() {
        return this.theme;
    }

    public Ability[] getButtons() {
        return this.buttons;
    }
}
