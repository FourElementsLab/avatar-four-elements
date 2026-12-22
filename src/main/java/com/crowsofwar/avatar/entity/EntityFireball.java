package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3f;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.Behavior;
import com.crowsofwar.avatar.entity.data.FireballBehavior;
import com.crowsofwar.avatar.entity.data.IFireEntity;
import com.crowsofwar.avatar.util.AvatarDataSerializers;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import java.util.List;
import java.util.Optional;
import com.crowsofwar.avatar.registry.AvatarParticles;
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
import org.jetbrains.annotations.Nullable;

public class EntityFireball extends EntityOffensive implements IFireEntity {
    private static final EntityDataAccessor<Optional<Behavior<?>>> SYNC_FIREBALL_BEHAVIOR =
            SynchedEntityData.defineId(EntityFireball.class, AvatarDataSerializers.BEHAVIOR_SERIALIZER);
    private static final EntityDataAccessor<Float> SYNC_SIZE =
            SynchedEntityData.defineId(EntityFireball.class, EntityDataSerializers.FLOAT);

    public EntityFireball(EntityType<? extends EntityFireball> type, Level level) {
        super(type, level);
        this.setAbilityName("fireball");
        this.setElement(BendingStyleIds.FIRE);
        this.setDamageTypeKey(AvatarDamageSource.FIREBALL);
        this.setsFires = true;
        this.lightTnt = true;
        this.setFireTime(4);
        this.setLifeTime(100);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_FIREBALL_BEHAVIOR, Optional.of(new FireballBehavior.Idle()));
        builder.define(SYNC_SIZE, 1.0F);
    }

    @Override
    @Nullable
    public LivingEntity getController() {
        return this.getFireballBehavior() instanceof FireballBehavior.PlayerControlled ? this.getOwner() : null;
    }

    @Override
    protected void spawnClientParticles() {
        FireColor fc = FireKarmaHandler.getFireColor(this.getOwner());
        for (int i = 0; i < 3; i++) {
            double ox = (this.random.nextDouble() - 0.5) * 0.5;
            double oy = (this.random.nextDouble() - 0.5) * 0.5;
            double oz = (this.random.nextDouble() - 0.5) * 0.5;
            if (fc == FireColor.BLUE) {
                this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, this.getX() + ox, this.getY() + 0.3 + oy, this.getZ() + oz, 0.0, 0.02, 0.0);
            } else if (fc == FireColor.GOLDEN) {
                this.level().addParticle(AvatarParticles.FIRE.get(), this.getX() + ox, this.getY() + 0.3 + oy, this.getZ() + oz, 0.0, 0.02, 0.0);
            } else {
                this.level().addParticle(ParticleTypes.FLAME, this.getX() + ox, this.getY() + 0.3 + oy, this.getZ() + oz, 0.0, 0.02, 0.0);
            }
        }
        if (this.tickCount % 2 == 0) {
            this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.3, this.getZ(), 0.0, 0.04, 0.0);
        }
    }

    private void triggerImpactBurst() {
        if (this.level().isClientSide) {
            return;
        }
        float clampedSize = Math.max(0.5F, Math.min(2.5F, this.getSize()));
        float radius = Math.min(4.5F, Math.max(2.0F, clampedSize * 2.2F));
        LivingEntity owner = this.getOwner();
        if (owner != null) {
            List<Entity> nearby = this.level().getEntities(this, this.getBoundingBox().inflate(radius), this::canCollideWith);
            DamageSource src = AvatarDamageSource.causeFireballDamage(this.level(), this, owner);
            for (Entity target : nearby) {
                if (DamageUtils.isDamageable(owner, target)) {
                    DamageUtils.attackEntity(owner, target, src, this.getDamage() * 0.75F, this.getPerformanceAmount(), this.getAbilityName(), this.getXp());
                    target.igniteForSeconds(Math.max(3, this.getFireTime()));
                }
            }
        }
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.2, this.getZ(), 2, 0.35, 0.35, 0.35, 0.0);
            FireColor fc = FireKarmaHandler.getFireColor(owner);
            sl.sendParticles(fc == FireColor.BLUE ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                    this.getX(), this.getY() + 0.2, this.getZ(), 18, 0.55, 0.45, 0.55, 0.08);
        }
        this.level().playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8F, 1.1F);
    }

    @Override
    protected void onCollideWithBlock() {
        super.onCollideWithBlock();
        this.triggerImpactBurst();
    }

    @Override
    protected void onCollideWithEntity(Entity hit) {
        super.onCollideWithEntity(hit);
        if (this.level() instanceof ServerLevel sl) {
            FireColor fc = FireKarmaHandler.getFireColor(this.getOwner());
            if (fc == FireColor.BLUE || fc == FireColor.GOLDEN) {
                sl.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY(), this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                DustParticleOptions dust = fc == FireColor.BLUE
                        ? new DustParticleOptions(new Vector3f(0.15F, 0.78F, 1.0F), 1.6F)
                        : new DustParticleOptions(FireKarmaHandler.getFireRgb(FireColor.GOLDEN), 1.6F);
                sl.sendParticles(dust, this.getX(), this.getY(), this.getZ(), 16, 0.45, 0.45, 0.45, 0.08);
            }
        }
        this.triggerImpactBurst();
    }

    @Override
    public void tick() {
        if (this.level() instanceof ServerLevel sl) {
            FireColor fc = FireKarmaHandler.getFireColor(this.getOwner());
            if (fc == FireColor.BLUE || fc == FireColor.GOLDEN) {
                if (this.tickCount == 1) {
                    sl.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY(), this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                }
                DustParticleOptions dust = fc == FireColor.BLUE
                        ? new DustParticleOptions(new Vector3f(0.20F, 0.82F, 1.0F), 1.35F)
                        : new DustParticleOptions(FireKarmaHandler.getFireRgb(FireColor.GOLDEN), 1.35F);
                sl.sendParticles(dust, this.getX(), this.getY() + 0.2, this.getZ(), 3, 0.18, 0.18, 0.18, 0.02);
            }
        }
        if (this.level().isClientSide) {
            FireColor fc = FireKarmaHandler.getFireColor(this.getOwner());
            var flameType = (fc == FireColor.BLUE) ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME;
            for (int i = 0; i < 2; i++) {
                double ox = (this.random.nextDouble() - 0.5) * 0.38;
                double oy = (this.random.nextDouble() - 0.5) * 0.35;
                double oz = (this.random.nextDouble() - 0.5) * 0.38;
                this.level().addParticle(flameType, this.getX() + ox, this.getY() + 0.25 + oy, this.getZ() + oz,
                        -this.getDeltaMovement().x * 0.08, 0.025, -this.getDeltaMovement().z * 0.08);
            }
            if (this.tickCount % 3 == 0) {
                this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.35, this.getZ(), 0.0, 0.03, 0.0);
                if (fc != FireColor.BLUE && this.random.nextFloat() < 0.45F) {
                    this.level().addParticle(ParticleTypes.LAVA, this.getX(), this.getY() + 0.2, this.getZ(), 0.0, 0.02, 0.0);
                }
            }
        }
        if (!this.level().isClientSide && this.isInWater()) {
            this.level().playSound(null, this.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 1.0F);
            this.discard();
            return;
        }
        super.tick();
        Behavior<?> b = this.entityData.get(SYNC_FIREBALL_BEHAVIOR).orElse(null);
        if (b instanceof FireballBehavior fb) {
            Behavior<EntityFireball> next = fb.onUpdate(this);
            if (next != null && next != fb) {
                this.setFireballBehavior((FireballBehavior) next);
            }
        }
    }

    public FireballBehavior getFireballBehavior() {
        Behavior<?> b = this.entityData.get(SYNC_FIREBALL_BEHAVIOR).orElse(null);
        return b instanceof FireballBehavior fb ? fb : new FireballBehavior.Idle();
    }

    public void setFireballBehavior(FireballBehavior behavior) {
        this.entityData.set(SYNC_FIREBALL_BEHAVIOR, Optional.ofNullable(behavior));
    }

    public float getSize() {
        return this.entityData.get(SYNC_SIZE);
    }

    public void setSize(float size) {
        float clamped = Math.max(0.5F, Math.min(2.5F, size));
        this.entityData.set(SYNC_SIZE, clamped);
    }
}
