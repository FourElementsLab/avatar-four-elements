package com.crowsofwar.avatar.util.data;

import net.minecraft.core.BlockPos;

public class ScheduledDestroyBlock {
    private final AvatarWorldData data;
    private final BlockPos pos;
    private final boolean drop;
    private final int fortune;
    private int ticks;

    public ScheduledDestroyBlock(AvatarWorldData avatarWorldData, BlockPos pos, int ticks, boolean drop, int fortune) {
        this.data = avatarWorldData;
        this.pos = pos;
        this.ticks = ticks;
        this.fortune = fortune;
        this.drop = drop;
    }

    public int getTicks() {
        return this.ticks;
    }

    public void decrementTicks() {
        this.ticks--;
        this.data.setDirty();
    }

    public BlockPos getPos() {
        return this.pos;
    }

    public boolean isDrop() {
        return this.drop;
    }

    public int getFortune() {
        return this.fortune;
    }
}
