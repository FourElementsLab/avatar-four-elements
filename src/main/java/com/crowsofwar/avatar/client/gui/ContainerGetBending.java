package com.crowsofwar.avatar.client.gui;

import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.registry.AvatarMenus;
import com.crowsofwar.avatar.util.data.BendingData;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Container for GetBendingGui matching getbending.png exact sprite coordinates:
 * - Scroll slots frame (70x34) at (53, 52) -> 3 slots at (61 + i*18, 62)
 * - Inventory frame (176x90) at (0, 134) -> 9x3 at (8 + c*18, 142 + r*18), hotbar at (8 + i*18, 200)
 */
public class ContainerGetBending extends AbstractContainerMenu {
    public static final int GUI_WIDTH = 176;
    public static final int GUI_HEIGHT = 224;
    public static final int SCROLL_FRAME_X = 53;
    public static final int SCROLL_FRAME_Y = 52;
    public static final int INV_FRAME_X = 0;
    public static final int INV_FRAME_Y = 134;

    private final GetBendingInventory inventory = new GetBendingInventory();
    private final boolean firstElementPick;
    private int invIndex;
    private int hotbarIndex;
    private float incompatibleMsgTicks = -1.0F;

    public static ContainerGetBending fromNetwork(int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        return new ContainerGetBending(containerId, playerInventory);
    }

    public ContainerGetBending(int containerId, Inventory playerInventory) {
        super(AvatarMenus.GET_BENDING.get(), containerId);
        BendingData bd = playerInventory.player != null ? BendingData.get(playerInventory.player) : null;
        this.firstElementPick = (bd != null && bd.getAllBendingIds().isEmpty());
        int slotY = this.firstElementPick ? -10000 : (SCROLL_FRAME_Y + 10);
        int slotX0 = this.firstElementPick ? -10000 : (SCROLL_FRAME_X + 8);
        int slotX1 = this.firstElementPick ? -10000 : (SCROLL_FRAME_X + 26);
        int slotX2 = this.firstElementPick ? -10000 : (SCROLL_FRAME_X + 44);
        this.addSlot(new ScrollSlot(this.inventory, 0, slotX0, slotY));
        this.addSlot(new ScrollSlot(this.inventory, 1, slotX1, slotY));
        this.addSlot(new ScrollSlot(this.inventory, 2, slotX2, slotY));

        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                int id = c + r * 9 + 9;
                Slot slot = new Slot(playerInventory, id, INV_FRAME_X + 8 + c * 18, INV_FRAME_Y + 8 + r * 18);
                this.addSlot(slot);
                if (r == 0 && c == 0) {
                    this.invIndex = slot.index;
                }
            }
        }

        for (int i = 0; i < 9; i++) {
            Slot slot = new Slot(playerInventory, i, INV_FRAME_X + 8 + i * 18, INV_FRAME_Y + 66);
            this.addSlot(slot);
            if (i == 0) {
                this.hotbarIndex = slot.index;
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            ItemStack copy = stack.copy();
            if (index >= 0 && index <= 2) {
                if (!this.moveItemStackTo(stack, 3, 39, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, 3, false)) {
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

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    public boolean isFirstElementPick() {
        return this.firstElementPick;
    }

    public int getSize() {
        return this.inventory.getContainerSize();
    }

    public int getInvIndex() {
        return this.invIndex;
    }

    public int getHotbarIndex() {
        return this.hotbarIndex;
    }

    public float getIncompatibleMsgTicks() {
        return this.incompatibleMsgTicks;
    }

    public void decrementIncompatibleMsgTicks(float amount) {
        this.incompatibleMsgTicks -= amount;
    }

    public void clearScrolls() {
        for (int i = 0; i <= 2; i++) {
            this.inventory.setItem(i, ItemStack.EMPTY);
        }
    }

    public List<UUID> getEligibleBending() {
        UUID foundId = null;
        for (int i = 0; i <= 2; i++) {
            Slot slot = this.getSlot(i);
            if (!slot.hasItem()) {
                return Collections.emptyList();
            }
            UUID bendingId = ScrollItemHelper.getBendingId(slot.getItem());
            if (bendingId != null) {
                if (foundId != null && !foundId.equals(bendingId)) {
                    return Collections.emptyList();
                }
                foundId = bendingId;
            }
        }
        return foundId == null ? BendingStyles.allMainIds() : List.of(foundId);
    }

    private class ScrollSlot extends Slot {
        public ScrollSlot(Container container, int index, int xPosition, int yPosition) {
            super(container, index, xPosition, yPosition);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (ContainerGetBending.this.firstElementPick) {
                return false;
            }
            if (!ScrollItemHelper.isScroll(stack)) {
                return false;
            }
            for (int i = 0; i <= 2; i++) {
                ItemStack existing = ContainerGetBending.this.getSlot(i).getItem();
                if (!existing.isEmpty() && !ScrollItemHelper.isCompatible(stack, existing)) {
                    ContainerGetBending.this.incompatibleMsgTicks = 100.0F;
                    return false;
                }
            }
            return true;
        }
    }
}
