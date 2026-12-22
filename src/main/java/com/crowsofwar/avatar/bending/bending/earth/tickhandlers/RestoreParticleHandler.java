package com.crowsofwar.avatar.bending.bending.earth.tickhandlers;

import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class RestoreParticleHandler extends TickHandler {
    public RestoreParticleHandler(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        Level level = ctx.getWorld();
        int duration = ctx.getData().getTickHandlerDuration(this);
        if (level instanceof ServerLevel serverLevel && duration % 6 == 0) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, entity.getX(), entity.getY() + 1.0, entity.getZ(), 2, 0.35, 0.45, 0.35, 0.01);
        }
        return duration >= 200;
    }
}
