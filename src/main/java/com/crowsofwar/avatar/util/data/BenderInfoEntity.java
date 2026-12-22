package com.crowsofwar.avatar.util.data;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BenderInfoEntity extends BenderInfo {
    private final UUID entityId;

    public BenderInfoEntity(@NotNull UUID entityId) {
        this.entityId = Objects.requireNonNull(entityId);
    }

    @Override
    public boolean isPlayer() {
        return false;
    }

    @NotNull
    @Override
    public UUID getId() {
        return this.entityId;
    }

    @Nullable
    @Override
    public Bender find(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            Entity entity = serverLevel.getEntity(this.entityId);
            if (entity instanceof LivingEntity living) {
                return Bender.get(living);
            }
        }
        return null;
    }
}
