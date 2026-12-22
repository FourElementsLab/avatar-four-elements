package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.IWaterEntity;
import com.crowsofwar.avatar.entity.data.SyncedEntity;
import java.util.List;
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

public class EntityIcePrison extends AvatarEntity implements IWaterEntity {
    private static final EntityDataAccessor<Optional<UUID>> SYNC_IMPRISONED =
            SynchedEntityData.defineId(EntityIcePrison.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> SYNC_IMPRISONED_TIME =
            SynchedEntityData.defineId(EntityIcePrison.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SYNC_MAX_IMPRISONED_TIME =
            SynchedEntityData.defineId(EntityIcePrison.class, EntityDataSerializers.INT);

    private final SyncedEntity<LivingEntity> imprisonedRef;

    public EntityIcePrison(EntityType<? extends EntityIcePrison> type, Level level) {
        super(type, level);
        this.imprisonedRef = new SyncedEntity<>(this, SYNC_IMPRISONED);
        this.setAbilityName("ice_prison");
        this.setElement(BendingStyleIds.ICE);
    }

    public static boolean isImprisoned(LivingEntity entity) {
        List<EntityIcePrison> prisons = entity.level().getEntitiesOfClass(
                EntityIcePrison.class,
                entity.getBoundingBox().inflate(3.0),
                prison -> prison.getImprisoned() == entity
        );
        return !prisons.isEmpty();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_IMPRISONED, Optional.empty());
        builder.define(SYNC_IMPRISONED_TIME, 80);
        builder.define(SYNC_MAX_IMPRISONED_TIME, 80);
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

    public int getMaxImprisonedTime() {
        return this.entityData.get(SYNC_MAX_IMPRISONED_TIME);
    }

    public void setMaxImprisonedTime(int ticks) {
        this.entityData.set(SYNC_MAX_IMPRISONED_TIME, Math.max(1, ticks));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.imprisonedRef.readFromNbt(tag, "Imprisoned");
        this.setImprisonedTime(tag.getInt("ImprisonedTime"));
        this.setMaxImprisonedTime(tag.getInt("MaxImprisonedTime"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        this.imprisonedRef.writeToNbt(tag, "Imprisoned");
        tag.putInt("ImprisonedTime", this.getImprisonedTime());
        tag.putInt("MaxImprisonedTime", this.getMaxImprisonedTime());
    }
}
