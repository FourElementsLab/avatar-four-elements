package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Physical 3D Vine Whip grapple entity:
 * - EXTENDING (0): shoots a braided 3D vine forward up to 15 blocks.
 * - GRABBING_ENTITY (1): physically latches onto the enemy for ~14 ticks, yanks them toward the bender,
 *   and inflicts Slowness III + Poison I.
 * - GRABBING_BLOCK (2): physically latches onto a solid block for ~10 ticks and grapples the bender toward it!
 * - RETRACTING (3): zips back into the bender's hand.
 */
public class EntityVineWhip extends AvatarEntity {
    public static final int STATE_EXTENDING = 0;
    public static final int STATE_GRABBING_ENTITY = 1;
    public static final int STATE_GRABBING_BLOCK = 2;
    public static final int STATE_RETRACTING = 3;

    private static final EntityDataAccessor<Integer> SYNC_STATE =
            SynchedEntityData.defineId(EntityVineWhip.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SYNC_TARGET_ID =
            SynchedEntityData.defineId(EntityVineWhip.class, EntityDataSerializers.INT);

    private static final BlockParticleOption VINE_LEAVES =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.VINE.defaultBlockState());

    private float maxRange = 15.0F;
    private float damage = 5.5F;
    private float pullStrength = 1.35F;
    private float xpOnHit = 3.0F;
    private int performance = 20;
    private int stateTicks = 0;

    public EntityVineWhip(EntityType<? extends EntityVineWhip> type, Level level) {
        super(type, level);
        this.setAbilityName("vine_whip");
        this.setElement(BendingStyleIds.PLANT);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_STATE, STATE_EXTENDING);
        builder.define(SYNC_TARGET_ID, -1);
    }

    public void configure(LivingEntity owner, Vec3 shootDir, float range, float damage, float pullStrength, float xp, int perf) {
        this.setOwner(owner);
        this.maxRange = range;
        this.damage = damage;
        this.pullStrength = pullStrength;
        this.xpOnHit = xp;
        this.performance = perf;
        Vec3 start = owner.getEyePosition().add(0.0, -0.25, 0.0).add(shootDir.scale(0.6));
        this.setPos(start.x, start.y, start.z);
        this.setDeltaMovement(shootDir.normalize().scale(1.95));
        this.entityData.set(SYNC_STATE, STATE_EXTENDING);
        this.entityData.set(SYNC_TARGET_ID, -1);
    }

    public int getVineState() {
        return this.entityData.get(SYNC_STATE);
    }

    public int getGrabbedTargetId() {
        return this.entityData.get(SYNC_TARGET_ID);
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity owner = this.getOwner();
        if (owner == null || !owner.isAlive() || this.tickCount > 45) {
            if (!this.level().isClientSide) {
                this.discard();
            }
            return;
        }

        int state = this.getVineState();
        if (this.level().isClientSide) {
            if (this.tickCount % 2 == 0) {
                this.level().addParticle(VINE_LEAVES, this.getX(), this.getY(), this.getZ(), 0.0, 0.03, 0.0);
            }
            return;
        }

        stateTicks++;
        Vec3 hand = owner.getEyePosition().add(0.0, -0.25, 0.0);

        if (state == STATE_EXTENDING) {
            Vec3 prev = this.position();
            Vec3 next = prev.add(this.getDeltaMovement());

            // 1. Check LivingEntity hit along swept path
            AABB search = new AABB(prev, next).inflate(0.85);
            List<LivingEntity> found = this.level().getEntitiesOfClass(LivingEntity.class, search,
                    e -> e != owner && e.isAlive() && DamageUtils.isDamageable(owner, e));
            if (!found.isEmpty()) {
                LivingEntity target = found.get(0);
                this.entityData.set(SYNC_STATE, STATE_GRABBING_ENTITY);
                this.entityData.set(SYNC_TARGET_ID, target.getId());
                this.stateTicks = 0;
                this.setDeltaMovement(Vec3.ZERO);

                if (this.level() instanceof ServerLevel sl) {
                    DamageSource src = AvatarDamageSource.causeWaterDamage(sl, owner, owner);
                    DamageUtils.attackEntity(owner, target, src, this.damage, this.performance, "vine_whip", this.xpOnHit);
                    sl.sendParticles(VINE_LEAVES, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 14, 0.35, 0.35, 0.35, 0.08);
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 8, 0.3, 0.3, 0.3, 0.05);
                }
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 2));
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
                this.level().playSound(null, target.blockPosition(), SoundEvents.VINE_BREAK, SoundSource.PLAYERS, 1.0F, 0.9F);
                return;
            }

            // 2. Check solid block hit (vine grapple!)
            BlockHitResult hit = this.level().clip(new ClipContext(prev, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == HitResult.Type.BLOCK) {
                Vec3 hitPos = hit.getLocation();
                this.setPos(hitPos.x, hitPos.y, hitPos.z);
                this.setDeltaMovement(Vec3.ZERO);
                this.entityData.set(SYNC_STATE, STATE_GRABBING_BLOCK);
                this.stateTicks = 0;
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(VINE_LEAVES, hitPos.x, hitPos.y, hitPos.z, 12, 0.25, 0.25, 0.25, 0.06);
                }
                this.level().playSound(null, hit.getBlockPos(), SoundEvents.VINE_PLACE, SoundSource.PLAYERS, 1.0F, 1.1F);
                return;
            }

            this.setPos(next.x, next.y, next.z);
            if (next.distanceTo(hand) >= this.maxRange || stateTicks >= 10) {
                this.entityData.set(SYNC_STATE, STATE_RETRACTING);
                this.stateTicks = 0;
            }
        } else if (state == STATE_GRABBING_ENTITY) {
            Entity targetEnt = this.level().getEntity(this.getGrabbedTargetId());
            if (!(targetEnt instanceof LivingEntity target) || !target.isAlive() || stateTicks > 14) {
                this.entityData.set(SYNC_STATE, STATE_RETRACTING);
                this.stateTicks = 0;
                return;
            }
            Vec3 targetMid = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
            this.setPos(targetMid.x, targetMid.y, targetMid.z);

            // Continuously reel the grabbed target smoothly toward the bender!
            Vec3 toOwner = owner.position().subtract(target.position());
            double dist = toOwner.length();
            if (dist > 2.2) {
                Vec3 dir = toOwner.normalize();
                double speed = Math.min(1.15, 0.42 + this.pullStrength * 0.22);
                target.setDeltaMovement(dir.x * speed, Math.max(0.18, dir.y * speed + 0.16), dir.z * speed);
                target.hurtMarked = true;
            } else {
                this.entityData.set(SYNC_STATE, STATE_RETRACTING);
                this.stateTicks = 0;
            }
        } else if (state == STATE_GRABBING_BLOCK) {
            // Grapple the bender smoothly toward the latched block!
            Vec3 toAnchor = this.position().subtract(owner.getEyePosition());
            double dist = toAnchor.length();
            if (dist < 2.2 || stateTicks > 12) {
                this.entityData.set(SYNC_STATE, STATE_RETRACTING);
                this.stateTicks = 0;
                return;
            }
            Vec3 pull = toAnchor.normalize().scale(0.88);
            owner.setDeltaMovement(pull.x, Math.max(0.28, pull.y + 0.18), pull.z);
            owner.fallDistance = 0.0F;
            owner.hurtMarked = true;
        } else {
            // STATE_RETRACTING: zip back to owner's hand
            Vec3 toHand = hand.subtract(this.position());
            if (toHand.length() < 1.8 || stateTicks > 8) {
                this.discard();
                return;
            }
            Vec3 step = this.position().add(toHand.normalize().scale(2.3));
            this.setPos(step.x, step.y, step.z);
        }
    }
}
