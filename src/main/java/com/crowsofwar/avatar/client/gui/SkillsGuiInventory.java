package com.crowsofwar.avatar.client.gui;

import net.minecraft.world.SimpleContainer;

public class SkillsGuiInventory extends SimpleContainer {
    public SkillsGuiInventory() {
        super(2);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}
