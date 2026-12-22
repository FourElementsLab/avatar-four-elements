package com.crowsofwar.avatar.bending.bending.air.tickhandlers;

import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class AirBurstHandler extends TickHandler {
    public AirBurstHandler(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        Level level = ctx.getWorld();
        int duration = ctx.getData().getTickHandlerDuration(this);
        if (level instanceof ServerLevel serverLevel && duration % 3 == 0) {
            double angle = duration * 0.6;
            double px = entity.getX() + Math.cos(angle) * 1.1;
            double py = entity.getY() + 0.8;
            double pz = entity.getZ() + Math.sin(angle) * 1.1;
            serverLevel.sendParticles(ParticleTypes.CLOUD, px, py, pz, 2, 0.15, 0.15, 0.15, 0.02);
        }
        return duration >= 40;
    }
}
