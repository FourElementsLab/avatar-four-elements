package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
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

public class EntityAvatarLightning extends EntityOffensive {
    private boolean struck = false;

    public EntityAvatarLightning(EntityType<? extends EntityAvatarLightning> type, Level level) {
        super(type, level);
        this.setAbilityName("lightning_raze");
        this.setElement(BendingStyleIds.LIGHTNING);
        this.setDamageTypeKey(AvatarDamageSource.LIGHTNING);
        this.setLifeTime(12);
        this.setPierces(true);
        this.noPhysics = true;
        this.setsFires = true;
        this.lightTnt = true;
    }

    @Override
    protected boolean shouldDiscardOnBlockCollision() {
        return false;
    }

    @Override
    protected boolean shouldCollideWithEntities() {
        return false;
    }

    @Override
    protected void spawnClientParticles() {
        for (int i = 0; i < 6; i++) {
            double ox = (this.random.nextDouble() - 0.5) * 1.1;
            double oy = this.random.nextDouble() * 5.0;
            double oz = (this.random.nextDouble() - 0.5) * 1.1;
            this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, this.getX() + ox, this.getY() + oy, this.getZ() + oz, 0.0, 0.08, 0.0);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && !this.struck) {
            this.struck = true;
            this.tryIgniteAtCollision();
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 0.5, this.getZ(), 24, 0.9, 1.2, 0.9, 0.16);
            }
            this.level().playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.1F, 1.1F);
            LivingEntity owner = this.getOwner();
            if (owner != null) {
                List<Entity> targets = this.level().getEntities(this, this.getBoundingBox().inflate(2.5, 4.0, 2.5), this::canCollideWith);
                DamageSource src = AvatarDamageSource.causeLightningDamage(this.level(), this, owner);
                for (Entity target : targets) {
                    if (DamageUtils.isDamageable(owner, target)) {
                        DamageUtils.attackEntity(owner, target, src, this.getDamage(), this.getPerformanceAmount(), this.getAbilityName(), this.getXp());
                        target.igniteForSeconds(2);
                        if (target instanceof LivingEntity living) {
                            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 1));
                        }
                    }
                }
            }
        }
    }
}
