package com.crowsofwar.avatar.blocks;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class CloudBlock extends HalfTransparentBlock {
    private final DyeColor color;

    public CloudBlock(DyeColor color, BlockBehaviour.Properties properties) {
        super(properties);
        this.color = color;
    }

    public DyeColor getColor() {
        return this.color;
    }
}
