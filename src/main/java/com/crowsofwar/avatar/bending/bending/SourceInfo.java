package com.crowsofwar.avatar.bending.bending;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class SourceInfo {
    private BlockState state;
    @Nullable
    private Level level;
    private int time;
    private BlockPos pos;

    public SourceInfo() {
        this.state = Blocks.AIR.defaultBlockState();
        this.time = -1;
        this.pos = BlockPos.ZERO;
    }

    public SourceInfo(BlockState state, @Nullable Level level, BlockPos pos) {
        this(state, level, -1, pos);
    }

    public SourceInfo(BlockState state, @Nullable Level level, int time, BlockPos pos) {
        this.state = state;
        this.level = level;
        this.time = time;
        this.pos = pos;
    }

    public void setState(BlockState state) {
        this.state = state;
    }

    public BlockState getBlockState() {
        return this.state;
    }

    @Nullable
    public Level getLevel() {
        return this.level;
    }

    public void setLevel(@Nullable Level level) {
        this.level = level;
    }

    public int getTime() {
        return this.time;
    }

    public void setTime(int time) {
        this.time = time;
    }

    public BlockPos getBlockPos() {
        return this.pos;
    }

    public void setBlockPos(BlockPos pos) {
        this.pos = pos;
    }

    public void writeToBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.time);
        buf.writeBlockPos(this.pos);
        buf.writeVarInt(Block.getId(this.state));
    }

    public SourceInfo readFromBytes(FriendlyByteBuf buf) {
        this.time = buf.readVarInt();
        this.pos = buf.readBlockPos();
        this.state = Block.stateById(buf.readVarInt());
        return this;
    }

    public void writeToNbt(CompoundTag nbt) {
        nbt.putInt("BlockTime", this.time);
        nbt.put("BlockState", NbtUtils.writeBlockState(this.state));
        nbt.putIntArray("BlockPos", new int[]{this.pos.getX(), this.pos.getY(), this.pos.getZ()});
    }

    public SourceInfo readFromNbt(CompoundTag nbt, @Nullable HolderLookup.Provider registries) {
        if (nbt.contains("BlockTime")) {
            this.time = nbt.getInt("BlockTime");
        }
        if (registries != null && nbt.contains("BlockState")) {
            this.state = NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), nbt.getCompound("BlockState"));
        } else {
            this.state = Blocks.AIR.defaultBlockState();
        }
        int[] blockPos = nbt.getIntArray("BlockPos");
        if (blockPos.length >= 3) {
            this.pos = new BlockPos(blockPos[0], blockPos[1], blockPos[2]);
        } else {
            this.pos = BlockPos.ZERO;
        }
        return this;
    }
}
