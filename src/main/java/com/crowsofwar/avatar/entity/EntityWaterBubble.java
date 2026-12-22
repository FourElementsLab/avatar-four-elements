package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.Behavior;
import com.crowsofwar.avatar.entity.data.IWaterEntity;
import com.crowsofwar.avatar.entity.data.WaterBubbleBehavior;
import com.crowsofwar.avatar.util.AvatarDataSerializers;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class EntityWaterBubble extends AvatarEntity implements IWaterEntity {
    private static final EntityDataAccessor<Optional<Behavior<?>>> SYNC_BEHAVIOR =
            SynchedEntityData.defineId(EntityWaterBubble.class, AvatarDataSerializers.BEHAVIOR_SERIALIZER);
    private static final EntityDataAccessor<Float> SYNC_HEALTH =
            SynchedEntityData.defineId(EntityWaterBubble.class, EntityDataSerializers.FLOAT);

    private boolean sourceBlock = false;
    private int flightTicks = 0;

    public EntityWaterBubble(EntityType<? extends EntityWaterBubble> type, Level level) {
        super(type, level);
        this.setAbilityName("flow_control");
        this.setElement(BendingStyleIds.WATER);
        this.putsOutFires = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_BEHAVIOR, Optional.of(new WaterBubbleBehavior.PlayerControlled()));
        builder.define(SYNC_HEALTH, 20.0F);
    }

    @Override
    @Nullable
    public LivingEntity getController() {
        return this.getBehavior() instanceof WaterBubbleBehavior.PlayerControlled ? this.getOwner() : null;
    }

    @Override
    public void tick() {
        Vec3 prevPos = this.position();
        AABB prevBox = this.getBoundingBox();

        super.tick();
        Behavior<?> b = this.entityData.get(SYNC_BEHAVIOR).orElse(null);
        if (b instanceof WaterBubbleBehavior wb) {
            Behavior<EntityWaterBubble> next = wb.onUpdate(this);
            if (next != null && next != wb) {
                this.setBehavior((WaterBubbleBehavior) next);
            }
        }

        if (this.level().isClientSide) {
            for (int i = 0; i < 2; i++) {
                double ox = (this.random.nextDouble() - 0.5) * 0.5;
                double oy = (this.random.nextDouble() - 0.5) * 0.5;
                double oz = (this.random.nextDouble() - 0.5) * 0.5;
                this.level().addParticle(ParticleTypes.SPLASH, this.getX() + ox, this.getY() + 0.3 + oy, this.getZ() + oz, 0.0, 0.04, 0.0);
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
                    DamageSource src = AvatarDamageSource.causeWaterDamage(this.level(), this, owner);
                    DamageUtils.attackEntity(owner, hit, src, 3.5F, 15, this.getAbilityName(), 2.5F);
                    if (hit.isOnFire()) {
                        hit.clearFire();
                    }
                    Vec3 vel = this.getDeltaMovement();
                    if (vel.lengthSqr() > 1.0E-4) {
                        Vec3 dir = vel.normalize();
                        hit.push(dir.x * 0.7, 0.25, dir.z * 0.7);
                        hit.hurtMarked = true;
                    }
                    this.level().playSound(null, this.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.8F, 1.0F);
                    this.discard();
                    return;
                }
            }

            if (this.flightTicks >= 100 || this.horizontalCollision || this.verticalCollision) {
                this.level().playSound(null, this.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.8F, 1.0F);
                this.discard();
            }
        }
    }

    public WaterBubbleBehavior getBehavior() {
        Behavior<?> b = this.entityData.get(SYNC_BEHAVIOR).orElse(null);
        return b instanceof WaterBubbleBehavior wb ? wb : new WaterBubbleBehavior.Drop();
    }

    public void setBehavior(WaterBubbleBehavior behavior) {
        this.entityData.set(SYNC_BEHAVIOR, Optional.ofNullable(behavior));
    }

    public float getHealth() {
        return this.entityData.get(SYNC_HEALTH);
    }

    public void setHealth(float health) {
        this.entityData.set(SYNC_HEALTH, Math.max(0.0F, health));
        if (health <= 0.0F && !this.level().isClientSide) {
            this.discard();
        }
    }

    public boolean isSourceBlock() {
        return this.sourceBlock;
    }

    public void setSourceBlock(boolean sourceBlock) {
        this.sourceBlock = sourceBlock;
    }
}
