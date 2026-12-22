package com.crowsofwar.avatar.bending.bending.air.tickhandlers;

import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class AirParticleSpawner extends TickHandler {
    public AirParticleSpawner(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        Level level = ctx.getWorld();
        int duration = ctx.getData().getTickHandlerDuration(this);
        if (level instanceof ServerLevel serverLevel && duration % 2 == 0) {
            serverLevel.sendParticles(ParticleTypes.CLOUD, entity.getX(), entity.getY() + 0.2, entity.getZ(), 2, 0.25, 0.1, 0.25, 0.01);
        }
        return entity.onGround() || duration >= 40;
    }
}
