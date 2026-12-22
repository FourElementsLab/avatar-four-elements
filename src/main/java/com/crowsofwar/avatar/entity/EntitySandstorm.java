package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.SandstormMovementHandler;
import com.crowsofwar.avatar.util.data.StatusControlController;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class EntitySandstorm extends EntityOffensive implements SandstormMovementHandler.MovementTarget {
    private static final DustParticleOptions SAND_DUST = new DustParticleOptions(new Vector3f(0.86F, 0.76F, 0.50F), 1.65F);

    private final SandstormMovementHandler movementHandler;
    private float velocityMultiplier = 1.0F;
    private float strength = 1.0F;

    public EntitySandstorm(EntityType<? extends EntitySandstorm> type, Level level) {
        super(type, level);
        this.movementHandler = new SandstormMovementHandler(this);
        this.setAbilityName("sandstorm");
        this.setElement(BendingStyleIds.SAND);
        this.setDamageTypeKey(AvatarDamageSource.SANDSTORM);
        this.setPierces(true);
        this.setLifeTime(220);
        this.setNoGravity(true);
    }

    @Override
    public void tick() {
        super.tick();
        // Continuous tornado spin for renderer
        this.setYRot((this.getYRot() + 20.0F) % 360.0F);

        if (this.level().isClientSide) {
            return;
        }

        this.movementHandler.update();
        hugTerrain();

        if (this.level() instanceof ServerLevel serverLevel) {
            spawnVortexParticles(serverLevel);
            applyVortexPhysics(serverLevel);
            if (this.tickCount % 12 == 0) {
                serverLevel.playSound(null, this.blockPosition(), SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 0.7F, 0.65F);
            }
        }
    }

    private void hugTerrain() {
        BlockPos pos = this.blockPosition();
        boolean insideSolid = !this.level().getBlockState(pos).isAir() && !this.level().getBlockState(pos).getCollisionShape(this.level(), pos).isEmpty();
        boolean aboveSolid = !this.level().getBlockState(pos.below()).isAir() && !this.level().getBlockState(pos.below()).getCollisionShape(this.level(), pos.below()).isEmpty();
        Vec3 vel = this.velocity();
        if (insideSolid) {
            // Smoothly step up hills/ledges instead of getting stuck
            this.setPos(this.getX(), this.getY() + 0.35, this.getZ());
            this.setVelocity(new Vec3(vel.x, 0.0, vel.z));
        } else if (!aboveSolid) {
            // Gently descend onto ground
            this.setVelocity(new Vec3(vel.x, -0.22, vel.z));
        } else {
            this.setVelocity(new Vec3(vel.x, 0.0, vel.z));
        }
    }

    private void spawnVortexParticles(ServerLevel level) {
        double baseAngle = this.tickCount * 0.65;
        for (int ring = 0; ring < 4; ring++) {
            double h = 0.3 + ring * 0.95;
            double radius = 0.65 + ring * 0.48;
            double ang = baseAngle + ring * 1.4;
            double px = this.getX() + Math.cos(ang) * radius;
            double pz = this.getZ() + Math.sin(ang) * radius;
            level.sendParticles(SAND_DUST, px, this.getY() + h, pz, 2, 0.12, 0.12, 0.12, 0.02);
            if (ring == 1 || ring == 3) {
                level.sendParticles(AvatarParticles.AIR.get(), this.getX() - Math.cos(ang) * radius, this.getY() + h, this.getZ() - Math.sin(ang) * radius, 1, 0.1, 0.1, 0.1, 0.02);
            }
        }
        if (this.tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY() + 0.4, this.getZ(), 1, 0.45, 0.2, 0.45, 0.01);
        }
    }

    private void applyVortexPhysics(ServerLevel level) {
        LivingEntity owner = this.getOwner();
        double pullRadius = 5.5 * this.strength;
        List<LivingEntity> victims = level.getEntitiesOfClass(
                LivingEntity.class,
                this.getBoundingBox().inflate(pullRadius, 3.0, pullRadius),
                e -> e != owner && e.isAlive() && !e.isSpectator()
        );
        Vec3 stormVel = this.velocity();
        boolean expiring = this.tickCount >= this.getLifeTime() - 2;

        for (LivingEntity victim : victims) {
            if (owner != null && !DamageUtils.isDamageable(owner, victim)) {
                continue;
            }
            Vec3 toCenter = new Vec3(this.getX() - victim.getX(), 0.0, this.getZ() - victim.getZ());
            double dist = toCenter.length();
            Vec3 radialDir;
            if (dist > 0.05) {
                radialDir = toCenter.scale(1.0 / dist);
            } else {
                double ang = (this.tickCount * 0.5) + victim.getId();
                radialDir = new Vec3(Math.cos(ang), 0.0, Math.sin(ang));
            }

            if (expiring) {
                Vec3 fling = radialDir.scale(-0.6).add(stormVel.x * 1.4, 0.5, stormVel.z * 1.4);
                victim.setDeltaMovement(fling);
                victim.hurtMarked = true;
            } else {
                double relY = Math.max(0.0, victim.getY() - this.getY());
                double orbitRadius = 0.9 + Math.min(1.4, relY * 0.24);
                double radialError = dist - orbitRadius;
                Vec3 inward = radialDir.scale(Mth.clamp(radialError * 0.34, -0.25, 0.55));
                Vec3 tangent = new Vec3(-radialDir.z, 0.0, radialDir.x).scale(0.45 * Math.max(0.85, this.strength));

                double desiredY = this.getY() + 2.4 + Math.sin(this.tickCount * 0.25 + victim.getId()) * 0.6;
                double lift = Mth.clamp((desiredY - victim.getY()) * 0.24, -0.15, 0.32);

                // Carry victims along with the sandstorm's travel velocity while swirling them
                victim.setDeltaMovement(
                        inward.x + tangent.x + stormVel.x * 1.15,
                        lift,
                        inward.z + tangent.z + stormVel.z * 1.15
                );
                victim.hurtMarked = true;
                victim.fallDistance = 0.0F;

                float spunYaw = (victim.getYRot() + 22.0F) % 360.0F;
                victim.setYRot(spunYaw);
                victim.setYHeadRot(spunYaw);
                victim.yBodyRot = spunYaw;
            }

            victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false));
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false));

            if (this.tickCount % 12 == 0) {
                float dmg = Math.max(2.0F, this.getDamage());
                victim.hurt(AvatarDamageSource.causeSandstormDamage(level, this, owner), dmg);
            }
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!this.level().isClientSide && this.getOwner() != null) {
            BendingData data = BendingData.getFromEntity(this.getOwner());
            if (data != null) {
                data.removeStatusControl(StatusControlController.SANDSTORM_REDIRECT);
            }
        }
        super.remove(reason);
    }

    public SandstormMovementHandler getMovementHandler() {
        return this.movementHandler;
    }

    @Override
    public Vec3 getSandstormVelocity() {
        return this.velocity();
    }

    @Override
    public void setSandstormVelocity(Vec3 velocity) {
        this.setVelocity(velocity);
    }

    @Override
    public float getVelocityMultiplier() {
        return this.velocityMultiplier;
    }

    public void setVelocityMultiplier(float velocityMultiplier) {
        this.velocityMultiplier = velocityMultiplier;
    }

    @Override
    public int getSandstormTickCount() {
        return this.tickCount;
    }

    public float getStrength() {
        return this.strength;
    }

    public void setStrength(float strength) {
        this.strength = strength;
    }
}
