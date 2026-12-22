package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.entity.data.SyncedEntity;
import com.crowsofwar.avatar.util.data.AvatarWorldData;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public abstract class AvatarEntity extends Entity {
    private static final EntityDataAccessor<Integer> SYNC_ID =
            SynchedEntityData.defineId(AvatarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> SYNC_OWNER =
            SynchedEntityData.defineId(AvatarEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<String> SYNC_ABILITY =
            SynchedEntityData.defineId(AvatarEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> SYNC_TIER =
            SynchedEntityData.defineId(AvatarEntity.class, EntityDataSerializers.INT);

    private final SyncedEntity<LivingEntity> ownerRef;

    protected boolean putsOutFires = false;
    protected boolean flammable = false;
    protected boolean pushStoneButton = false;
    protected boolean pushTrapDoor = false;
    protected boolean pushDoor = false;
    protected boolean pushRedstone = false;
    protected boolean setsFires = false;
    protected boolean lightTnt = false;

    private double powerRating = 0.0;
    @Nullable
    private UUID element = null;

    protected AvatarEntity(EntityType<? extends AvatarEntity> type, Level level) {
        super(type, level);
        this.ownerRef = new SyncedEntity<>(this, SYNC_OWNER);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        int avId = this.level() instanceof ServerLevel serverLevel
                ? AvatarWorldData.get(serverLevel).nextEntityId()
                : -1;
        builder.define(SYNC_ID, avId);
        builder.define(SYNC_OWNER, Optional.empty());
        builder.define(SYNC_ABILITY, "earth_control");
        builder.define(SYNC_TIER, 1);
    }

    @Nullable
    public static <T extends AvatarEntity> T lookupEntity(Level level, Class<T> cls, Predicate<T> predicate) {
        if (level instanceof ServerLevel serverLevel) {
            for (Entity ent : serverLevel.getAllEntities()) {
                if (cls.isInstance(ent)) {
                    T cast = cls.cast(ent);
                    if (predicate.test(cast)) {
                        return cast;
                    }
                }
            }
        }
        return null;
    }

    @Nullable
    public static <T extends AvatarEntity> T lookupControlledEntity(Level level, Class<T> cls, LivingEntity controller) {
        AABB search = controller.getBoundingBox().inflate(64.0);
        List<T> list = level.getEntitiesOfClass(cls, search, ent -> ent.getController() == controller);
        return list.isEmpty() ? null : list.get(0);
    }

    @Nullable
    public static <T extends AvatarEntity> T lookupOwnedEntity(Level level, Class<T> cls, LivingEntity owner) {
        AABB search = owner.getBoundingBox().inflate(64.0);
        List<T> list = level.getEntitiesOfClass(cls, search, ent -> ent.getOwner() == owner);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = this.getDeltaMovement();
        if (motion.lengthSqr() > 1.0E-7) {
            if (this.getController() == null && motion.lengthSqr() > 1.0E-5) {
                this.updateRotationFromVelocity(motion);
            }
            this.move(MoverType.SELF, motion);
        }
    }

    public void updateRotationFromVelocity(Vec3 vel) {
        double horiz = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
        if (horiz > 1.0E-5 || Math.abs(vel.y) > 1.0E-5) {
            float yaw = (float) (Mth.atan2(-vel.x, vel.z) * (180.0 / Math.PI));
            float pitch = (float) (Mth.atan2(-vel.y, horiz) * (180.0 / Math.PI));
            this.setYRot(yaw);
            this.setXRot(pitch);
            if (this.tickCount == 0) {
                this.yRotO = yaw;
                this.xRotO = pitch;
            }
        }
    }

    public int getAvId() {
        return this.entityData.get(SYNC_ID);
    }

    public void setAvId(int id) {
        this.entityData.set(SYNC_ID, id);
    }

    @Nullable
    public LivingEntity getOwner() {
        return this.ownerRef.getEntity();
    }

    public void setOwner(@Nullable LivingEntity owner) {
        this.ownerRef.setEntity(owner);
    }

    @Nullable
    public LivingEntity getController() {
        return null;
    }

    public String getAbilityName() {
        return this.entityData.get(SYNC_ABILITY);
    }

    public void setAbilityName(String abilityName) {
        this.entityData.set(SYNC_ABILITY, abilityName == null ? "" : abilityName);
    }

    public int getTier() {
        return this.entityData.get(SYNC_TIER);
    }

    public void setTier(int tier) {
        this.entityData.set(SYNC_TIER, tier);
    }

    public double getPowerRating() {
        return this.powerRating;
    }

    public void setPowerRating(double powerRating) {
        this.powerRating = powerRating;
    }

    @Nullable
    public UUID getElement() {
        return this.element;
    }

    public void setElement(@Nullable UUID element) {
        this.element = element;
    }

    public Vec3 velocity() {
        return this.getDeltaMovement();
    }

    public void setVelocity(Vec3 vel) {
        this.setDeltaMovement(vel);
        if (this.getController() == null && vel.lengthSqr() > 1.0E-5) {
            this.updateRotationFromVelocity(vel);
        }
        this.hurtMarked = true;
    }

    public boolean canCollideWith(Entity entity) {
        return entity != this && entity != this.getOwner() && entity.isAlive() && !entity.isSpectator();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("AvId")) {
            this.setAvId(tag.getInt("AvId"));
        }
        this.ownerRef.readFromNbt(tag, "Owner");
        if (tag.contains("Ability")) {
            this.setAbilityName(tag.getString("Ability"));
        }
        if (tag.contains("Tier")) {
            this.setTier(tag.getInt("Tier"));
        }
        this.powerRating = tag.getDouble("PowerRating");
        if (tag.hasUUID("Element")) {
            this.element = tag.getUUID("Element");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("AvId", this.getAvId());
        this.ownerRef.writeToNbt(tag, "Owner");
        tag.putString("Ability", this.getAbilityName());
        tag.putInt("Tier", this.getTier());
        tag.putDouble("PowerRating", this.powerRating);
        if (this.element != null) {
            tag.putUUID("Element", this.element);
        }
    }
}
