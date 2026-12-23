package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.IWaterEntity;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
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
            double width = Math.max(1.5, this.getBbWidth());
            double height = Math.max(1.2, this.getBbHeight());
            for (int i = 0; i < 5; i++) {
                level.addParticle(
                        ParticleTypes.SPLASH,
                        this.getX() + (this.random.nextDouble() - 0.5) * width,
                        this.getY() + this.random.nextDouble() * height * 0.75,
                        this.getZ() + (this.random.nextDouble() - 0.5) * width,
                        this.getDeltaMovement().x * 0.2,
                        0.16,
                        this.getDeltaMovement().z * 0.2
                );
            }
            // White ocean-wave foam crest scaled to wave dimensions
            for (int i = 0; i < 2; i++) {
                level.addParticle(
                        ParticleTypes.CLOUD,
                        this.getX() + (this.random.nextDouble() - 0.5) * width * 0.9,
                        this.getY() + height * (0.55 + this.random.nextDouble() * 0.30),
                        this.getZ() + (this.random.nextDouble() - 0.5) * width * 0.9,
                        this.getDeltaMovement().x * 0.12,
                        0.04,
                        this.getDeltaMovement().z * 0.12
                );
                level.addParticle(
                        ParticleTypes.BUBBLE_POP,
                        this.getX() + (this.random.nextDouble() - 0.5) * width * 0.85,
                        this.getY() + height * (0.30 + this.random.nextDouble() * 0.35),
                        this.getZ() + (this.random.nextDouble() - 0.5) * width * 0.85,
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
            if (level instanceof ServerLevel sl) {
                double spread = Math.max(0.6, this.getBbWidth() * 0.35);
                sl.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 0.6, this.getZ(), 18, spread, 0.5, spread, 0.14);
                sl.sendParticles(ParticleTypes.BUBBLE_POP, this.getX(), this.getY() + 0.5, this.getZ(), 10, spread, 0.4, spread, 0.08);
                sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.8, this.getZ(), 6, spread, 0.3, spread, 0.04);
            }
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
