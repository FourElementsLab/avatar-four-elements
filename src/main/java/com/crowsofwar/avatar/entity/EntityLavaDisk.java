package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.blocks.tiles.TempBlockEntity;
import com.crowsofwar.avatar.entity.data.IFireEntity;
import com.crowsofwar.avatar.entity.data.OffensiveBehaviour;
import com.crowsofwar.avatar.registry.AvatarBlocks;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class EntityLavaDisk extends EntityOffensive implements IFireEntity {
    public EntityLavaDisk(EntityType<? extends EntityLavaDisk> type, Level level) {
        super(type, level);
        this.setAbilityName("lava_disk");
        this.setElement(BendingStyleIds.LAVA);
        this.setDamageTypeKey(AvatarDamageSource.FIRE);
        this.setBehaviour(new OffensiveBehaviour.Thrown());
        this.setDamage(6.0F);
        this.setFireTime(4);
        this.setsFires = true;
        this.lightTnt = true;
        this.setPierces(true);
        this.setEntitySize(1.2F, 0.35F);
        this.setLifeTime(45);
    }

    @Override
    protected void spawnClientParticles() {
        for (int i = 0; i < 2; i++) {
            double ox = (this.random.nextDouble() - 0.5) * 0.7;
            double oz = (this.random.nextDouble() - 0.5) * 0.7;
            this.level().addParticle(AvatarParticles.FIRE.get(), this.getX() + ox, this.getY() + 0.15, this.getZ() + oz, 0.0, 0.02, 0.0);
        }
        if (this.tickCount % 2 == 0) {
            this.level().addParticle(AvatarParticles.FLAMES.get(), this.getX(), this.getY() + 0.12, this.getZ(), 0.0, 0.02, 0.0);
        }
        if (this.tickCount % 3 == 0) {
            this.level().addParticle(ParticleTypes.LAVA, this.getX(), this.getY() + 0.15, this.getZ(), 0.0, 0.03, 0.0);
        }
    }

    @Override
    protected void onCollideWithBlock() {
        Level level = this.level();
        if (!level.isClientSide) {
            BlockPos pos = this.blockPosition();
            BlockPos below = pos.below();
            BlockState belowState = level.getBlockState(below);
            BlockPos target = (!belowState.isAir() && belowState.getDestroySpeed(level, below) >= 0.0F) ? below : pos;
            BlockState prevState = level.getBlockState(target);
            if (prevState.getDestroySpeed(level, target) >= 0.0F
                    && !prevState.is(AvatarBlocks.TEMP_BLOCK.get())
                    && !prevState.hasBlockEntity()) {
                level.setBlock(target, AvatarBlocks.TEMP_BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
                if (level.getBlockEntity(target) instanceof TempBlockEntity tbe) {
                    tbe.setRestoreBlock(prevState);
                    tbe.setRenderBlock(Blocks.LAVA.defaultBlockState());
                    tbe.setLifetime(120 + this.random.nextInt(60));
                }
            }
            level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 0.75F, 1.1F);
        }
        super.onCollideWithBlock();
    }
}
