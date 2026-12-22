package com.crowsofwar.avatar.bending.bending.lava;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.blocks.tiles.TempBlockEntity;
import com.crowsofwar.avatar.registry.AvatarBlocks;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class AbilityLavaWall extends Ability {
    public AbilityLavaWall() {
        super(Lavabending.ID, "lava_wall");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        Direction forward = entity.getDirection();
        Direction side = forward.getClockWise();
        BlockPos baseCenter = entity.blockPosition().relative(forward, 3);

        for (int w = -2; w <= 2; w++) {
            for (int h = 0; h < 3; h++) {
                BlockPos pos = baseCenter.relative(side, w).above(h);
                BlockState existing = level.getBlockState(pos);
                if (!existing.isAir() && !existing.canBeReplaced()) {
                    continue;
                }
                level.setBlock(pos, AvatarBlocks.TEMP_BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
                if (level.getBlockEntity(pos) instanceof TempBlockEntity tbe) {
                    BlockState visual = (h == 1 && Math.abs(w) <= 1)
                            ? Blocks.LAVA.defaultBlockState()
                            : Blocks.MAGMA_BLOCK.defaultBlockState();
                    tbe.setRestoreBlock(Blocks.AIR.defaultBlockState());
                    tbe.setRenderBlock(visual);
                    tbe.setLifetime(140);
                }
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(AvatarParticles.FIRE.get(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.03);
                    serverLevel.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0.2, 0.2, 0.2, 0.02);
                }
            }
        }
        level.playSound(null, baseCenter, SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.0F, 0.65F);
        level.playSound(null, baseCenter, SoundEvents.LAVA_POP, SoundSource.PLAYERS, 1.0F, 0.75F);
    }
}
