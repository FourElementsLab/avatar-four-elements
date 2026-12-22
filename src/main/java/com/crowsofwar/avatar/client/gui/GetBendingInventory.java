package com.crowsofwar.avatar.client.gui;

import net.minecraft.world.SimpleContainer;

public class GetBendingInventory extends SimpleContainer {
    public GetBendingInventory() {
        super(3);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}
