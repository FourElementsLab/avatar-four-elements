package com.crowsofwar.avatar.client.gui.skills;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.client.gui.AvatarGui;
import com.crowsofwar.avatar.client.gui.AvatarUiTextures;
import com.crowsofwar.avatar.client.gui.ContainerGetBending;
import com.crowsofwar.avatar.config.ConfigSkills;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketSUnlockBending;
import com.crowsofwar.avatar.util.data.BendingData;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

/**
 * Exact 1:1 port of src_decompiled GetBendingGui:
 * - No gray modal box or vanilla button; renders directly over darkened world background
 * - Bold title (1.5x) + wrapped guide text
 * - Original getbending.png 3-scroll slot frame (u=0, v=0, 70x34)
 * - Original getbending.png 60x60 elemental unlock buttons (u=0/120, hover +60, v=124/184) scaled to 34x34
 * - Original getbending.png player inventory frame (u=0, v=34, 176x90) at the bottom
 */
public class GetBendingGui extends AbstractContainerScreen<ContainerGetBending> implements AvatarGui {
    private static final List<UUID> BUTTON_ORDER = List.of(
            BendingStyleIds.EARTH,
            BendingStyleIds.FIRE,
            BendingStyleIds.WATER,
            BendingStyleIds.AIR
    );
    private static final int BTN_DRAW_SIZE = 34;
    private static final Random RANDOM = new Random();

    public GetBendingGui(ContainerGetBending menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = ContainerGetBending.GUI_WIDTH;
        this.imageHeight = ContainerGetBending.GUI_HEIGHT;
    }

    private List<UUID> getVisibleBendingIds() {
        List<UUID> eligible = this.menu.getEligibleBending();
        if (!eligible.isEmpty()) {
            return eligible;
        }
        if (this.minecraft != null && this.minecraft.player != null) {
            if (this.minecraft.player.isCreative()) {
                return BUTTON_ORDER;
            }
            BendingData data = BendingData.get(this.minecraft.player);
            if (data != null && data.getAllBendingIds().isEmpty()) {
                return BUTTON_ORDER;
            }
        }
        return List.of();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.menu.getIncompatibleMsgTicks() > 0) {
            this.menu.decrementIncompatibleMsgTicks(1.0F);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        int cx = this.leftPos + this.imageWidth / 2;

        // Bold 1.4x title
        String titleStr = ChatFormatting.BOLD + I18n.get("avatar.getBending.title");
        graphics.pose().pushPose();
        graphics.pose().translate(cx, this.topPos + 4, 0.0F);
        graphics.pose().scale(1.4F, 1.4F, 1.0F);
        graphics.drawCenteredString(this.font, titleStr, 0, 0, 0xFFFFFF);
        graphics.pose().popPose();

        // Guide instructions
        if (I18n.exists("avatar.getBending.guide")) {
            List<FormattedCharSequence> lines = this.font.split(Component.literal(I18n.get("avatar.getBending.guide")), Math.min(260, this.width - 32));
            int gy = this.topPos + 22;
            for (int i = 0; i < Math.min(3, lines.size()); i++) {
                graphics.drawCenteredString(this.font, lines.get(i), cx, gy + i * (this.font.lineHeight + 1), 0xE0E0E0);
            }
        }

        boolean firstPick = this.menu.isFirstElementPick();

        // Only draw 3-scroll slot frame for 2nd+ elements (clean scroll-free layout for 1st element pick!)
        if (!firstPick) {
            graphics.blit(
                    AvatarUiTextures.GET_BENDING,
                    this.leftPos + ContainerGetBending.SCROLL_FRAME_X,
                    this.topPos + ContainerGetBending.SCROLL_FRAME_Y,
                    0, 0, 70, 34, 256, 256
            );
        }

        // Original getbending.png player inventory frame (u=0, v=34, 176x90)
        graphics.blit(
                AvatarUiTextures.GET_BENDING,
                this.leftPos + ContainerGetBending.INV_FRAME_X,
                this.topPos + ContainerGetBending.INV_FRAME_Y,
                0, 34, 176, 90, 256, 256
        );

        // Hardcore mode only locks 2nd+ elements; 1st element is always freely selectable (canonically born with it)
        boolean hardcoreLocked = !firstPick && ConfigSkills.isHardcoreCanonUnlock()
                && (this.minecraft == null || this.minecraft.player == null || !this.minecraft.player.isCreative());
        if (hardcoreLocked) {
            graphics.drawCenteredString(this.font, ChatFormatting.GOLD + I18n.get("avatar.hardcore.gui_hint"), cx, this.topPos + 104, 0xFFCC44);
        }
        List<UUID> visible = hardcoreLocked ? List.of() : getVisibleBendingIds();
        int btnY = firstPick ? (this.topPos + 56) : (this.topPos + 92);
        if (!visible.isEmpty()) {
            int step = BTN_DRAW_SIZE + 6;
            int totalW = visible.size() * step - 6;
            int startX = cx - totalW / 2;

            for (int i = 0; i < visible.size(); i++) {
                UUID id = visible.get(i);
                int spriteIdx = Math.max(0, BUTTON_ORDER.indexOf(id));
                int bx = startX + i * step;
                boolean hover = mouseX >= bx && mouseX <= bx + BTN_DRAW_SIZE && mouseY >= btnY && mouseY <= btnY + BTN_DRAW_SIZE;
                int u = (spriteIdx % 2) * 120 + (hover ? 60 : 0);
                int v = 124 + 60 * (spriteIdx / 2);
                graphics.blit(AvatarUiTextures.GET_BENDING, bx, btnY, BTN_DRAW_SIZE, BTN_DRAW_SIZE, u, v, 60, 60, 256, 256);
            }
        }

        // Random Destiny button: centered cleanly below the 4 elements on 1st pick, or beside scrolls for 2nd+
        if (visible.size() > 1) {
            int rx = firstPick ? (cx - 35) : (this.leftPos + ContainerGetBending.SCROLL_FRAME_X + 76);
            int ry = firstPick ? (this.topPos + 98) : (this.topPos + ContainerGetBending.SCROLL_FRAME_Y + 6);
            int rw = 70;
            int rh = 22;
            boolean rHover = mouseX >= rx && mouseX <= rx + rw && mouseY >= ry && mouseY <= ry + rh;
            int outer = 0xFF222222;
            int highlight = rHover ? 0xFF9BA8E0 : 0xFFFFFFFF;
            int shadow = rHover ? 0xFF4F598E : 0xFF555555;
            int face = rHover ? 0xFF7D88C4 : 0xFFC6C6C6;
            // Classic Minecraft beveled frame matching getbending.png
            graphics.fill(rx, ry, rx + rw, ry + rh, outer);
            graphics.fill(rx + 1, ry + 1, rx + rw - 1, ry + rh - 1, shadow);
            graphics.fill(rx + 1, ry + 1, rx + rw - 2, ry + rh - 2, highlight);
            graphics.fill(rx + 2, ry + 2, rx + rw - 2, ry + rh - 2, face);
            // Random Destiny 4-element medallion icon
            graphics.blit(AvatarUiTextures.RANDOM_DESTINY_ICON, rx + 4, ry + 3, 16, 16, 0, 0, 16, 16, 16, 16);
            // Crisp label matching Minecraft GUI text contrast
            int textColor = rHover ? 0xFFFFFFFF : 0xFF2B2B2B;
            graphics.drawString(this.font, I18n.get("avatar.getBending.random"), rx + 23, ry + 7, textColor, rHover);
        }

        // Incompatible scroll warning message
        float ticks = this.menu.getIncompatibleMsgTicks();
        if (ticks > 0.0F) {
            float alpha = ticks > 40.0F ? 1.0F : ticks / 40.0F;
            int a = Math.max(4, (int) (alpha * 255.0F)) << 24;
            String err = I18n.get("avatar.getBending.incompatible");
            graphics.drawCenteredString(this.font, err, cx, this.topPos + 124, a | 0xFF5555);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            boolean firstPick = this.menu.isFirstElementPick();
            boolean hardcoreLocked = !firstPick && ConfigSkills.isHardcoreCanonUnlock()
                    && (this.minecraft == null || this.minecraft.player == null || !this.minecraft.player.isCreative());
            List<UUID> visible = hardcoreLocked ? List.of() : getVisibleBendingIds();
            if (!visible.isEmpty()) {
                int cx = this.leftPos + this.imageWidth / 2;
                if (visible.size() > 1) {
                    int rx = firstPick ? (cx - 35) : (this.leftPos + ContainerGetBending.SCROLL_FRAME_X + 76);
                    int ry = firstPick ? (this.topPos + 98) : (this.topPos + ContainerGetBending.SCROLL_FRAME_Y + 6);
                    int rw = 70;
                    int rh = 22;
                    if (mouseX >= rx && mouseX <= rx + rw && mouseY >= ry && mouseY <= ry + rh) {
                        UUID id = visible.get(RANDOM.nextInt(visible.size()));
                        if (this.minecraft != null) {
                            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.15F));
                        }
                        AvatarNetwork.sendToServer(new PacketSUnlockBending(id));
                        this.onClose();
                        return true;
                    }
                }
                int step = BTN_DRAW_SIZE + 6;
                int totalW = visible.size() * step - 6;
                int startX = cx - totalW / 2;
                int btnY = firstPick ? (this.topPos + 56) : (this.topPos + 92);

                for (int i = 0; i < visible.size(); i++) {
                    int bx = startX + i * step;
                    if (mouseX >= bx && mouseX <= bx + BTN_DRAW_SIZE && mouseY >= btnY && mouseY <= btnY + BTN_DRAW_SIZE) {
                        UUID id = visible.get(i);
                        if (this.minecraft != null) {
                            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                        }
                        AvatarNetwork.sendToServer(new PacketSUnlockBending(id));
                        this.onClose();
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.render(graphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(graphics, mouseX, mouseY);
        boolean firstPick = this.menu.isFirstElementPick();
        boolean hardcoreLocked = !firstPick && ConfigSkills.isHardcoreCanonUnlock()
                && (this.minecraft == null || this.minecraft.player == null || !this.minecraft.player.isCreative());
        List<UUID> visible = hardcoreLocked ? List.of() : getVisibleBendingIds();
        if (!visible.isEmpty()) {
            int cx = this.leftPos + this.imageWidth / 2;
            if (visible.size() > 1) {
                int rx = firstPick ? (cx - 35) : (this.leftPos + ContainerGetBending.SCROLL_FRAME_X + 76);
                int ry = firstPick ? (this.topPos + 98) : (this.topPos + ContainerGetBending.SCROLL_FRAME_Y + 6);
                if (mouseX >= rx && mouseX <= rx + 70 && mouseY >= ry && mouseY <= ry + 22) {
                    graphics.renderTooltip(this.font, Component.translatable("avatar.getBending.random_tooltip"), mouseX, mouseY);
                    return;
                }
            }
            int step = BTN_DRAW_SIZE + 6;
            int totalW = visible.size() * step - 6;
            int startX = cx - totalW / 2;
            int btnY = firstPick ? (this.topPos + 56) : (this.topPos + 92);
            for (int i = 0; i < visible.size(); i++) {
                int bx = startX + i * step;
                if (mouseX >= bx && mouseX <= bx + BTN_DRAW_SIZE && mouseY >= btnY && mouseY <= btnY + BTN_DRAW_SIZE) {
                    String name = BendingStyles.getName(visible.get(i));
                    if (name != null) {
                        graphics.renderTooltip(this.font, Component.translatable("avatar." + name), mouseX, mouseY);
                    }
                    break;
                }
            }
        }
    }
}
