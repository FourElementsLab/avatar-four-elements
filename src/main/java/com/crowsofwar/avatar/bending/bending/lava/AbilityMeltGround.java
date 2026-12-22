package com.crowsofwar.avatar.bending.bending.lava;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.blocks.tiles.TempBlockEntity;
import com.crowsofwar.avatar.registry.AvatarBlocks;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.Raytrace;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class AbilityMeltGround extends Ability {
    public AbilityMeltGround() {
        super(Lavabending.ID, "melt_ground");
        this.setBaseTier(2);
        this.requireRaytrace(16.0, false);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        BlockPos center;
        Entity target = Raytrace.getTargetEntity(entity, 16.0, e -> e instanceof LivingEntity);
        if (target != null) {
            center = target.blockPosition().below();
        } else if (ctx.getLookPosI() != null) {
            center = ctx.getLookPosI();
        } else {
            Vec3 fallback = entity.position().add(entity.getLookAngle().multiply(1, 0, 1).normalize().scale(5.0));
            center = BlockPos.containing(fallback).below();
        }

        int melted = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos pos = center.offset(dx, 0, dz);
                BlockState state = level.getBlockState(pos);
                if (state.isAir()
                        || state.getDestroySpeed(level, pos) < 0.0F
                        || state.is(AvatarBlocks.TEMP_BLOCK.get())
                        || state.hasBlockEntity()) {
                    continue;
                }
                level.setBlock(pos, AvatarBlocks.TEMP_BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
                if (level.getBlockEntity(pos) instanceof TempBlockEntity tbe) {
                    tbe.setRestoreBlock(state);
                    tbe.setRenderBlock(Blocks.LAVA.defaultBlockState());
                    tbe.setLifetime(100 + level.random.nextInt(101)); // 5-10 seconds
                }
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(AvatarParticles.FIRE.get(), pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0.02);
                    serverLevel.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 1, 0.2, 0.1, 0.2, 0.02);
                }
                melted++;
            }
        }
        if (melted > 0) {
            level.playSound(null, center, SoundEvents.BASALT_BREAK, SoundSource.PLAYERS, 0.9F, 0.7F);
            level.playSound(null, center, SoundEvents.LAVA_POP, SoundSource.PLAYERS, 1.0F, 0.85F);
        }
    }
}
