package com.crowsofwar.avatar.client.gui;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.registry.AvatarMenus;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Container for SkillsGui.
 * Coordinates are relative to the BOTTOM_RIGHT inventory panel origin (leftPos = screenW - 169, topPos = screenH - 83),
 * matching skillmenu.png (u=0, v=54, 169x83) with exact 7px padding and 4px hotbar gap.
 */
public class ContainerSkillsGui extends AbstractContainerMenu {
    public static final int INV_PANEL_W = 169;
    public static final int INV_PANEL_H = 83;

    public static final int SCROLL_SLOT_0_X = 8;
    public static final int SCROLL_SLOT_0_Y = -26;
    public static final int SCROLL_SLOT_1_X = 32;
    public static final int SCROLL_SLOT_1_Y = -26;

    private final Player player;
    private final UUID bendingId;
    private final SkillsGuiInventory inventory;
    private int invIndex;
    private int hotbarIndex;
    private boolean inventoryActive = false;
    private boolean scrollSlot0Active = false;
    private boolean scrollSlot1Active = false;

    public static ContainerSkillsGui fromNetwork(int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        UUID id = buf.isReadable() ? buf.readUUID() : BendingStyleIds.AIR;
        return new ContainerSkillsGui(containerId, playerInventory, id);
    }

    public ContainerSkillsGui(int containerId, Inventory playerInventory, UUID bendingId) {
        super(AvatarMenus.SKILLS_GUI.get(), containerId);
        this.player = playerInventory.player;
        this.bendingId = bendingId;
        this.inventory = new SkillsGuiInventory();

        // Scroll slot 0
        this.addSlot(new Slot(this.inventory, 0, SCROLL_SLOT_0_X, SCROLL_SLOT_0_Y) {
            @Override
            public boolean isActive() {
                return ContainerSkillsGui.this.scrollSlot0Active;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                Slot other = ContainerSkillsGui.this.getSlot(1);
                return ScrollItemHelper.accepts(stack, bendingId) && !other.hasItem();
            }
        });

        // Scroll slot 1 (used for branching path 2 at level 3 -> 4)
        this.addSlot(new Slot(this.inventory, 1, SCROLL_SLOT_1_X, SCROLL_SLOT_1_Y) {
            @Override
            public boolean isActive() {
                return ContainerSkillsGui.this.scrollSlot1Active;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                Slot other = ContainerSkillsGui.this.getSlot(0);
                return ScrollItemHelper.accepts(stack, bendingId) && !other.hasItem();
            }
        });

        // Player inventory (9x3 inside 169x83 panel: x=8..152, y=8..44)
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                int id = c + r * 9 + 9;
                Slot slot = new Slot(playerInventory, id, 8 + c * 18, 8 + r * 18) {
                    @Override
                    public boolean isActive() {
                        return ContainerSkillsGui.this.inventoryActive;
                    }
                };
                this.addSlot(slot);
                if (r == 0 && c == 0) {
                    this.invIndex = slot.index;
                }
            }
        }

        // Player hotbar (9x1 inside 169x83 panel: x=8..152, y=66)
        for (int i = 0; i < 9; i++) {
            Slot slot = new Slot(playerInventory, i, 8 + i * 18, 66) {
                @Override
                public boolean isActive() {
                    return ContainerSkillsGui.this.inventoryActive;
                }
            };
            this.addSlot(slot);
            if (i == 0) {
                this.hotbarIndex = slot.index;
            }
        }
    }

    public void setSlotsState(boolean invVisible, boolean slot0Visible, boolean slot1Visible) {
        this.inventoryActive = invVisible;
        this.scrollSlot0Active = invVisible && slot0Visible;
        this.scrollSlot1Active = invVisible && slot1Visible;
    }

    public boolean isScrollSlot0Active() {
        return this.scrollSlot0Active;
    }

    public boolean isScrollSlot1Active() {
        return this.scrollSlot1Active;
    }

    public UUID getBendingId() {
        return this.bendingId;
    }

    public SkillsGuiInventory getScrollInventory() {
        return this.inventory;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            ItemStack copy = stack.copy();
            if (index == 0 || index == 1) {
                if (!this.moveItemStackTo(stack, 2, 38, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, 2, false)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            return copy;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            this.clearContainer(player, this.inventory);
        }
    }

    public int getInvIndex() {
        return this.invIndex;
    }

    public int getHotbarIndex() {
        return this.hotbarIndex;
    }

    public Player getPlayer() {
        return this.player;
    }
}
