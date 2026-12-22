package com.crowsofwar.avatar.client.gui;

import net.minecraft.world.SimpleContainer;

/**
 * 9-slot Ostrich Horse inventory (1 row ChestMenu):
 * Slot 0 = Saddle, Slot 1 = Ostrich/Horse Armor, Slots 2..8 = Saddlebag storage.
 */
public class InventoryOstrichChest extends SimpleContainer {
    public static final int SLOT_SADDLE = 0;
    public static final int SLOT_ARMOR = 1;
    public static final int SIZE = 9;

    public InventoryOstrichChest() {
        super(SIZE);
    }
}
