package com.crowsofwar.avatar.client.gui;

import net.minecraft.world.SimpleContainer;

public class InventoryBisonChest extends SimpleContainer {
    public InventoryBisonChest(int size) {
        super(Math.max(2, size));
    }
}
