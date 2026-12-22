package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.IWaterEntity;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.core.particles.ParticleTypes;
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
                        this.getX() + this.random.nextGaussian() * 0.2,
                        this.getY() + this.random.nextGaussian() * 0.2,
                        this.getZ() + this.random.nextGaussian() * 0.2,
                        this.getDeltaMovement().x * 0.3,
                        this.getDeltaMovement().y * 0.3 + 0.05,
                        this.getDeltaMovement().z * 0.3
                );
            }
        } else if (this.horizontalCollision || this.verticalCollision) {
            this.discard();
        }
    }
}
