package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.common.BattleScarHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.entity.data.IFireEntity;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.world.explosions.AvatarCombustionExplosion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

public class EntityExplosionSpawner extends EntityOffensive implements IFireEntity {
    private static final DustParticleOptions TRAIL_EMBER = new DustParticleOptions(new Vector3f(1.0F, 0.42F, 0.08F), 1.45F);

    private int maxExplosions = 5;
    private int explosionsSpawned = 0;
    private int frequency = 6;

    public EntityExplosionSpawner(EntityType<? extends EntityExplosionSpawner> type, Level level) {
        super(type, level);
        this.setAbilityName("explosive_pillar");
        this.setElement(BendingStyleIds.COMBUSTION);
        this.setDamageTypeKey(AvatarDamageSource.COMBUSTION);
        this.setExplode(true);
        this.setExplosionSize(2.0F);
        this.setLifeTime(45);
        this.noPhysics = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isAlive()) {
            return;
        }
        Level level = this.level();
        BlockPos pos = this.blockPosition();
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);

        if (level.isClientSide) {
            for (int i = 0; i < 4; i++) {
                level.addParticle(
                        ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        this.getX() + this.random.nextGaussian() * 0.28,
                        this.getY() + 0.15,
                        this.getZ() + this.random.nextGaussian() * 0.28,
                        0.0, 0.06, 0.0
                );
                level.addParticle(
                        TRAIL_EMBER,
                        this.getX() + this.random.nextGaussian() * 0.35,
                        this.getY() + 0.2,
                        this.getZ() + this.random.nextGaussian() * 0.35,
                        0.0, 0.08, 0.0
                );
            }
            if (this.random.nextDouble() < 0.65) {
                level.addParticle(
                        ParticleTypes.LAVA,
                        this.getX() + this.random.nextGaussian() * 0.3,
                        this.getY() + 0.2,
                        this.getZ() + this.random.nextGaussian() * 0.3,
                        0.0, 0.12, 0.0
                );
            }
            return;
        }

        if (this.tickCount % 3 == 0 && !belowState.isAir()) {
            level.playSound(null, pos, belowState.getSoundType(level, below, this).getBreakSound(), SoundSource.PLAYERS, 0.9F, 0.8F);
        }

        if (this.tickCount >= 4 && this.tickCount % this.frequency == 0) {
            float power = Math.max(1.35F, this.getExplosionSize());
            if (level instanceof ServerLevel serverLevel) {
                spawnPillarEruptionVfx(serverLevel, power);
            }
            AvatarCombustionExplosion.explode(
                    level,
                    this.getOwner() != null ? this.getOwner() : this,
                    this.getX(),
                    this.getY(),
                    this.getZ(),
                    power,
                    false,
                    Level.ExplosionInteraction.NONE
            );
            this.explosionsSpawned++;
            if (this.explosionsSpawned >= this.maxExplosions) {
                this.discard();
                return;
            }
        }

        if (belowState.isAir() || level.getBlockState(pos).isSolid()) {
            this.discard();
        }
    }

    private void spawnPillarEruptionVfx(ServerLevel level, float power) {
        FireColor fc = FireKarmaHandler.getFireColor(this.getOwner());
        DustParticleOptions outer = new DustParticleOptions(FireKarmaHandler.getFireRgb(fc), 1.65F);
        DustParticleOptions core = new DustParticleOptions(FireKarmaHandler.getCoreRgb(fc), 1.35F);

        double cx = this.getX();
        double cy = this.getY();
        double cz = this.getZ();

        // Towering 5.5-block spiraling vertical fire pillar!
        for (int step = 0; step < 12; step++) {
            double h = step * 0.48;
            double r = 0.55 + (step / 12.0) * 0.75;
            double ang1 = step * 0.85 + this.explosionsSpawned * 1.1;
            double ang2 = ang1 + Math.PI;
            level.sendParticles(outer, cx + Math.cos(ang1) * r, cy + h, cz + Math.sin(ang1) * r, 2, 0.08, 0.08, 0.08, 0.03);
            level.sendParticles(core, cx + Math.cos(ang2) * r, cy + h, cz + Math.sin(ang2) * r, 2, 0.06, 0.06, 0.06, 0.03);
            if (step % 2 == 0) {
                if (fc == FireColor.BLUE) {
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, cy + h, cz, 4, 0.45, 0.2, 0.45, 0.06);
                } else {
                    level.sendParticles(AvatarParticles.FIRE.get(), cx, cy + h, cz, 5, 0.45, 0.2, 0.45, 0.07);
                }
            }
        }
        level.sendParticles(ParticleTypes.LAVA, cx, cy + 1.5, cz, 12, 0.4, 1.2, 0.4, 0.16);
        level.playSound(null, cx, cy, cz, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.7F + this.explosionsSpawned * 0.08F);
        BattleScarHandler.applyScorchPatch(level, this.position(), power * 1.05, fc);
        BattleScarHandler.applyCrackPatch(level, this.position(), power * 0.95);
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return false;
    }

    public int getMaxExplosions() {
        return this.maxExplosions;
    }

    public void setMaxExplosions(int maxExplosions) {
        this.maxExplosions = Math.max(1, maxExplosions);
    }

    public void setFrequency(int frequency) {
        this.frequency = Math.max(2, frequency);
    }
}
