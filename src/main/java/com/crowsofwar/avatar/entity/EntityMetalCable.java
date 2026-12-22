package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.OffensiveBehaviour;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EntityMetalCable extends EntityOffensive {
    private static final EntityDataAccessor<Boolean> SYNC_BIND_MODE =
            SynchedEntityData.defineId(EntityMetalCable.class, EntityDataSerializers.BOOLEAN);

    public EntityMetalCable(EntityType<? extends EntityMetalCable> type, Level level) {
        super(type, level);
        this.setAbilityName("metal_cables");
        this.setElement(BendingStyleIds.METAL);
        this.setDamageTypeKey(AvatarDamageSource.EARTH);
        this.setBehaviour(new OffensiveBehaviour.Thrown());
        this.setDamage(2.5F);
        this.setPush(0.0F);
        this.setEntitySize(0.4F, 0.4F);
        this.setLifeTime(24);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_BIND_MODE, false);
    }

    @Override
    protected void spawnClientParticles() {
        if (this.tickCount % 2 == 0) {
            this.level().addParticle(
                    this.isBindMode() ? AvatarParticles.ELECTRICITY.get() : ParticleTypes.CRIT,
                    this.getX(), this.getY() + 0.1, this.getZ(),
                    0.0, 0.0, 0.0
            );
        }
    }

    public boolean isBindMode() {
        return this.entityData.get(SYNC_BIND_MODE);
    }

    public void setBindMode(boolean bindMode) {
        this.entityData.set(SYNC_BIND_MODE, bindMode);
    }

    @Override
    protected void onCollideWithBlock() {
        LivingEntity owner = this.getOwner();
        if (!this.level().isClientSide && owner != null && !this.isBindMode()) {
            Vec3 pull = this.position().subtract(owner.position());
            double dist = pull.length();
            if (dist > 0.5) {
                double strength = Math.min(2.1, 0.5 + dist * 0.14);
                Vec3 vel = pull.normalize().scale(strength);
                owner.setDeltaMovement(vel.x, Math.max(0.45, vel.y + 0.25), vel.z);
                owner.hurtMarked = true;
                owner.fallDistance = 0.0F;
            }
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY(), this.getZ(), 8, 0.15, 0.15, 0.15, 0.08);
            }
            this.level().playSound(null, this.blockPosition(), SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 1.0F, 1.3F);
        }
        super.onCollideWithBlock();
    }

    @Override
    protected void onCollideWithEntity(Entity hit) {
        super.onCollideWithEntity(hit);
        LivingEntity owner = this.getOwner();
        if (this.level().isClientSide || owner == null) {
            return;
        }
        if (this.isBindMode()) {
            if (hit instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 55, 6));
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 55, 1));
            }
            hit.setDeltaMovement(Vec3.ZERO);
            hit.hurtMarked = true;
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CRIT, hit.getX(), hit.getY() + hit.getBbHeight() * 0.5, hit.getZ(), 14, 0.35, 0.45, 0.35, 0.06);
                serverLevel.sendParticles(AvatarParticles.ELECTRICITY.get(), hit.getX(), hit.getY() + hit.getBbHeight() * 0.5, hit.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
            }
            this.level().playSound(null, hit.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.65F, 1.45F);
        } else {
            Vec3 toOwner = owner.position().add(0.0, 0.8, 0.0).subtract(hit.position());
            if (toOwner.lengthSqr() > 0.25) {
                Vec3 vel = toOwner.normalize().scale(Math.min(1.6, 0.65 + toOwner.length() * 0.1));
                hit.setDeltaMovement(vel.x, Math.max(0.35, vel.y + 0.15), vel.z);
                hit.hurtMarked = true;
            }
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CRIT, hit.getX(), hit.getY() + hit.getBbHeight() * 0.5, hit.getZ(), 10, 0.25, 0.3, 0.25, 0.06);
            }
            this.level().playSound(null, hit.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
    }
}
