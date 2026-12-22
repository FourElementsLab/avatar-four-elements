package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.SyncedEntity;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class EntitySandPrison extends AvatarEntity {
    private static final EntityDataAccessor<Optional<UUID>> SYNC_IMPRISONED =
            SynchedEntityData.defineId(EntitySandPrison.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> SYNC_IMPRISONED_TIME =
            SynchedEntityData.defineId(EntitySandPrison.class, EntityDataSerializers.INT);

    private final SyncedEntity<LivingEntity> imprisonedRef;

    public EntitySandPrison(EntityType<? extends EntitySandPrison> type, Level level) {
        super(type, level);
        this.imprisonedRef = new SyncedEntity<>(this, SYNC_IMPRISONED);
        this.setAbilityName("sand_prison");
        this.setElement(BendingStyleIds.SAND);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_IMPRISONED, Optional.empty());
        builder.define(SYNC_IMPRISONED_TIME, 80);
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity imprisoned = this.getImprisoned();
        if (imprisoned == null || !imprisoned.isAlive()) {
            if (!this.level().isClientSide) {
                this.discard();
            }
            return;
        }
        imprisoned.setDeltaMovement(Vec3.ZERO);
        imprisoned.setPos(this.getX(), this.getY(), this.getZ());
        if (!this.level().isClientSide) {
            int remaining = this.getImprisonedTime() - 1;
            this.setImprisonedTime(remaining);
            if (remaining <= 0) {
                this.discard();
            }
        }
    }

    @Nullable
    public LivingEntity getImprisoned() {
        return this.imprisonedRef.getEntity();
    }

    public void setImprisoned(@Nullable LivingEntity entity) {
        this.imprisonedRef.setEntity(entity);
    }

    public int getImprisonedTime() {
        return this.entityData.get(SYNC_IMPRISONED_TIME);
    }

    public void setImprisonedTime(int ticks) {
        this.entityData.set(SYNC_IMPRISONED_TIME, Math.max(0, ticks));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.imprisonedRef.readFromNbt(tag, "Imprisoned");
        this.setImprisonedTime(tag.getInt("ImprisonedTime"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        this.imprisonedRef.writeToNbt(tag, "Imprisoned");
        tag.putInt("ImprisonedTime", this.getImprisonedTime());
    }
}
