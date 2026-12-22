package com.crowsofwar.avatar.bending.bending.water.tickhandlers;

import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class WaterParticleSpawner extends TickHandler {
    public WaterParticleSpawner(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        Level level = ctx.getWorld();
        int duration = ctx.getData().getTickHandlerDuration(this);
        if (level instanceof ServerLevel serverLevel && duration % 2 == 0) {
            serverLevel.sendParticles(ParticleTypes.SPLASH, entity.getX(), entity.getY() + 0.3, entity.getZ(), 3, 0.25, 0.15, 0.25, 0.03);
        }
        return duration >= 40;
    }
}
