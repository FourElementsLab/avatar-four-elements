package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.IWaterEntity;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class EntityWaterCannon extends EntityOffensive implements IWaterEntity {
    public EntityWaterCannon(EntityType<? extends EntityWaterCannon> type, Level level) {
        super(type, level);
        this.setAbilityName("water_blast");
        this.setElement(BendingStyleIds.WATER);
        this.setDamageTypeKey(AvatarDamageSource.WATER_BLAST);
        this.putsOutFires = true;
        this.setPierces(true);
        this.setLifeTime(40);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isAlive()) {
            return;
        }
        if (this.level().isClientSide) {
            for (int i = 0; i < 4; i++) {
                this.level().addParticle(
                        ParticleTypes.SPLASH,
                        this.getX() + this.random.nextGaussian() * 0.22,
                        this.getY() + this.random.nextGaussian() * 0.22,
                        this.getZ() + this.random.nextGaussian() * 0.22,
                        this.getDeltaMovement().x * 0.3,
                        this.getDeltaMovement().y * 0.3 + 0.05,
                        this.getDeltaMovement().z * 0.3
                );
            }
            // Subtle white pressurized foam & bubble trail
            if (this.tickCount % 2 == 0) {
                this.level().addParticle(
                        ParticleTypes.CLOUD,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.28,
                        this.getY() + 0.15 + (this.random.nextDouble() - 0.5) * 0.2,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.28,
                        this.getDeltaMovement().x * 0.1,
                        0.02,
                        this.getDeltaMovement().z * 0.1
                );
            }
            this.level().addParticle(
                    ParticleTypes.BUBBLE_POP,
                    this.getX() + (this.random.nextDouble() - 0.5) * 0.3,
                    this.getY() + (this.random.nextDouble() - 0.5) * 0.3,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 0.3,
                    0.0, 0.04, 0.0
            );
        } else if (this.horizontalCollision || this.verticalCollision) {
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY(), this.getZ(), 14, 0.3, 0.3, 0.3, 0.12);
                sl.sendParticles(ParticleTypes.BUBBLE_POP, this.getX(), this.getY(), this.getZ(), 8, 0.25, 0.25, 0.25, 0.06);
                sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.1, this.getZ(), 4, 0.2, 0.15, 0.2, 0.03);
            }
            this.discard();
        }
    }
}
