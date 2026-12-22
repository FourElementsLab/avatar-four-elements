package com.crowsofwar.avatar.entity.data;

import com.crowsofwar.avatar.util.AvatarEntityUtils;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public class SyncedEntity<T extends Entity> {
    private final Entity holder;
    private final EntityDataAccessor<Optional<UUID>> dataAccessor;
    @Nullable
    private T cachedEntity;

    public SyncedEntity(Entity holder, EntityDataAccessor<Optional<UUID>> dataAccessor) {
        this.holder = holder;
        this.dataAccessor = dataAccessor;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public T getEntity() {
        Optional<UUID> idOpt = this.holder.getEntityData().get(this.dataAccessor);
        if (idOpt.isEmpty()) {
            this.cachedEntity = null;
            return null;
        }
        UUID id = idOpt.get();
        if (this.cachedEntity == null || !this.cachedEntity.isAlive() || !this.cachedEntity.getUUID().equals(id)) {
            Entity found = AvatarEntityUtils.getEntityByUuid(this.holder.level(), id);
            if (found == null && this.holder.level().isClientSide) {
                List<Entity> matches = this.holder.level().getEntities(
                        this.holder,
                        this.holder.getBoundingBox().inflate(96.0),
                        e -> id.equals(e.getUUID())
                );
                if (!matches.isEmpty()) {
                    found = matches.get(0);
                }
            }
            this.cachedEntity = found != null ? (T) found : null;
        }
        return this.cachedEntity;
    }

    public void setEntity(@Nullable T entity) {
        this.cachedEntity = entity;
        this.holder.getEntityData().set(this.dataAccessor, entity == null ? Optional.empty() : Optional.of(entity.getUUID()));
    }

    @Nullable
    public UUID getEntityId() {
        return this.holder.getEntityData().get(this.dataAccessor).orElse(null);
    }

    public void setEntityId(@Nullable UUID uuid) {
        this.cachedEntity = null;
        this.holder.getEntityData().set(this.dataAccessor, Optional.ofNullable(uuid));
    }

    public void writeToNbt(CompoundTag tag, String key) {
        UUID id = this.getEntityId();
        if (id != null) {
            tag.putUUID(key, id);
        }
    }

    public void readFromNbt(CompoundTag tag, String key) {
        if (tag.hasUUID(key)) {
            this.setEntityId(tag.getUUID(key));
        } else {
            this.setEntityId(null);
        }
    }
}
