package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.spirit.SpiritProjectionHandler;
import com.crowsofwar.avatar.entity.mob.EntitySpiritBody;
import com.crowsofwar.avatar.util.AvatarEntityUtils;
import net.minecraft.world.entity.player.Player;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public abstract class EntityShield extends AvatarEntity implements ICustomHitbox, IShieldEntity {
    public static final EntityDataAccessor<Float> SYNC_HEALTH =
            SynchedEntityData.defineId(EntityShield.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> SYNC_MAX_HEALTH =
            SynchedEntityData.defineId(EntityShield.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> SYNC_SIZE =
            SynchedEntityData.defineId(EntityShield.class, EntityDataSerializers.FLOAT);

    public static final Set<String> UNPROTECTED_DAMAGE = Set.of("fall", "poison", "wither", "outOfWorld", "starve", "drown", "genericKill");

    protected EntityShield(EntityType<? extends EntityShield> type, Level level) {
        super(type, level);
        this.putsOutFires = true;
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_HEALTH, 20.0F);
        builder.define(SYNC_MAX_HEALTH, 20.0F);
        builder.define(SYNC_SIZE, 2.0F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SYNC_SIZE.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float size = this.getShieldSize();
        return EntityDimensions.scalable(size, size);
    }

    @Override
    @Nullable
    public Vec3 calculateIntercept(Vec3 origin, Vec3 endpoint, float fuzziness) {
        Vec3 line = endpoint.subtract(origin);
        double lenSqr = line.lengthSqr();
        if (lenSqr <= 1.0E-8) {
            return null;
        }
        double t = -origin.subtract(this.position()).dot(line) / lenSqr;
        Vec3 closestPoint = origin.add(line.scale(t));
        double dSquared = closestPoint.distanceToSqr(this.position());
        double rSquared = Math.pow(this.getShieldSize() + fuzziness, 2.0);
        if (dSquared > rSquared) {
            return null;
        }
        return closestPoint.subtract(line.normalize().scale(Math.sqrt(rSquared - dSquared)));
    }

    @Override
    public boolean contains(Vec3 point) {
        return point.distanceTo(AvatarEntityUtils.getMiddleOfEntity(this)) <= this.getShieldSize();
    }

    @Override
    @Nullable
    public LivingEntity getController() {
        return this.getOwner();
    }

    @Override
    public void tick() {
        super.tick();
        this.setDeltaMovement(Vec3.ZERO);
        LivingEntity owner = this.getOwner();
        if (owner == null || !owner.isAlive() || owner.isRemoved()) {
            if (!this.level().isClientSide) {
                this.discard();
            }
            return;
        }
        LivingEntity anchor = owner;
        if (owner instanceof Player player && SpiritProjectionHandler.isProjecting(player)) {
            EntitySpiritBody body = SpiritProjectionHandler.getSpiritBody(player.getUUID());
            if (body != null && body.isAlive()) {
                anchor = body;
            }
        }
        this.setPos(anchor.getX(), anchor.getY(), anchor.getZ());
        if (anchor.isOnFire()) {
            anchor.clearFire();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (amount <= 0.0F || UNPROTECTED_DAMAGE.contains(source.getMsgId())) {
            return false;
        }
        if (source.getEntity() != null && source.getEntity() == this.getOwner()) {
            return false;
        }
        // Negative maxHealth means unbreakable while active (e.g., Air Bubble Level 4-1)
        if (this.getMaxHealth() < 0.0F) {
            return true;
        }
        float nextHealth = this.getHealth() - amount;
        this.setHealth(nextHealth);
        if (nextHealth <= 0.0F && !this.level().isClientSide) {
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.0, this.getZ(), 18, 0.7, 0.7, 0.7, 0.12);
                sl.playSound(null, this.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.9F, 1.1F);
            }
            this.discard();
        }
        return true;
    }

    @Override
    public float getHealth() {
        return this.entityData.get(SYNC_HEALTH);
    }

    @Override
    public void setHealth(float health) {
        this.entityData.set(SYNC_HEALTH, Math.max(0.0F, health));
    }

    @Override
    public float getMaxHealth() {
        return this.entityData.get(SYNC_MAX_HEALTH);
    }

    @Override
    public void setMaxHealth(float maxHealth) {
        this.entityData.set(SYNC_MAX_HEALTH, maxHealth < 0.0F ? -1.0F : Math.max(1.0F, maxHealth));
    }

    @Override
    public float getShieldSize() {
        return this.entityData.get(SYNC_SIZE);
    }

    public void setShieldSize(float size) {
        this.entityData.set(SYNC_SIZE, Math.max(0.5F, size));
        this.refreshDimensions();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Health")) {
            this.setHealth(tag.getFloat("Health"));
        }
        if (tag.contains("MaxHealth")) {
            this.setMaxHealth(tag.getFloat("MaxHealth"));
        }
        if (tag.contains("Size")) {
            this.setShieldSize(tag.getFloat("Size"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Health", this.getHealth());
        tag.putFloat("MaxHealth", this.getMaxHealth());
        tag.putFloat("Size", this.getShieldSize());
    }
}
