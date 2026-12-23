package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Physical 3D Water Whip entity (active Katara-style mode):
 * Coils smoothly in the bender's hand while ready (swingTick == 0), then snaps out
 * on LMB (wide alternating cleave) or Shift+LMB (focused forward pull) with live aim
 * tracking for up to 4 charges before dissipating.
 */
public class EntityWaterWhip extends AvatarEntity {
    private static final int MAX_IDLE_TICKS = 160; // 8 seconds idle timeout

    private static final EntityDataAccessor<Float> SYNC_RANGE =
            SynchedEntityData.defineId(EntityWaterWhip.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SYNC_DURATION =
            SynchedEntityData.defineId(EntityWaterWhip.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SYNC_SWING_TICK =
            SynchedEntityData.defineId(EntityWaterWhip.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SYNC_SWEEP_YAW =
            SynchedEntityData.defineId(EntityWaterWhip.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SYNC_SWEEP_PITCH =
            SynchedEntityData.defineId(EntityWaterWhip.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> SYNC_PULL_MODE =
            SynchedEntityData.defineId(EntityWaterWhip.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SYNC_REVERSE_SWEEP =
            SynchedEntityData.defineId(EntityWaterWhip.class, EntityDataSerializers.BOOLEAN);

    private float whipDamage = 6.5F;
    private float whipKnockback = 0.85F;
    private float xpOnHit = 3.0F;
    private int chargesRemaining = 4;
    private int idleTicks = 0;
    private boolean discardAfterSwing = false;
    private final Set<UUID> hitTargets = new HashSet<>();

    public EntityWaterWhip(EntityType<? extends EntityWaterWhip> type, Level level) {
        super(type, level);
        this.setAbilityName("water_whip");
        this.setElement(BendingStyleIds.WATER);
        this.noPhysics = true;
        this.putsOutFires = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_RANGE, 9.0F);
        builder.define(SYNC_DURATION, 11);
        builder.define(SYNC_SWING_TICK, 0);
        builder.define(SYNC_SWEEP_YAW, 0.0F);
        builder.define(SYNC_SWEEP_PITCH, 0.0F);
        builder.define(SYNC_PULL_MODE, false);
        builder.define(SYNC_REVERSE_SWEEP, false);
    }

    public void configure(LivingEntity owner, float range, float damage, float knockback, float xp, int duration) {
        this.configure(owner, range, damage, knockback, xp, duration, 4);
    }

    public void configure(LivingEntity owner, float range, float damage, float knockback, float xp, int duration, int charges) {
        this.setOwner(owner);
        this.entityData.set(SYNC_RANGE, range);
        this.entityData.set(SYNC_DURATION, Math.max(8, duration));
        this.entityData.set(SYNC_SWING_TICK, 0);
        this.entityData.set(SYNC_SWEEP_YAW, owner.getYRot());
        this.entityData.set(SYNC_SWEEP_PITCH, owner.getXRot());
        this.entityData.set(SYNC_PULL_MODE, false);
        this.entityData.set(SYNC_REVERSE_SWEEP, false);
        this.whipDamage = damage;
        this.whipKnockback = knockback;
        this.xpOnHit = xp;
        this.chargesRemaining = Math.max(1, charges);
        this.idleTicks = 0;
        this.discardAfterSwing = false;
        this.hitTargets.clear();
        this.setPos(owner.getX(), owner.getEyeY() - 0.3, owner.getZ());
    }

    public float getWhipRange() {
        return this.entityData.get(SYNC_RANGE);
    }

    public int getWhipDuration() {
        return this.entityData.get(SYNC_DURATION);
    }

    public int getSwingTick() {
        return this.entityData.get(SYNC_SWING_TICK);
    }

    public boolean isSwinging() {
        return this.getSwingTick() > 0;
    }

    public float getSweepYaw() {
        return this.entityData.get(SYNC_SWEEP_YAW);
    }

    public float getSweepPitch() {
        return this.entityData.get(SYNC_SWEEP_PITCH);
    }

    public boolean isPullMode() {
        return this.entityData.get(SYNC_PULL_MODE);
    }

    public boolean isReverseSweep() {
        return this.entityData.get(SYNC_REVERSE_SWEEP);
    }

    /**
     * Triggers one lash from the held water whip.
     * @return true if this was the final charge (StatusControl should be removed), false if charges remain.
     */
    public boolean triggerLash(boolean pullMode) {
        if (this.isSwinging() || this.chargesRemaining <= 0) {
            return this.chargesRemaining <= 0;
        }
        this.hitTargets.clear();
        this.idleTicks = 0;
        this.chargesRemaining--;
        this.discardAfterSwing = (this.chargesRemaining <= 0);

        boolean nextReverse = !this.isReverseSweep();
        this.entityData.set(SYNC_PULL_MODE, pullMode);
        this.entityData.set(SYNC_REVERSE_SWEEP, nextReverse);
        this.entityData.set(SYNC_SWING_TICK, 1);

        LivingEntity owner = this.getOwner();
        if (owner != null) {
            owner.swing(InteractionHand.MAIN_HAND, true);
            this.level().playSound(null, owner.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, pullMode ? 1.35F : 1.15F);
            this.level().playSound(null, owner.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.95F, 1.25F);
        }
        return this.discardAfterSwing;
    }

    public void dismiss() {
        cleanupStatusControl();
        if (!this.level().isClientSide) {
            this.discard();
        }
    }

    private void cleanupStatusControl() {
        LivingEntity owner = this.getOwner();
        if (owner != null) {
            BendingData data = BendingData.get(owner);
            if (data != null && data.hasStatusControl(StatusControlController.LASH_WATER_WHIP)) {
                data.removeStatusControl(StatusControlController.LASH_WATER_WHIP);
            }
        }
    }

    /**
     * Coiled/flowing idle ribbon held in the bender's hand while ready to strike.
     */
    public Vec3 sampleIdlePoint(Vec3 handPos, float animTime, float s) {
        LivingEntity owner = this.getOwner();
        float yaw = (owner != null) ? owner.getYRot() : this.getSweepYaw();
        float pitch = (owner != null) ? owner.getXRot() : this.getSweepPitch();
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);

        Vec3 fwd = new Vec3(
                -Math.sin(yawRad) * Math.cos(pitchRad),
                -Math.sin(pitchRad),
                Math.cos(yawRad) * Math.cos(pitchRad)
        ).normalize();
        Vec3 right = fwd.cross(new Vec3(0.0, 1.0, 0.0));
        if (right.lengthSqr() < 1.0E-4) {
            right = new Vec3(1.0, 0.0, 0.0);
        } else {
            right = right.normalize();
        }
        Vec3 up = right.cross(fwd).normalize();

        double length = 2.0 * s;
        double swaySide = Math.sin(s * 5.2 - animTime * 0.24) * 0.28 * s + 0.14 * s;
        double droopUp = -0.52 * s * s + Math.cos(s * 4.0 - animTime * 0.19) * 0.12 * s;

        return handPos
                .add(fwd.scale(length * 0.85))
                .add(right.scale(swaySide))
                .add(up.scale(droopUp));
    }

    /**
     * Evaluates a 3D world point along the animated sweeping water whip at fraction s in [0..1]
     * and animation progress p in [0..1]. Used identically by both server hitbox and 3D renderer.
     */
    public Vec3 sampleWhipPoint(Vec3 handPos, float progress, float s) {
        float range = this.getWhipRange();
        LivingEntity owner = this.getOwner();
        float yaw = (owner != null) ? owner.getYRot() : this.getSweepYaw();
        float pitch = (owner != null) ? owner.getXRot() : this.getSweepPitch();
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);

        Vec3 fwd = new Vec3(
                -Math.sin(yawRad) * Math.cos(pitchRad),
                -Math.sin(pitchRad),
                Math.cos(yawRad) * Math.cos(pitchRad)
        ).normalize();
        Vec3 right = fwd.cross(new Vec3(0.0, 1.0, 0.0));
        if (right.lengthSqr() < 1.0E-4) {
            right = new Vec3(1.0, 0.0, 0.0);
        } else {
            right = right.normalize();
        }
        Vec3 up = right.cross(fwd).normalize();

        boolean pullMode = this.isPullMode();
        double dirSign = this.isReverseSweep() ? -1.0 : 1.0;

        float extendEnd = pullMode ? 0.22F : 0.26F;
        float retractStart = pullMode ? 0.78F : 0.84F;
        float extend = progress < extendEnd
                ? (progress / extendEnd)
                : (progress > retractStart ? Math.max(0.30F, 1.0F - (progress - retractStart) / (1.0F - retractStart) * 0.70F) : 1.0F);
        double reach = range * extend * s;

        float laggedP = Math.max(0.0F, Math.min(1.0F, progress * 1.18F - s * 0.20F));
        double halfArcDeg = pullMode ? 16.0 : 60.0;
        double sweepAngle = Math.toRadians((-halfArcDeg + laggedP * (halfArcDeg * 2.0)) * dirSign);
        Vec3 sweepDir = fwd.scale(Math.cos(sweepAngle)).add(right.scale(Math.sin(sweepAngle))).normalize();

        double waveScale = pullMode ? 0.24 : 0.38;
        double waveSide = Math.sin(s * Math.PI * 2.2 - progress * Math.PI * 3.0) * waveScale * s * dirSign;
        double waveUp = Math.sin(s * Math.PI) * (pullMode ? 0.22 : 0.32)
                + Math.cos(s * Math.PI * 2.0 - progress * Math.PI * 2.5) * 0.16 * s;

        return handPos
                .add(sweepDir.scale(reach))
                .add(right.scale(waveSide))
                .add(up.scale(waveUp));
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity owner = this.getOwner();
        if (owner == null || !owner.isAlive()) {
            cleanupStatusControl();
            if (!this.level().isClientSide) {
                this.discard();
            }
            return;
        }

        Vec3 anchor = owner.getEyePosition().add(0.0, -0.32, 0.0);
        this.setPos(anchor.x, anchor.y, anchor.z);
        this.setDeltaMovement(Vec3.ZERO);

        if (!this.level().isClientSide) {
            this.entityData.set(SYNC_SWEEP_YAW, owner.getYRot());
            this.entityData.set(SYNC_SWEEP_PITCH, owner.getXRot());
        }

        int swingTick = this.getSwingTick();
        int duration = Math.max(1, this.getWhipDuration());

        // IDLE state: coiled water whip ready in hand
        if (swingTick <= 0) {
            if (this.level().isClientSide) {
                if (this.tickCount % 4 == 0) {
                    Vec3 tip = sampleIdlePoint(anchor, this.tickCount, 1.0F);
                    this.level().addParticle(ParticleTypes.DRIPPING_WATER, tip.x, tip.y, tip.z, 0.0, 0.0, 0.0);
                }
                return;
            }
            this.idleTicks++;
            if (this.idleTicks > MAX_IDLE_TICKS) {
                dismiss();
            }
            return;
        }

        // SWINGING state
        float progress = Math.min(1.0F, (float) swingTick / duration);

        if (this.level().isClientSide) {
            Vec3 tip = sampleWhipPoint(anchor, progress, 1.0F);
            Vec3 mid = sampleWhipPoint(anchor, progress, 0.65F);
            Vec3 nearTip = sampleWhipPoint(anchor, progress, 0.85F);
            this.level().addParticle(ParticleTypes.SPLASH, tip.x, tip.y, tip.z, 0.0, 0.07, 0.0);
            this.level().addParticle(ParticleTypes.SPLASH, nearTip.x, nearTip.y, nearTip.z, 0.0, 0.05, 0.0);
            this.level().addParticle(ParticleTypes.BUBBLE_POP, mid.x, mid.y, mid.z, 0.0, 0.03, 0.0);
            if (this.tickCount % 2 == 0) {
                this.level().addParticle(ParticleTypes.CLOUD, tip.x, tip.y + 0.05, tip.z, 0.0, 0.02, 0.0);
            }
            return;
        }

        boolean pullMode = this.isPullMode();

        // Server-side swept collision along the full 3D whip curve (no close-range blind spot)
        int samples = 10;
        for (int i = 1; i <= samples; i++) {
            float s = (float) i / samples;
            Vec3 pt = sampleWhipPoint(anchor, progress, s);

            BlockPos bp = BlockPos.containing(pt);
            if (this.level().getBlockState(bp).is(Blocks.FIRE)) {
                this.level().setBlockAndUpdate(bp, Blocks.AIR.defaultBlockState());
            }

            AABB hitBox = new AABB(pt.x - 1.0, pt.y - 1.0, pt.z - 1.0, pt.x + 1.0, pt.y + 1.0, pt.z + 1.0);

            List<Projectile> projectiles = this.level().getEntitiesOfClass(Projectile.class, hitBox,
                    proj -> proj.isAlive() && proj.getOwner() != owner);
            for (Projectile proj : projectiles) {
                Vec3 deflect = pt.subtract(anchor).normalize().scale(1.2);
                proj.setDeltaMovement(deflect.x, 0.25, deflect.z);
                proj.hurtMarked = true;
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.SPLASH, proj.getX(), proj.getY(), proj.getZ(), 8, 0.2, 0.2, 0.2, 0.08);
                }
            }

            List<LivingEntity> targets = this.level().getEntitiesOfClass(LivingEntity.class, hitBox,
                    e -> e != owner && e.isAlive() && !hitTargets.contains(e.getUUID()) && DamageUtils.isDamageable(owner, e));
            for (LivingEntity target : targets) {
                hitTargets.add(target.getUUID());
                DamageUtils.attackEntity(owner, target, AvatarDamageSource.causeWaterDamage(this.level(), this, owner), this.whipDamage, 15, "water_whip", 0.0F);
                target.clearFire();

                Vec3 delta = pullMode
                        ? owner.position().subtract(target.position())
                        : target.position().subtract(owner.position());
                Vec3 horiz = new Vec3(delta.x, 0.0, delta.z);
                double strength = pullMode
                        ? Math.max(0.75, this.whipKnockback * 1.15)
                        : this.whipKnockback;
                if (horiz.lengthSqr() > 1.0E-4) {
                    horiz = horiz.normalize().scale(strength);
                }
                target.setDeltaMovement(horiz.x, pullMode ? 0.34 : 0.40, horiz.z);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, pullMode ? 60 : 50, 1));
                target.hurtMarked = true;

                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY() + 1.0, target.getZ(), 16, 0.35, 0.35, 0.35, 0.11);
                    sl.sendParticles(ParticleTypes.BUBBLE_POP, target.getX(), target.getY() + 1.0, target.getZ(), 8, 0.25, 0.25, 0.25, 0.06);
                    sl.sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY() + 1.1, target.getZ(), 3, 0.2, 0.15, 0.2, 0.02);
                    sl.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1.0, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                }
                this.level().playSound(null, target.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.9F, pullMode ? 1.45F : 1.3F);

                BendingData bData = BendingData.get(owner);
                if (bData != null) {
                    AbilityData aData = bData.getAbilityData("water_whip");
                    if (aData != null) {
                        aData.addXp(this.xpOnHit);
                    }
                }
            }
        }

        // Advance swing or return to idle (or discard after final charge)
        if (swingTick >= duration) {
            if (this.discardAfterSwing) {
                dismiss();
            } else {
                this.entityData.set(SYNC_SWING_TICK, 0);
            }
        } else {
            this.entityData.set(SYNC_SWING_TICK, swingTick + 1);
        }
    }
}
