package com.crowsofwar.avatar.client.gui;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * HUD layer rendering the active bending icon + adjacent cycle icons and Avatar State medallion
 * in the bottom-right corner above the Chi bar.
 */
public class RenderElementHandler implements LayeredDraw.Layer {
    private static final RenderElementHandler INSTANCE = new RenderElementHandler();
    private static final ResourceLocation AVATAR_STATE_ICON = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/avatar_state_icon.png");

    public static RenderElementHandler getInstance() {
        return INSTANCE;
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui) {
            return;
        }

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();

        float alpha = FadeElementListener.getInstance().getElementAlpha();
        if (alpha <= 0.01F) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (data == null || data.getActiveBendingId() == null) {
            return;
        }

        UUID activeId = data.getActiveBendingId();
        BendingStyle active = BendingStyles.get(activeId);
        if (active == null) {
            return;
        }

        List<BendingStyle> allStyles = new ArrayList<>();
        for (UUID id : data.getAllBendingIds()) {
            BendingStyle s = BendingStyles.get(id);
            if (s != null) {
                allStyles.add(s);
            }
        }
        allStyles.sort(Comparator.comparing(BendingStyle::getName));
        int activeIdx = allStyles.indexOf(active);
        if (activeIdx < 0) {
            return;
        }

        RenderSystem.enableBlend();

        // Next bending icon (bottom-right of active icon, 35x35, 50% alpha)
        if (allStyles.size() > 1) {
            BendingStyle next = allStyles.get((activeIdx + 1) % allStyles.size());
            drawBendingIcon(graphics, data, screenW, screenH, 50, 5, next, 35, 35, alpha * 0.5F);
        }

        // Previous bending icon (bottom-left of active icon, 35x35, 50% alpha)
        if (allStyles.size() > 2) {
            BendingStyle prev = allStyles.get((activeIdx - 1 + allStyles.size()) % allStyles.size());
            drawBendingIcon(graphics, data, screenW, screenH, -35, 5, prev, 35, 35, alpha * 0.5F);
        }

        // Active bending icon (center-above chi bar, 50x50, full alpha)
        drawBendingIcon(graphics, data, screenW, screenH, 0, -30, active, 50, 50, alpha);

        // Compact cooldown / Chi recovery bar + sub-element family indicator dots under active icon
        int barX = screenW - 85;
        int barY = screenH - 38;
        float maxChi = Math.max(1.0F, data.chi().getMaxChi());
        float availChi = data.chi().getAvailableChi();
        float chiRatio = Math.max(0.0F, Math.min(1.0F, availChi / maxChi));
        if (chiRatio < 0.99F) {
            int barW = 50;
            int fillW = Math.round(barW * chiRatio);
            graphics.fill(barX, barY, barX + barW, barY + 3, 0x99101218);
            int barCol = chiRatio < 0.25F ? 0xFFFF5555 : 0xFF40D8FF;
            graphics.fill(barX, barY, barX + fillW, barY + 3, barCol);
        }
        UUID parentId = active.getParentBendingId() != null ? active.getParentBendingId() : active.getId();
        int familyCount = 0;
        int familyPos = 0;
        for (BendingStyle st : allStyles) {
            if (parentId.equals(st.getId()) || parentId.equals(st.getParentBendingId())) {
                if (st.getId().equals(active.getId())) {
                    familyPos = familyCount;
                }
                familyCount++;
            }
        }
        if (familyCount > 1) {
            int dotY = barY + 5;
            int totalDotW = familyCount * 6 - 2;
            int dotStartX = barX + (50 - totalDotW) / 2;
            for (int d = 0; d < familyCount; d++) {
                int col = (d == familyPos) ? 0xFFFFD84D : 0x88CCCCCC;
                graphics.fill(dotStartX + d * 6, dotY, dotStartX + d * 6 + 4, dotY + 3, col);
            }
        }

        // Glowing Avatar State medallion badge when active
        if (AvatarStateHandler.isInAvatarState(player)) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            graphics.blit(AVATAR_STATE_ICON, screenW - 76, screenH - 126, 32, 32, 0.0F, 0.0F, 64, 64, 64, 64);
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void drawBendingIcon(
            GuiGraphics graphics,
            BendingData data,
            int screenW,
            int screenH,
            int xOff,
            int yOff,
            BendingStyle style,
            int width,
            int height,
            float alpha
    ) {
        int x = screenW - 85 + xOff;
        int y = screenH - 60 + yOff;
        int totalLevel = 0;
        for (Ability ability : style.getAllAbilities()) {
            AbilityData ad = data.getAbilityData(ability.getName());
            if (!ad.isLocked()) {
                totalLevel += ad.getLevel() + 1;
            }
        }
        ResourceLocation tex = AvatarUiTextures.getBendingIconTexture(style.getId(), totalLevel);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        // textures/gui/icon/<style>.png are 64x64
        graphics.blit(tex, x, y, width, height, 0.0F, 0.0F, 64, 64, 64, 64);
    }
}
