package com.crowsofwar.avatar.util.data;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public class AvatarWorldData extends SavedData {
    public static final String WORLD_DATA_KEY = "avatarmod_world_data";

    private int nextEntityId = 1;
    private final List<ScheduledDestroyBlock> scheduledDestroyBlocks = new ArrayList<>();
    private final List<TemporaryWaterLocation> temporaryWater = new ArrayList<>();

    public AvatarWorldData() {
    }

    public static Factory<AvatarWorldData> factory() {
        return new Factory<>(AvatarWorldData::new, AvatarWorldData::load);
    }

    public static AvatarWorldData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(factory(), WORLD_DATA_KEY);
    }

    public static AvatarWorldData getDataFromLevel(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            return get(serverLevel);
        }
        throw new IllegalStateException("AvatarWorldData is designed to be used only on server side");
    }

    public static AvatarWorldData load(CompoundTag nbt, HolderLookup.Provider registries) {
        AvatarWorldData data = new AvatarWorldData();
        data.nextEntityId = Math.max(1, nbt.getInt("NextEntityId"));

        ListTag destroyList = nbt.getList("DestroyBlocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < destroyList.size(); i++) {
            CompoundTag compound = destroyList.getCompound(i);
            BlockPos pos = new BlockPos(compound.getInt("x"), compound.getInt("y"), compound.getInt("z"));
            data.scheduledDestroyBlocks.add(new ScheduledDestroyBlock(
                    data,
                    pos,
                    compound.getInt("Ticks"),
                    compound.getBoolean("Drop"),
                    compound.getInt("Fortune")
            ));
        }

        ListTag waterList = nbt.getList("TemporaryWater", Tag.TAG_COMPOUND);
        for (int i = 0; i < waterList.size(); i++) {
            CompoundTag compound = waterList.getCompound(i);
            BlockPos pos = new BlockPos(compound.getInt("x"), compound.getInt("y"), compound.getInt("z"));
            ResourceLocation dim = compound.contains("Dimension", Tag.TAG_STRING)
                    ? ResourceLocation.parse(compound.getString("Dimension"))
                    : Level.OVERWORLD.location();
            data.temporaryWater.add(new TemporaryWaterLocation(data, pos, dim, compound.getInt("Ticks")));
        }

        return data;
    }

    @Override
    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider registries) {
        nbt.putInt("NextEntityId", this.nextEntityId);

        ListTag destroyList = new ListTag();
        for (ScheduledDestroyBlock sdb : this.scheduledDestroyBlocks) {
            CompoundTag compound = new CompoundTag();
            compound.putInt("x", sdb.getPos().getX());
            compound.putInt("y", sdb.getPos().getY());
            compound.putInt("z", sdb.getPos().getZ());
            compound.putInt("Ticks", sdb.getTicks());
            compound.putBoolean("Drop", sdb.isDrop());
            compound.putInt("Fortune", sdb.getFortune());
            destroyList.add(compound);
        }
        nbt.put("DestroyBlocks", destroyList);

        ListTag waterList = new ListTag();
        for (TemporaryWaterLocation water : this.temporaryWater) {
            CompoundTag compound = new CompoundTag();
            compound.putInt("x", water.getPos().getX());
            compound.putInt("y", water.getPos().getY());
            compound.putInt("z", water.getPos().getZ());
            compound.putInt("Ticks", water.getTicks());
            compound.putString("Dimension", water.getDimension().toString());
            waterList.add(compound);
        }
        nbt.put("TemporaryWater", waterList);

        return nbt;
    }

    public int nextEntityId() {
        this.nextEntityId++;
        this.setDirty();
        return this.nextEntityId;
    }

    public List<ScheduledDestroyBlock> getScheduledDestroyBlocks() {
        return this.scheduledDestroyBlocks;
    }

    public void addScheduledDestroyBlock(BlockPos pos, int ticks, boolean drop, int fortune) {
        this.scheduledDestroyBlocks.add(new ScheduledDestroyBlock(this, pos, ticks, drop, fortune));
        this.setDirty();
    }

    public List<TemporaryWaterLocation> getTemporaryWaterLocations() {
        return this.temporaryWater;
    }

    public void addTemporaryWaterLocation(ServerLevel level, BlockPos pos) {
        this.addTemporaryWaterLocation(level.dimension().location(), pos, 15);
    }

    public void addTemporaryWaterLocation(ResourceLocation dimension, BlockPos pos, int ticks) {
        this.temporaryWater.add(new TemporaryWaterLocation(this, pos, dimension, ticks));
        this.setDirty();
    }
}
