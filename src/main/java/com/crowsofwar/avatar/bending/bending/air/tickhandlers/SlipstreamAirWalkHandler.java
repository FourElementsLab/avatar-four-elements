package com.crowsofwar.avatar.bending.bending.air.tickhandlers;

import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class SlipstreamAirWalkHandler extends TickHandler {
    public SlipstreamAirWalkHandler(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        if (!entity.onGround() && entity.getDeltaMovement().y < -0.15) {
            Vec3 vel = entity.getDeltaMovement();
            entity.setDeltaMovement(vel.x, -0.15, vel.z);
        }
        return ctx.getData().getTickHandlerDuration(this) >= 200;
    }
}
