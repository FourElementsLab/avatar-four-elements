package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.IWaterEntity;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class EntityWave extends EntityOffensive implements IWaterEntity {
    private boolean createExplosion = false;

    public EntityWave(EntityType<? extends EntityWave> type, Level level) {
        super(type, level);
        this.setAbilityName("wave");
        this.setElement(BendingStyleIds.WATER);
        this.setDamageTypeKey(AvatarDamageSource.WAVE);
        this.putsOutFires = true;
        this.setPierces(true);
        this.setEntitySize(2.0F, 1.8F);
        this.setLifeTime(60);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isAlive()) {
            return;
        }
        Level level = this.level();
        if (level.isClientSide) {
            for (int i = 0; i < 4; i++) {
                level.addParticle(
                        ParticleTypes.SPLASH,
                        this.getX() + (this.random.nextDouble() - 0.5) * 1.8,
                        this.getY() + this.random.nextDouble() * 1.2,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 1.8,
                        this.getDeltaMovement().x * 0.2,
                        0.15,
                        this.getDeltaMovement().z * 0.2
                );
            }
            // White ocean-wave foam crest
            for (int i = 0; i < 2; i++) {
                level.addParticle(
                        ParticleTypes.CLOUD,
                        this.getX() + (this.random.nextDouble() - 0.5) * 1.7,
                        this.getY() + 0.85 + this.random.nextDouble() * 0.45,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 1.7,
                        this.getDeltaMovement().x * 0.12,
                        0.04,
                        this.getDeltaMovement().z * 0.12
                );
                level.addParticle(
                        ParticleTypes.BUBBLE_POP,
                        this.getX() + (this.random.nextDouble() - 0.5) * 1.6,
                        this.getY() + 0.45 + this.random.nextDouble() * 0.5,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 1.6,
                        0.0,
                        0.08,
                        0.0
                );
            }
            return;
        }
        BlockPos pos = this.blockPosition();
        BlockState inState = level.getBlockState(pos);
        if (inState.isSolid()) {
            if (this.createExplosion) {
                level.explode(this.getOwner() != null ? this.getOwner() : this, this.getX(), this.getY(), this.getZ(),
                        2.0F, Level.ExplosionInteraction.NONE);
            }
            this.discard();
        }
    }

    public boolean doesCreateExplosion() {
        return this.createExplosion;
    }

    public void setCreateExplosion(boolean createExplosion) {
        this.createExplosion = createExplosion;
    }
}
