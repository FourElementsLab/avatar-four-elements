package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EntityTornado extends EntityOffensive {
    private float pullStrength = 0.5F;

    public EntityTornado(EntityType<? extends EntityTornado> type, Level level) {
        super(type, level);
        this.setAbilityName("tornado");
        this.setElement(BendingStyleIds.AIR);
        this.setDamageTypeKey(AvatarDamageSource.AIR);
        this.setPierces(true);
        this.setLifeTime(160);
        this.setEntitySize(2.0F, 5.0F);
    }

    private float getMasteryScale() {
        return Mth.clamp(this.getEntityHeight() / 5.0F, 0.85F, 1.80F);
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
        float scale = this.getMasteryScale();
        double baseAngle = this.tickCount * 0.72;
        int count = Math.round(14 * Mth.clamp(scale, 0.9F, 1.45F));
        for (int i = 0; i < count; i++) {
            double frac = (double) i / count;
            double h = 0.15 + frac * (5.0 * scale);
            double radius = (0.35 + h * 0.36) * (0.80 + 0.20 * scale);
            double angle = baseAngle + i * 0.95;
            double px = this.getX() + Math.cos(angle) * radius;
            double py = this.getY() + h;
            double pz = this.getZ() + Math.sin(angle) * radius;
            double vx = -Math.sin(angle) * 0.28 + this.velocity().x * 0.5;
            double vz = Math.cos(angle) * 0.28 + this.velocity().z * 0.5;
            this.level().addParticle(
                    (i % 3 == 0) ? ParticleTypes.POOF : ParticleTypes.CLOUD,
                    px, py, pz, vx, 0.12, vz
            );
        }
        if (this.tickCount % 2 == 0) {
            double ang = baseAngle * 1.3;
            double baseR = 0.6 * scale;
            this.level().addParticle(
                    ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    this.getX() + Math.cos(ang) * baseR,
                    this.getY() + 0.2,
                    this.getZ() + Math.sin(ang) * baseR,
                    -Math.sin(ang) * 0.18, 0.08, Math.cos(ang) * 0.18
            );
        }
    }

    private void hugTerrain() {
        BlockPos pos = this.blockPosition();
        boolean insideSolid = !this.level().getBlockState(pos).isAir()
                && !this.level().getBlockState(pos).getCollisionShape(this.level(), pos).isEmpty();
        boolean aboveSolid = !this.level().getBlockState(pos.below()).isAir()
                && !this.level().getBlockState(pos.below()).getCollisionShape(this.level(), pos.below()).isEmpty();
        Vec3 vel = this.velocity();
        if (insideSolid) {
            this.setPos(this.getX(), this.getY() + 0.35, this.getZ());
            this.setVelocity(new Vec3(vel.x, 0.0, vel.z));
        } else if (!aboveSolid) {
            this.setVelocity(new Vec3(vel.x, -0.22, vel.z));
        } else if (vel.y != 0.0) {
            this.setVelocity(new Vec3(vel.x, 0.0, vel.z));
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.setYRot((this.getYRot() + 24.0F) % 360.0F);
        if (this.level().isClientSide) {
            return;
        }
        hugTerrain();

        LivingEntity owner = this.getOwner();
        float scale = this.getMasteryScale();
        double pullRadius = 5.5 * (0.85 + 0.15 * scale);
        List<Entity> nearby = this.level().getEntities(
                this,
                this.getBoundingBox().inflate(pullRadius, 3.0 * scale, pullRadius),
                this::canCollideWith
        );
        DamageSource src = owner != null ? AvatarDamageSource.causeAirDamage(this.level(), this, owner) : null;
        Vec3 tornadoVel = this.velocity();
        boolean expiring = this.tickCount >= this.getLifeTime() - 2;

        for (Entity target : nearby) {
            Vec3 toCenter = new Vec3(this.getX() - target.getX(), 0.0, this.getZ() - target.getZ());
            double horizDist = toCenter.length();

            double relY = Math.max(0.0, target.getY() - this.getY());
            double orbitRadius = (0.85 + Math.min(1.5, relY * 0.25)) * (0.85 + 0.15 * scale);

            Vec3 radialDir;
            if (horizDist > 0.05) {
                radialDir = toCenter.scale(1.0 / horizDist);
            } else {
                double ang = (this.tickCount * 0.5) + target.getId();
                radialDir = new Vec3(Math.cos(ang), 0.0, Math.sin(ang));
            }

            if (expiring) {
                // Fling carried targets outward when the tornado dissipates
                Vec3 fling = radialDir.scale(-0.65).add(tornadoVel.x * 1.4, 0.55, tornadoVel.z * 1.4);
                target.setDeltaMovement(fling);
                target.hurtMarked = true;
            } else {
                double radialError = horizDist - orbitRadius;
                double pullFactor = Mth.clamp(radialError * (0.28 + 0.16 * this.pullStrength), -0.25, 0.58);
                Vec3 inward = radialDir.scale(pullFactor);
                // Strong tangential swirl around the funnel
                Vec3 tangent = new Vec3(-radialDir.z, 0.0, radialDir.x).scale(0.46 + 0.14 * this.pullStrength);

                // Smoothly lift and bob inside the tornado column
                double desiredY = this.getY() + (2.6 * scale) + Math.sin(this.tickCount * 0.25 + target.getId()) * 0.7;
                double liftY = Mth.clamp((desiredY - target.getY()) * 0.24, -0.15, 0.34);

                // Carry target along with the tornado's own movement velocity
                double vx = inward.x + tangent.x + tornadoVel.x * 1.15;
                double vz = inward.z + tangent.z + tornadoVel.z * 1.15;
                target.setDeltaMovement(vx, liftY, vz);
                target.hurtMarked = true;
                target.fallDistance = 0.0F;

                // Visibly spin the caught entity
                float spunYaw = (target.getYRot() + 24.0F) % 360.0F;
                target.setYRot(spunYaw);
                target.setYHeadRot(spunYaw);
                if (target instanceof LivingEntity living) {
                    living.yBodyRot = spunYaw;
                }
            }

            if (this.tickCount % 10 == 0 && owner != null && src != null && DamageUtils.isDamageable(owner, target) && this.getDamage() > 0.0F) {
                DamageUtils.attackEntity(owner, target, src, this.getDamage() * 0.5F, this.getPerformanceAmount(), this.getAbilityName(), this.getXp() * 0.25F);
            }
        }
    }

    public float getPullStrength() {
        return this.pullStrength;
    }

    public void setPullStrength(float pullStrength) {
        this.pullStrength = pullStrength;
    }
}
