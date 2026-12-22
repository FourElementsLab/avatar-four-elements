package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.LightningRedirectionData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class EntityLightningArc extends EntityArc {
    private static final EntityDataAccessor<Float> SYNC_SIZE_MULTIPLIER =
            SynchedEntityData.defineId(EntityLightningArc.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SYNC_TURBULENCE =
            SynchedEntityData.defineId(EntityLightningArc.class, EntityDataSerializers.FLOAT);

    private final Set<Integer> hitEntityIds = new HashSet<>();
    private float damage = 6.0F;
    private int lifeTime = 45;
    private float knockback = 2.0F;
    private int performanceAmount = 25;
    private float xpOnHit = 4.0F;
    private boolean mainArc = true;
    private boolean createdByRedirection = false;

    public EntityLightningArc(EntityType<? extends EntityLightningArc> type, Level level) {
        super(type, level);
        this.controlPointSpacing = 0.72;
        this.initControlPoints(8);
        this.setAbilityName("lightning_arc");
        this.setElement(BendingStyleIds.LIGHTNING);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_SIZE_MULTIPLIER, 1.0F);
        builder.define(SYNC_TURBULENCE, 0.65F);
    }

    public void resetForRedirect() {
        this.hitEntityIds.clear();
        this.tickCount = 0;
        this.createdByRedirection = true;
        this.initControlPoints(8);
    }

    @Override
    public void tick() {
        Vec3 prevPos = this.position();
        super.tick();
        Vec3 currPos = this.position();

        if (this.level().isClientSide) {
            for (int i = 0; i < 4; i++) {
                double ox = (this.random.nextDouble() - 0.5) * 0.55;
                double oy = (this.random.nextDouble() - 0.5) * 0.55;
                double oz = (this.random.nextDouble() - 0.5) * 0.55;
                this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, currPos.x + ox, currPos.y + 0.25 + oy, currPos.z + oz, 0.0, 0.0, 0.0);
            }
            return;
        }

        // Swept collision check along prevPos -> currPos so high-speed lightning never tunnels through mobs
        LivingEntity owner = this.getOwner();
        if (owner != null) {
            double inflate = Math.max(0.5, 0.55 * this.getSizeMultiplier());
            AABB sweptBox = new AABB(prevPos, currPos).inflate(inflate);
            List<Entity> collisions = this.level().getEntities(this, sweptBox, this::canCollideWith);
            for (Entity hit : collisions) {
                AABB targetBox = hit.getBoundingBox().inflate(inflate);
                if (!targetBox.contains(currPos) && !targetBox.contains(prevPos) && targetBox.clip(prevPos, currPos).isEmpty()) {
                    continue;
                }
                if (!this.hitEntityIds.add(hit.getId())) {
                    continue;
                }
                if (hit instanceof LivingEntity targetLiving && targetLiving != owner) {
                    BendingData targetData = BendingData.getFromEntity(targetLiving);
                    if (targetData != null && targetData.hasStatusControl(StatusControlController.DEFLECT_LIGHTNING)) {
                        targetData.removeStatusControl(StatusControlController.DEFLECT_LIGHTNING);
                        targetData.addTickHandler(TickHandlerController.LIGHTNING_REDIRECT);
                        this.level().playSound(null, targetLiving.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.9F, 1.6F);
                        if (this.level() instanceof ServerLevel serverLevel) {
                            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, targetLiving.getX(), targetLiving.getY() + 1.0, targetLiving.getZ(), 16, 0.4, 0.4, 0.4, 0.12);
                        }
                        this.discard();
                        return;
                    }
                }
                if (DamageUtils.isDamageable(owner, hit)) {
                    DamageSource src = AvatarDamageSource.causeLightningDamage(this.level(), this, owner);
                    DamageUtils.attackEntity(owner, hit, src, this.damage, this.performanceAmount, this.getAbilityName(), this.xpOnHit);
                    if (this.knockback > 0.0F) {
                        Vec3 vel = this.getDeltaMovement();
                        Vec3 dir = vel.lengthSqr() > 1.0E-4 ? vel.normalize() : hit.position().subtract(currPos).normalize();
                        double scale = Math.min(1.6, 0.25 * this.knockback);
                        hit.push(dir.x * scale, 0.18, dir.z * scale);
                        hit.hurtMarked = true;
                    }
                    if (hit instanceof LivingEntity living) {
                        living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 1));
                    }
                    if (this.level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, hit.getX(), hit.getY() + hit.getBbHeight() * 0.5, hit.getZ(), 14, 0.35, 0.35, 0.35, 0.12);
                    }
                    this.level().playSound(null, hit.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.85F, 1.3F);
                }
            }
        }

        if (this.tickCount >= this.lifeTime || this.horizontalCollision || this.verticalCollision) {
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, currPos.x, currPos.y, currPos.z, 12, 0.3, 0.3, 0.3, 0.1);
            }
            this.level().playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.7F, 1.4F);
            this.discard();
        }
    }

    public LightningRedirectionData toRedirectionData() {
        return new LightningRedirectionData(
                this.getOwner(),
                25.0,
                this.damage,
                this.getSizeMultiplier(),
                this.getTurbulence(),
                this.mainArc
        );
    }

    public float getDamage() {
        return this.damage;
    }

    public void setDamage(float damage) {
        this.damage = damage;
    }

    public float getSizeMultiplier() {
        return this.entityData.get(SYNC_SIZE_MULTIPLIER);
    }

    public void setSizeMultiplier(float sizeMultiplier) {
        this.entityData.set(SYNC_SIZE_MULTIPLIER, Math.max(0.5F, sizeMultiplier));
    }

    public float getTurbulence() {
        return this.entityData.get(SYNC_TURBULENCE);
    }

    public void setTurbulence(float turbulence) {
        this.entityData.set(SYNC_TURBULENCE, Math.max(0.1F, turbulence));
    }

    public int getLifeTime() {
        return this.lifeTime;
    }

    public void setLifeTime(int lifeTime) {
        this.lifeTime = Math.max(15, lifeTime);
    }

    public float getKnockback() {
        return this.knockback;
    }

    public void setKnockback(float knockback) {
        this.knockback = knockback;
    }

    public int getPerformanceAmount() {
        return this.performanceAmount;
    }

    public void setPerformanceAmount(int performanceAmount) {
        this.performanceAmount = performanceAmount;
    }

    public float getXpOnHit() {
        return this.xpOnHit;
    }

    public void setXpOnHit(float xpOnHit) {
        this.xpOnHit = xpOnHit;
    }

    public boolean isMainArc() {
        return this.mainArc;
    }

    public void setMainArc(boolean mainArc) {
        this.mainArc = mainArc;
    }

    public boolean isCreatedByRedirection() {
        return this.createdByRedirection;
    }

    public void setCreatedByRedirection(boolean createdByRedirection) {
        this.createdByRedirection = createdByRedirection;
    }
}
