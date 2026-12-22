package com.crowsofwar.avatar.util.data;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public class TemporaryWaterLocation {
    private final AvatarWorldData data;
    private final BlockPos pos;
    private final ResourceLocation dimension;
    private int ticks;

    public TemporaryWaterLocation(AvatarWorldData data, BlockPos pos, ResourceLocation dimension, int ticks) {
        this.data = data;
        this.pos = pos;
        this.dimension = dimension;
        this.ticks = ticks;
    }

    public AvatarWorldData getData() {
        return this.data;
    }

    public BlockPos getPos() {
        return this.pos;
    }

    public ResourceLocation getDimension() {
        return this.dimension;
    }

    public int getTicks() {
        return this.ticks;
    }

    public void decrementTicks() {
        this.ticks--;
        this.data.setDirty();
    }
}
