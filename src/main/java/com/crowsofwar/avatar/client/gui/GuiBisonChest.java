package com.crowsofwar.avatar.client.gui;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiBisonChest extends AbstractContainerScreen<ContainerBisonChest> implements AvatarGui {
    private float lastMouseX;
    private float lastMouseY;

    public GuiBisonChest(ContainerBisonChest menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 248;
        this.imageHeight = 166;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        if (this.menu.getChestSlotCount() <= 0) {
            for (int i = 1; i <= 3; i++) {
                String msg = I18n.get("avatar.bisonChestSlots" + i);
                graphics.drawString(this.font, msg, 80, this.font.lineHeight * (i + 1), 0xFFFFFF, true);
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int x = this.leftPos;
        int y = this.topPos;
        graphics.blit(AvatarUiTextures.BISON_INVENTORY, x, y, 0, 0, this.imageWidth, this.imageHeight);

        int rows = (int) Math.ceil(this.menu.getChestSlotCount() / 9.0);
        if (rows > 0) {
            graphics.blit(AvatarUiTextures.BISON_INVENTORY, x + 79, y + 17, 0, 166, 162, rows * 18);
        }

        EntitySkyBison bison = this.menu.getBison();
        if (bison != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    graphics,
                    x + 26, y + 18,
                    x + 75, y + 70,
                    14, 0.0625F,
                    this.lastMouseX, this.lastMouseY,
                    bison
            );
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        super.render(graphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
