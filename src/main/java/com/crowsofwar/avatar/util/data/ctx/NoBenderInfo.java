package com.crowsofwar.avatar.util.data.ctx;

import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.BenderInfo;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class NoBenderInfo extends BenderInfo {
    @Override
    public boolean isPlayer() {
        return false;
    }

    @Nullable
    @Override
    public UUID getId() {
        return null;
    }

    @Nullable
    @Override
    public Bender find(Level level) {
        return null;
    }

    @Override
    public void writeToNbt(CompoundTag nbt) {
        nbt.putString("Type", "None");
    }
}
