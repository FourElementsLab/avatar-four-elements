package com.crowsofwar.avatar.client.gui.skills;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.client.gui.AvatarUiTextures;
import com.crowsofwar.avatar.client.uitools.ComponentLongText;
import com.crowsofwar.avatar.client.uitools.UiComponent;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Exact 1:1 port of src_decompiled ComponentAbilityTree:
 * Draws Roman numeral tier icons (I, II, III, branching IV-1 / IV-2) and green XP progress bars
 * directly from skillmenu.png (256x256), plus hover tooltips for each level (lvl1..lvl4_2).
 */
public class ComponentAbilityTree extends UiComponent {
    private final Ability ability;

    public ComponentAbilityTree(Ability ability) {
        this.ability = ability;
    }

    @Override
    public float width() {
        return 117.0F;
    }

    @Override
    public float height() {
        return 42.0F;
    }

    @Override
    protected void componentDraw(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        BendingData bendingData = this.mc.player != null ? BendingData.get(this.mc.player) : null;
        AbilityData data = bendingData != null ? bendingData.getAbilityData(this.ability.getName()) : null;
        int level = data != null ? data.getLevel() : -1;
        float xpVal = data != null ? data.getXp() : 0.0F;
        AbilityData.AbilityTreePath path = data != null ? data.getPath() : AbilityData.AbilityTreePath.MAIN;

        boolean[] reached = {level >= 0, level >= 1, level >= 2};
        int level123Y = 12;
        int horizontalBarY = 17;
        int diagonalBar1Y = 4;
        int diagonalBar2Y = 20;

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        // Levels I, II, III and horizontal XP bars
        for (int i = 0; i < reached.length; i++) {
            int iconU = 166 + i * 18;
            int iconV = reached[i] ? 220 : 202;
            graphics.blit(AvatarUiTextures.SKILLS_GUI, i * 33, level123Y, iconU, iconV, 18, 18, 256, 256);

            if (i < reached.length - 1) {
                graphics.blit(AvatarUiTextures.SKILLS_GUI, i * 33 + 18, horizontalBarY, 80, 240, 15, 8, 256, 256);
                if (reached[i]) {
                    float xp = (level == i) ? xpVal : 100.0F;
                    int fillW = Math.max(0, Math.min(15, (int) (xp / 100.0F * 15.0F)));
                    if (fillW > 0) {
                        graphics.blit(AvatarUiTextures.SKILLS_GUI, i * 33 + 18, horizontalBarY, 80, 248, fillW, 8, 256, 256);
                    }
                }
            }
        }

        // Branching diagonal XP bars from III -> IV-1 and IV-2
        int diagX = reached.length * 33 - 16; // 83
        graphics.blit(AvatarUiTextures.SKILLS_GUI, diagX, diagonalBar1Y, 80, 224, 16, 16, 256, 256);
        graphics.blit(AvatarUiTextures.SKILLS_GUI, diagX, diagonalBar2Y, 80, 208, 16, 16, 256, 256);
        if (level >= 2) {
            float xp = (level == 3) ? 100.0F : xpVal;
            int fillW = Math.max(0, Math.min(16, (int) (xp / 100.0F * 16.0F)));
            if (fillW > 0) {
                graphics.blit(AvatarUiTextures.SKILLS_GUI, diagX, diagonalBar1Y, 96, 224, fillW, 16, 256, 256);
                graphics.blit(AvatarUiTextures.SKILLS_GUI, diagX, diagonalBar2Y, 96, 208, fillW, 16, 256, 256);
            }
        }

        // Level IV Path 1 (top) and Path 2 (bottom)
        int lvl4X = 99;
        boolean firstUnlocked = level >= 3 && path == AbilityData.AbilityTreePath.FIRST;
        boolean secondUnlocked = level >= 3 && path == AbilityData.AbilityTreePath.SECOND;
        graphics.blit(AvatarUiTextures.SKILLS_GUI, lvl4X, 0, 220, firstUnlocked ? 220 : 202, 18, 18, 256, 256);
        graphics.blit(AvatarUiTextures.SKILLS_GUI, lvl4X, 24, 238, secondUnlocked ? 220 : 202, 18, 18, 256, 256);
    }

    @Nullable
    public List<Component> getTooltipLines(double mouseX, double mouseY) {
        var pos = coordinates();
        float s = scale();
        double lx = (mouseX - pos.x()) / s;
        double ly = (mouseY - pos.y()) / s;

        String suffix = null;
        if (ly >= 12 && ly <= 30) {
            if (lx >= 0 && lx <= 18) suffix = "lvl1";
            else if (lx >= 33 && lx <= 51) suffix = "lvl2";
            else if (lx >= 66 && lx <= 84) suffix = "lvl3";
        }
        if (lx >= 99 && lx <= 117) {
            if (ly >= 0 && ly <= 18) suffix = "lvl4_1";
            else if (ly >= 24 && ly <= 42) suffix = "lvl4_2";
        }
        if (suffix == null) {
            return null;
        }
        String key = "avatar.ability." + this.ability.getName() + "." + suffix;
        if (!I18n.exists(key)) {
            return null;
        }
        String[] parts = ComponentLongText.formatLegacyTags(I18n.get(key)).split(" ;; ");
        List<Component> lines = new ArrayList<>(parts.length);
        for (String p : parts) {
            lines.add(Component.literal(p));
        }
        return lines;
    }
}
