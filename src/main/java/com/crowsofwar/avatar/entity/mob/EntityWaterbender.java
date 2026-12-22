package com.crowsofwar.avatar.entity.mob;

import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.BenderEntityComponent;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class EntityWaterbender extends EntityHumanBender {
    private static final DustParticleOptions BLOOD_CRIMSON = new DustParticleOptions(new Vector3f(0.75F, 0.05F, 0.14F), 1.25F);
    private int bloodCooldown = 60;
    private int bloodHoldTicks = 0;

    public EntityWaterbender(EntityType<? extends EntityWaterbender> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseBenderAttributes()
                .add(Attributes.MAX_HEALTH, 26.0)
                .add(Attributes.MOVEMENT_SPEED, 0.31);
    }

    @Override
    protected Bender initBender() {
        return new WaterbenderBenderComponent();
    }

    @Override
    protected void addBendingTasks() {
        BendingAi waveAi = Abilities.getAi("wave", this, this.getBender());
        if (waveAi != null) {
            this.goalSelector.addGoal(1, waveAi);
        }
        BendingAi waterArcAi = Abilities.getAi("water_arc", this, this.getBender());
        if (waterArcAi != null) {
            this.goalSelector.addGoal(2, waterArcAi);
        }
        this.goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.0, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.bloodCooldown > 0) {
            this.bloodCooldown--;
        }

        LivingEntity target = this.getTarget();
        boolean lowHp = this.getHealth() <= this.getMaxHealth() * 0.30F;
        if (!lowHp || target == null || !target.isAlive()) {
            this.bloodHoldTicks = 0;
            return;
        }

        // Subtle crimson aura while desperate below 30% HP
        if (this.tickCount % 6 == 0) {
            serverLevel.sendParticles(BLOOD_CRIMSON, this.getX(), this.getY() + 1.1, this.getZ(), 3, 0.35, 0.45, 0.35, 0.01);
        }

        double dist = this.distanceTo(target);
        if (this.bloodHoldTicks > 0) {
            this.bloodHoldTicks++;
            this.getNavigation().stop();
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (dist <= 16.0) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 3, false, false));
                target.setDeltaMovement(target.getDeltaMovement().scale(0.3).add(0.0, 0.12, 0.0));
                target.hurtMarked = true;
                serverLevel.sendParticles(BLOOD_CRIMSON, target.getX(), target.getY() + 1.0, target.getZ(), 6, 0.35, 0.5, 0.35, 0.02);
            }
            if (this.bloodHoldTicks >= 16) {
                this.bloodHoldTicks = 0;
                this.bloodCooldown = 160;
                Vec3 throwDir = target.position().subtract(this.position());
                if (throwDir.lengthSqr() > 1.0E-4) {
                    throwDir = throwDir.normalize();
                } else {
                    throwDir = this.getLookAngle();
                }
                target.setDeltaMovement(throwDir.x * 1.05, 0.42, throwDir.z * 1.05);
                target.hurtMarked = true;
                target.hurt(AvatarDamageSource.causeWaterDamage(serverLevel, this, this), 4.5F);
                serverLevel.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 0.9F, 0.85F);
            }
            return;
        }

        if (this.bloodCooldown <= 0 && dist <= 13.0 && this.hasLineOfSight(target)) {
            this.bloodHoldTicks = 1;
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 0.85F, 0.95F);
            serverLevel.sendParticles(BLOOD_CRIMSON, this.getX(), this.getY() + 1.2, this.getZ(), 8, 0.4, 0.4, 0.4, 0.02);
        }
    }

    @Override
    protected int getNumSkins() {
        return 1;
    }

    @Override
    public UUID getElement() {
        return BendingStyleIds.WATER;
    }

    private class WaterbenderBenderComponent extends BenderEntityComponent {
        private WaterbenderBenderComponent() {
            super(EntityWaterbender.this);
        }

        @Override
        public boolean consumeWaterLevel(int amount) {
            return true;
        }
    }
}
