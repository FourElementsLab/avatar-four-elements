package com.crowsofwar.avatar.bending.bending.fire.statctrls;

import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class StatCtrlFireJump extends StatusControl {
    public StatCtrlFireJump() {
        super(15, "CONTROL_JUMP", CrosshairPosition.BELOW_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        Vec3 look = entity.getLookAngle();
        entity.setDeltaMovement(look.x * 1.25, Math.max(0.88, look.y * 1.15), look.z * 1.25);
        entity.fallDistance = 0.0F;
        entity.hurtMarked = true;
        ctx.getData().getMiscData().addFallAbsorption(10.0F);

        if (entity.level() instanceof ServerLevel serverLevel) {
            FireKarmaHandler.spawnFireJumpBurst(serverLevel, entity, true);
            FireColor fc = FireKarmaHandler.getFireColor(entity);
            for (int i = 0; i < 18; i++) {
                double ang = (i / 18.0) * Math.PI * 2.0;
                double rx = entity.getX() + Math.cos(ang) * 1.4;
                double rz = entity.getZ() + Math.sin(ang) * 1.4;
                if (fc == FireColor.BLUE) {
                    serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, rx, entity.getY() + 0.15, rz, 1, 0.05, 0.08, 0.05, 0.04);
                } else {
                    serverLevel.sendParticles(AvatarParticles.FIRE.get(), rx, entity.getY() + 0.15, rz, 1, 0.05, 0.08, 0.05, 0.04);
                }
            }
        }
        entity.level().playSound(null, entity.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.1F, 0.9F);
        entity.level().playSound(null, entity.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.75F, 1.2F);
        return true;
    }
}
