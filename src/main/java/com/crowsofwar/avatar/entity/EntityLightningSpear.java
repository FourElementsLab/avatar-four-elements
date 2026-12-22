package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.Behavior;
import com.crowsofwar.avatar.entity.data.LightningSpearBehavior;
import com.crowsofwar.avatar.util.AvatarDataSerializers;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class EntityLightningSpear extends EntityOffensive {
    private static final EntityDataAccessor<Optional<Behavior<?>>> SYNC_SPEAR_BEHAVIOR =
            SynchedEntityData.defineId(EntityLightningSpear.class, AvatarDataSerializers.BEHAVIOR_SERIALIZER);

    private final Set<Integer> hitEntityIds = new HashSet<>();
    private boolean electrocute = false;

    public EntityLightningSpear(EntityType<? extends EntityLightningSpear> type, Level level) {
        super(type, level);
        this.setAbilityName("lightning_spear");
        this.setElement(BendingStyleIds.LIGHTNING);
        this.setDamageTypeKey(AvatarDamageSource.LIGHTNING_SPEAR);
        this.setLifeTime(80);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_SPEAR_BEHAVIOR, Optional.of(new LightningSpearBehavior.Idle()));
    }

    @Override
    @Nullable
    public LivingEntity getController() {
        return this.getSpearBehavior() instanceof LightningSpearBehavior.PlayerControlled ? this.getOwner() : null;
    }

    @Override
    protected boolean shouldCollideWithEntities() {
        // Handled with swept segment collision in tick() so high-speed spears never tunnel through mobs
        return false;
    }

    @Override
    protected void spawnClientParticles() {
        for (int i = 0; i < 4; i++) {
            double ox = (this.random.nextDouble() - 0.5) * 0.45;
            double oy = (this.random.nextDouble() - 0.5) * 0.45;
            double oz = (this.random.nextDouble() - 0.5) * 0.45;
            this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, this.getX() + ox, this.getY() + 0.25 + oy, this.getZ() + oz, 0.0, 0.0, 0.0);
        }
    }

    @Override
    protected void onCollideWithBlock() {
        super.onCollideWithBlock();
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(), this.getZ(), 14, 0.35, 0.35, 0.35, 0.12);
        }
        this.level().playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.9F, 1.3F);
    }

    @Override
    protected void onCollideWithEntity(Entity hit) {
        LivingEntity owner = this.getOwner();
        if (hit instanceof LivingEntity targetLiving && targetLiving != owner) {
            BendingData targetData = BendingData.getFromEntity(targetLiving);
            if (targetData != null && targetData.hasStatusControl(StatusControlController.DEFLECT_LIGHTNING)) {
                targetData.removeStatusControl(StatusControlController.DEFLECT_LIGHTNING);
                targetData.addTickHandler(TickHandlerController.LIGHTNING_REDIRECT);
                this.level().playSound(null, targetLiving.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.9F, 1.6F);
                this.discard();
                return;
            }
        }
        super.onCollideWithEntity(hit);
        if (hit instanceof LivingEntity living) {
            int duration = this.electrocute ? 60 : 30;
            int amp = this.electrocute ? 2 : 1;
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, amp));
        }
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, hit.getX(), hit.getY() + hit.getBbHeight() * 0.5, hit.getZ(), 16, 0.35, 0.35, 0.35, 0.12);
        }
        this.level().playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.9F, 1.2F);
    }

    @Override
    public void tick() {
        Vec3 prevPos = this.position();
        super.tick();
        Vec3 currPos = this.position();

        Behavior<?> b = this.entityData.get(SYNC_SPEAR_BEHAVIOR).orElse(null);
        if (b instanceof LightningSpearBehavior lsb) {
            Behavior<EntityLightningSpear> next = lsb.onUpdate(this);
            if (next != null && next != lsb) {
                this.setSpearBehavior((LightningSpearBehavior) next);
            }
        }

        if (!this.level().isClientSide && this.isAlive() && this.getController() == null) {
            AABB sweptBox = new AABB(prevPos, currPos).inflate(0.5);
            List<Entity> collisions = this.level().getEntities(this, sweptBox, this::canCollideWith);
            for (Entity hit : collisions) {
                AABB targetBox = hit.getBoundingBox().inflate(0.45);
                if (!targetBox.contains(currPos) && !targetBox.contains(prevPos) && targetBox.clip(prevPos, currPos).isEmpty()) {
                    continue;
                }
                if (!this.hitEntityIds.add(hit.getId())) {
                    continue;
                }
                this.onCollideWithEntity(hit);
                if (!this.doesPierce() && this.isAlive()) {
                    this.discard();
                    break;
                }
            }
        }
    }

    public LightningSpearBehavior getSpearBehavior() {
        Behavior<?> b = this.entityData.get(SYNC_SPEAR_BEHAVIOR).orElse(null);
        return b instanceof LightningSpearBehavior lsb ? lsb : new LightningSpearBehavior.Idle();
    }

    public void setSpearBehavior(LightningSpearBehavior behavior) {
        if (behavior instanceof LightningSpearBehavior.Thrown) {
            this.hitEntityIds.clear();
        }
        this.entityData.set(SYNC_SPEAR_BEHAVIOR, Optional.ofNullable(behavior));
    }

    public boolean doesElectrocute() {
        return this.electrocute;
    }

    public void setElectrocute(boolean electrocute) {
        this.electrocute = electrocute;
    }
}
