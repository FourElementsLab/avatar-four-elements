package com.crowsofwar.avatar.client.gui;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import java.util.UUID;
import net.minecraft.client.Minecraft;

public class MenuTheme {
    private final ThemeColor background;
    private final ThemeColor edge;
    private final ThemeColor icon;
    private final int textColor;

    public MenuTheme(ThemeColor background, ThemeColor edge, ThemeColor icon, int textColor) {
        this.background = background;
        this.edge = edge;
        this.icon = icon;
        this.textColor = textColor;
    }

    public ThemeColor getBackground() {
        return this.background;
    }

    public ThemeColor getEdge() {
        return this.edge;
    }

    public ThemeColor getIcon() {
        return this.icon;
    }

    public int getTextColor() {
        return this.textColor;
    }

    public static MenuTheme forBending(UUID bendingId) {
        if (BendingStyleIds.FIRE.equals(bendingId) || BendingStyleIds.COMBUSTION.equals(bendingId)) {
            FireColor fireColor = getLocalPlayerFireColor();
            if (fireColor == FireColor.BLUE) {
                return new MenuTheme(
                        new ThemeColor(0x0D3B7A, 0x1888EE),
                        new ThemeColor(0x22A8FF, 0x7CE8FF),
                        new ThemeColor(0x66DCFF, 0xE8FAFF),
                        0x9BEBFF
                );
            }
            if (fireColor == FireColor.GOLDEN) {
                return new MenuTheme(
                        new ThemeColor(0x8A6414, 0xD9A520),
                        new ThemeColor(0xFFD84D, 0xFFF3B0),
                        new ThemeColor(0xFFE066, 0xFFF8CC),
                        0xFFF3B0
                );
            }
            return new MenuTheme(new ThemeColor(0x883322, 0xCC4422), new ThemeColor(0xCC5522, 0xFF8833), new ThemeColor(0xFFAA44, 0xFFE088), 0xFFDDAA);
        }
        if (BendingStyleIds.WATER.equals(bendingId) || BendingStyleIds.ICE.equals(bendingId)) {
            return new MenuTheme(new ThemeColor(0x1E4C7A, 0x2F78B8), new ThemeColor(0x3B8AD6, 0x6EC0FF), new ThemeColor(0x99DDFF, 0xFFFFFF), 0xCCEFFF);
        }
        if (BendingStyleIds.EARTH.equals(bendingId) || BendingStyleIds.SAND.equals(bendingId)) {
            return new MenuTheme(new ThemeColor(0x4C5C2A, 0x6F883B), new ThemeColor(0x789440, 0xA8C860), new ThemeColor(0xC8DC88, 0xF0FFBB), 0xE6F2C2);
        }
        if (BendingStyleIds.LAVA.equals(bendingId)) {
            return new MenuTheme(new ThemeColor(0x6E2208, 0xB83C0E), new ThemeColor(0xDD5A14, 0xFF9833), new ThemeColor(0xFFBB55, 0xFFEE99), 0xFFE0AA);
        }
        if (BendingStyleIds.METAL.equals(bendingId)) {
            return new MenuTheme(new ThemeColor(0x3B444C, 0x586672), new ThemeColor(0x7B8B99, 0xAABAC8), new ThemeColor(0xCFDCE6, 0xFFFFFF), 0xE6EEF5);
        }
        if (BendingStyleIds.LIGHTNING.equals(bendingId)) {
            return new MenuTheme(new ThemeColor(0x28386E, 0x4560B5), new ThemeColor(0x6088EE, 0x99CCFF), new ThemeColor(0xDDEEFF, 0xFFFFFF), 0xDDEEFF);
        }
        if (BendingStyleIds.BLOOD.equals(bendingId)) {
            return new MenuTheme(new ThemeColor(0x5A0A14, 0x961424), new ThemeColor(0xB81D2E, 0xF04455), new ThemeColor(0xFF99A4, 0xFFFFFF), 0xFFD6DC);
        }
        if (BendingStyleIds.SPIRIT.equals(bendingId)) {
            return new MenuTheme(new ThemeColor(0x164E63, 0x227A99), new ThemeColor(0x38BDF8, 0x7DD3FC), new ThemeColor(0xCCF3FF, 0xFFFFFF), 0xE0F9FF);
        }
        if (BendingStyleIds.ENERGY.equals(bendingId)) {
            return new MenuTheme(new ThemeColor(0x14385A, 0x266A9E), new ThemeColor(0x40D8FF, 0xFFD866), new ThemeColor(0xCCFAFF, 0xFFF8CC), 0xE6FAFF);
        }
        // Air default
        return new MenuTheme(new ThemeColor(0xB8A67E, 0xDFC99B), new ThemeColor(0xD9C28E, 0xFFF0C4), new ThemeColor(0xFFFFFF, 0xFFFFEE), 0xFFFFFF);
    }

    private static FireColor getLocalPlayerFireColor() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            return FireKarmaHandler.getFireColor(mc.player);
        }
        return FireColor.DEFAULT;
    }

    public static final class ThemeColor {
        private final int defaultColor;
        private final int hoverColor;

        public ThemeColor(int defaultColor, int hoverColor) {
            this.defaultColor = defaultColor;
            this.hoverColor = hoverColor;
        }

        public int getDefault() {
            return this.defaultColor;
        }

        public int getHover() {
            return this.hoverColor;
        }

        public float red(boolean hover) {
            return (((hover ? this.hoverColor : this.defaultColor) >> 16) & 0xFF) / 255.0F;
        }

        public float green(boolean hover) {
            return (((hover ? this.hoverColor : this.defaultColor) >> 8) & 0xFF) / 255.0F;
        }

        public float blue(boolean hover) {
            return ((hover ? this.hoverColor : this.defaultColor) & 0xFF) / 255.0F;
        }
    }
}
