package com.crowsofwar.avatar.client.gui;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import com.crowsofwar.avatar.registry.AvatarMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class ContainerBisonChest extends AbstractContainerMenu {
    private final Container bisonInventory;
    @Nullable
    private final EntitySkyBison bison;

    public static ContainerBisonChest fromNetwork(int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        Entity entity = playerInventory.player.level().getEntity(entityId);
        if (entity instanceof EntitySkyBison skyBison) {
            return new ContainerBisonChest(containerId, playerInventory, skyBison.getInventory(), skyBison, playerInventory.player);
        }
        return new ContainerBisonChest(containerId, playerInventory, new InventoryBisonChest(27), null, playerInventory.player);
    }

    public ContainerBisonChest(
            int containerId,
            Inventory playerInventory,
            Container bisonInventory,
            @Nullable EntitySkyBison bison,
            Player player
    ) {
        super(AvatarMenus.BISON_CHEST.get(), containerId);
        this.bisonInventory = bisonInventory;
        this.bison = bison;
        bisonInventory.startOpen(player);

        // Saddle slot (index 0)
        this.addSlot(new Slot(bisonInventory, 0, 8, 18) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ScrollItemHelper.isBisonSaddle(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Armor slot (index 1)
        this.addSlot(new Slot(bisonInventory, 1, 8, 36) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ScrollItemHelper.isBisonArmor(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        int maxChestSlots = Math.max(0, Math.min(27, bisonInventory.getContainerSize() - 2));
        int slotsAdded = 0;
        outer:
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                if (slotsAdded >= maxChestSlots) {
                    break outer;
                }
                int index = 2 + r * 9 + c;
                int x = 80 + c * 18;
                int y = 18 + r * 18;
                this.addSlot(new Slot(bisonInventory, index, x, y));
                slotsAdded++;
            }
        }

        // Player inventory
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                int index = c + r * 9 + 9;
                int x = 44 + c * 18;
                int y = 84 + r * 18;
                this.addSlot(new Slot(playerInventory, index, x, y));
            }
        }

        // Player hotbar
        for (int i = 0; i < 9; i++) {
            this.addSlot(new Slot(playerInventory, i, 44 + i * 18, 142));
        }
    }

    @Nullable
    public EntitySkyBison getBison() {
        return this.bison;
    }

    public Container getBisonInventory() {
        return this.bisonInventory;
    }

    public int getChestSlotCount() {
        return Math.max(0, Math.min(27, this.bisonInventory.getContainerSize() - 2));
    }

    @Override
    public boolean stillValid(Player player) {
        if (!this.bisonInventory.stillValid(player)) {
            return false;
        }
        return this.bison == null || (this.bison.isAlive() && this.bison.distanceTo(player) < 8.0F);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stackInSlot = slot.getItem();
            result = stackInSlot.copy();
            int bisonSize = Math.min(this.bisonInventory.getContainerSize(), 29);
            if (index < bisonSize) {
                if (!this.moveItemStackTo(stackInSlot, bisonSize, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (this.getSlot(1).mayPlace(stackInSlot) && !this.getSlot(1).hasItem()) {
                if (!this.moveItemStackTo(stackInSlot, 1, 2, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (this.getSlot(0).mayPlace(stackInSlot) && !this.getSlot(0).hasItem()) {
                if (!this.moveItemStackTo(stackInSlot, 0, 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (bisonSize <= 2 || !this.moveItemStackTo(stackInSlot, 2, bisonSize, false)) {
                return ItemStack.EMPTY;
            }

            if (stackInSlot.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.bisonInventory.stopOpen(player);
    }
}
