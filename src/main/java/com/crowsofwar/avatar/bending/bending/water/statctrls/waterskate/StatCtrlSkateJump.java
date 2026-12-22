package com.crowsofwar.avatar.bending.bending.water.statctrls.waterskate;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class StatCtrlSkateJump extends StatusControl {
    public StatCtrlSkateJump() {
        super(9, "CONTROL_JUMP", CrosshairPosition.BELOW_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        Level level = ctx.getWorld();
        boolean nearWater = entity.isInWater()
                || entity.onGround()
                || level.getFluidState(entity.blockPosition()).is(FluidTags.WATER)
                || level.getFluidState(entity.blockPosition().below()).is(FluidTags.WATER);
        if (!nearWater) {
            return false;
        }
        Vec3 vel = entity.getDeltaMovement();
        entity.setDeltaMovement(vel.x * 1.15, 0.62, vel.z * 1.15);
        entity.hurtMarked = true;
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SPLASH, entity.getX(), entity.getY() + 0.15, entity.getZ(), 18, 0.45, 0.15, 0.45, 0.12);
            sl.sendParticles(ParticleTypes.BUBBLE_POP, entity.getX(), entity.getY() + 0.1, entity.getZ(), 10, 0.35, 0.1, 0.35, 0.08);
            sl.playSound(null, entity.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.75F, 1.25F);
        }
        // Keep SKATING_JUMP active so you can leap again when landing back on water
        return false;
    }
}
