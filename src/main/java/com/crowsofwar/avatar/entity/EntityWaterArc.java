package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.Behavior;
import com.crowsofwar.avatar.entity.data.IWaterEntity;
import com.crowsofwar.avatar.entity.data.WaterArcBehavior;
import com.crowsofwar.avatar.util.AvatarDataSerializers;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class EntityWaterArc extends EntityArc implements IWaterEntity {
    private static final EntityDataAccessor<Optional<Behavior<?>>> SYNC_BEHAVIOR =
            SynchedEntityData.defineId(EntityWaterArc.class, AvatarDataSerializers.BEHAVIOR_SERIALIZER);

    private float damageMult = 1.0F;
    private int flightTicks = 0;

    public EntityWaterArc(EntityType<? extends EntityWaterArc> type, Level level) {
        super(type, level);
        this.setAbilityName("water_arc");
        this.setElement(BendingStyleIds.WATER);
        this.putsOutFires = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_BEHAVIOR, Optional.of(new WaterArcBehavior.Idle()));
    }

    @Override
    @Nullable
    public LivingEntity getController() {
        return this.getBehavior() instanceof WaterArcBehavior.PlayerControlled ? this.getOwner() : null;
    }

    @Override
    public void tick() {
        Vec3 prevPos = this.position();
        AABB prevBox = this.getBoundingBox();

        super.tick();
        Behavior<?> b = this.entityData.get(SYNC_BEHAVIOR).orElse(null);
        if (b instanceof WaterArcBehavior wb) {
            Behavior<EntityWaterArc> next = wb.onUpdate(this);
            if (next != null && next != wb) {
                this.setBehavior((WaterArcBehavior) next);
            }
        }

        if (this.level().isClientSide) {
            for (int i = 0; i < 3; i++) {
                double ox = (this.random.nextDouble() - 0.5) * 0.45;
                double oy = (this.random.nextDouble() - 0.5) * 0.4;
                double oz = (this.random.nextDouble() - 0.5) * 0.45;
                this.level().addParticle(ParticleTypes.SPLASH, this.getX() + ox, this.getY() + 0.25 + oy, this.getZ() + oz, 0.0, 0.06, 0.0);
            }
            // White water foam crest & bubble spray
            if (this.tickCount % 2 == 0) {
                double fx = (this.random.nextDouble() - 0.5) * 0.35;
                double fz = (this.random.nextDouble() - 0.5) * 0.35;
                this.level().addParticle(ParticleTypes.CLOUD, this.getX() + fx, this.getY() + 0.32, this.getZ() + fz, 0.0, 0.02, 0.0);
                this.level().addParticle(ParticleTypes.BUBBLE_POP, this.getX() - fx, this.getY() + 0.22, this.getZ() - fz, 0.0, 0.04, 0.0);
            }
            return;
        }

        BlockPos pos = this.blockPosition();
        if (this.level().getBlockState(pos).is(Blocks.FIRE)) {
            this.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }

        if (this.getController() == null) {
            this.flightTicks++;
            LivingEntity owner = this.getOwner();
            if (owner != null) {
                Vec3 currPos = this.position();
                AABB currBox = this.getBoundingBox();
                AABB sweptBox = prevBox.minmax(currBox).inflate(0.4);
                List<Entity> collisions = this.level().getEntities(this, sweptBox, this::canCollideWith);
                if (collisions.size() > 1) {
                    collisions.sort(Comparator.comparingDouble(e -> e.distanceToSqr(prevPos)));
                }
                Vec3 startCenter = prevPos.add(0.0, this.getBbHeight() * 0.5, 0.0);
                Vec3 endCenter = currPos.add(0.0, this.getBbHeight() * 0.5, 0.0);
                for (Entity hit : collisions) {
                    if (!hit.isAlive() || hit.isSpectator() || !DamageUtils.isDamageable(owner, hit)) {
                        continue;
                    }
                    AABB expandedTarget = hit.getBoundingBox().inflate(0.45);
                    boolean intersects = expandedTarget.intersects(currBox)
                            || expandedTarget.intersects(prevBox)
                            || expandedTarget.contains(startCenter)
                            || expandedTarget.contains(endCenter)
                            || expandedTarget.clip(startCenter, endCenter).isPresent();
                    if (!intersects) {
                        continue;
                    }
                    DamageSource src = AvatarDamageSource.causeWaterArcDamage(this.level(), this, owner);
                    DamageUtils.attackEntity(owner, hit, src, 4.0F * this.damageMult, 20, this.getAbilityName(), 3.0F);
                    if (hit.isOnFire()) {
                        hit.clearFire();
                    }
                    Vec3 vel = this.getDeltaMovement();
                    if (vel.lengthSqr() > 1.0E-4) {
                        Vec3 dir = vel.normalize();
                        hit.push(dir.x * 0.65, 0.2, dir.z * 0.65);
                        hit.hurtMarked = true;
                    }
                    this.level().playSound(null, this.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.8F, 1.0F);
                    this.discard();
                    return;
                }
            }

            if (this.flightTicks >= 80 || this.horizontalCollision || this.verticalCollision) {
                this.level().playSound(null, this.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.7F, 1.1F);
                this.discard();
            }
        }
    }

    public WaterArcBehavior getBehavior() {
        Behavior<?> b = this.entityData.get(SYNC_BEHAVIOR).orElse(null);
        return b instanceof WaterArcBehavior wb ? wb : new WaterArcBehavior.Idle();
    }

    public void setBehavior(WaterArcBehavior behavior) {
        this.entityData.set(SYNC_BEHAVIOR, Optional.ofNullable(behavior));
    }

    public float getDamageMult() {
        return this.damageMult;
    }

    public void setDamageMult(float damageMult) {
        this.damageMult = damageMult;
    }

    public void setDamage(float damage) {
        this.damageMult = Math.max(0.25F, damage / 4.0F);
    }
}
