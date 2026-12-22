package com.crowsofwar.avatar.client.gui.skills;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.client.gui.AvatarUiTextures;
import com.crowsofwar.avatar.client.uitools.UiComponent;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Original src_decompiled AbilityCard:
 * Renders the rounded white frame from skillmenu.png (u=200, v=137, 51x50) scaled up,
 * overlaid with the 256x256 radial ability icon. Hover slightly brightens and highlights the card.
 */
public class AbilityCard extends UiComponent {
    public static final int CARD_SIZE = 104;
    private static final int FRAME_DRAW_SIZE = 86;
    private static final int ICON_DRAW_SIZE = 66;

    private final Ability ability;
    private final Consumer<Ability> onSelect;

    public AbilityCard(Ability ability, Consumer<Ability> onSelect) {
        this.ability = ability;
        this.onSelect = onSelect;
    }

    public Ability getAbility() {
        return this.ability;
    }

    @Override
    public float width() {
        return CARD_SIZE;
    }

    @Override
    public float height() {
        return CARD_SIZE;
    }

    @Override
    protected void componentDraw(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        boolean hover = isMouseHover(mouseX, mouseY);
        BendingData data = this.mc.player != null ? BendingData.get(this.mc.player) : null;
        AbilityData abilityData = data != null ? data.getAbilityData(this.ability.getName()) : null;
        boolean locked = abilityData != null && abilityData.isLocked() && (this.mc.player == null || !this.mc.player.isCreative());

        int frameOffset = (CARD_SIZE - FRAME_DRAW_SIZE) / 2;
        int iconOffset = (CARD_SIZE - ICON_DRAW_SIZE) / 2;

        RenderSystem.enableBlend();

        // Rounded frame from skillmenu.png (u=200, v=137, 51x50 in 256x256 atlas)
        float frameTint = hover ? 1.0F : (locked ? 0.65F : 0.92F);
        RenderSystem.setShaderColor(frameTint, frameTint, frameTint, 1.0F);
        graphics.blit(AvatarUiTextures.SKILLS_GUI, frameOffset, frameOffset, FRAME_DRAW_SIZE, FRAME_DRAW_SIZE, 200.0F, 137.0F, 51, 50, 256, 256);

        // Full 256x256 radial icon centered over the frame (matches src_decompiled AbilityCard)
        float iconTint = locked ? 0.45F : (hover ? 1.15F : 1.0F);
        RenderSystem.setShaderColor(iconTint, iconTint, iconTint, 1.0F);
        ResourceLocation iconTex = AvatarUiTextures.getAbilityTexture(this.ability);
        graphics.blit(iconTex, iconOffset, iconOffset, ICON_DRAW_SIZE, ICON_DRAW_SIZE, 0.0F, 0.0F, 256, 256, 256, 256);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        if (locked) {
            int badgeSize = 18;
            int bx = frameOffset + FRAME_DRAW_SIZE - badgeSize - 4;
            int by = frameOffset + FRAME_DRAW_SIZE - badgeSize - 4;
            graphics.blit(AvatarUiTextures.ABILITY_LOCKED_SEAL, bx, by, badgeSize, badgeSize, 0.0F, 0.0F, 16, 16, 16, 16);
        }
    }

    @Override
    public boolean click(int button) {
        if (button == 0 && this.onSelect != null) {
            this.onSelect.accept(this.ability);
            return true;
        }
        return false;
    }
}
