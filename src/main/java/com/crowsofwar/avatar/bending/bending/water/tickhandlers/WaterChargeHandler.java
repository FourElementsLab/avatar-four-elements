package com.crowsofwar.avatar.bending.bending.water.tickhandlers;

import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class WaterChargeHandler extends TickHandler {
    public WaterChargeHandler(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        Level level = ctx.getWorld();
        int duration = ctx.getData().getTickHandlerDuration(this);
        if (level instanceof ServerLevel serverLevel && duration % 2 == 0) {
            double angle = duration * 0.5;
            double px = entity.getX() + Math.cos(angle) * 1.1;
            double py = entity.getY() + 1.0;
            double pz = entity.getZ() + Math.sin(angle) * 1.1;
            serverLevel.sendParticles(ParticleTypes.SPLASH, px, py, pz, 4, 0.15, 0.15, 0.15, 0.04);
        }
        if (duration >= 40) {
            ctx.getData().removeStatusControl(StatusControlController.RELEASE_WATER);
            ctx.getData().addTickHandler(TickHandlerController.WATER_BURST, ctx);
            return true;
        }
        return false;
    }
}
