package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.Behavior;
import com.crowsofwar.avatar.entity.data.CloudburstBehavior;
import com.crowsofwar.avatar.util.AvatarDataSerializers;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class EntityCloudBall extends EntityOffensive {
    private static final EntityDataAccessor<Optional<Behavior<?>>> SYNC_CLOUDBURST_BEHAVIOR =
            SynchedEntityData.defineId(EntityCloudBall.class, AvatarDataSerializers.BEHAVIOR_SERIALIZER);
    private static final EntityDataAccessor<Float> SYNC_SIZE =
            SynchedEntityData.defineId(EntityCloudBall.class, EntityDataSerializers.FLOAT);

    public EntityCloudBall(EntityType<? extends EntityCloudBall> type, Level level) {
        super(type, level);
        this.setAbilityName("cloudburst");
        this.setElement(BendingStyleIds.AIR);
        this.setDamageTypeKey(AvatarDamageSource.AIR);
        this.putsOutFires = true;
        this.setLifeTime(100);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_CLOUDBURST_BEHAVIOR, Optional.of(new CloudburstBehavior.Idle()));
        builder.define(SYNC_SIZE, 1.0F);
    }

    @Override
    @Nullable
    public LivingEntity getController() {
        return this.getCloudburstBehavior() instanceof CloudburstBehavior.PlayerControlled ? this.getOwner() : null;
    }

    @Override
    protected void spawnClientParticles() {
        for (int i = 0; i < 3; i++) {
            double ox = (this.random.nextDouble() - 0.5) * 0.6;
            double oy = (this.random.nextDouble() - 0.5) * 0.6;
            double oz = (this.random.nextDouble() - 0.5) * 0.6;
            this.level().addParticle(ParticleTypes.WHITE_SMOKE, this.getX() + ox, this.getY() + 0.3 + oy, this.getZ() + oz, 0.0, 0.01, 0.0);
        }
    }

    private void triggerWindBurst() {
        if (this.level().isClientSide) {
            return;
        }
        float radius = Math.max(3.5F, this.getSize() * 3.0F);
        LivingEntity owner = this.getOwner();
        List<Entity> nearby = this.level().getEntities(this, this.getBoundingBox().inflate(radius), this::canCollideWith);
        DamageSource src = owner != null ? AvatarDamageSource.causeAirDamage(this.level(), this, owner) : null;
        for (Entity target : nearby) {
            Vec3 away = target.position().subtract(this.position());
            Vec3 dir = away.lengthSqr() > 1.0E-4 ? away.normalize() : new Vec3(0.0, 1.0, 0.0);
            target.push(dir.x * 1.4, Math.max(0.45, dir.y * 0.8 + 0.4), dir.z * 1.4);
            target.hurtMarked = true;
            if (owner != null && src != null && DamageUtils.isDamageable(owner, target) && this.getDamage() > 0.0F) {
                DamageUtils.attackEntity(owner, target, src, this.getDamage() * 0.6F, this.getPerformanceAmount(), this.getAbilityName(), this.getXp());
            }
        }
        this.level().playSound(null, this.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    @Override
    protected void onCollideWithBlock() {
        this.triggerWindBurst();
    }

    @Override
    protected void onCollideWithEntity(Entity hit) {
        super.onCollideWithEntity(hit);
        this.triggerWindBurst();
    }

    @Override
    public void tick() {
        super.tick();
        Behavior<?> b = this.entityData.get(SYNC_CLOUDBURST_BEHAVIOR).orElse(null);
        if (b instanceof CloudburstBehavior cb) {
            Behavior<EntityCloudBall> next = cb.onUpdate(this);
            if (next != null && next != cb) {
                this.setCloudburstBehavior((CloudburstBehavior) next);
            }
        }
    }

    public CloudburstBehavior getCloudburstBehavior() {
        Behavior<?> b = this.entityData.get(SYNC_CLOUDBURST_BEHAVIOR).orElse(null);
        return b instanceof CloudburstBehavior cb ? cb : new CloudburstBehavior.Idle();
    }

    public void setCloudburstBehavior(CloudburstBehavior behavior) {
        this.entityData.set(SYNC_CLOUDBURST_BEHAVIOR, Optional.ofNullable(behavior));
    }

    public float getSize() {
        return this.entityData.get(SYNC_SIZE);
    }

    public void setSize(float size) {
        this.entityData.set(SYNC_SIZE, size);
    }
}
