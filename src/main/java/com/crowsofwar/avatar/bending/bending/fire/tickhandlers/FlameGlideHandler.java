package com.crowsofwar.avatar.bending.bending.fire.tickhandlers;

import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class FlameGlideHandler extends TickHandler {
    public FlameGlideHandler(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        Level level = ctx.getWorld();
        int duration = ctx.getData().getTickHandlerDuration(this);
        Vec3 look = entity.getLookAngle();
        entity.setDeltaMovement(entity.getDeltaMovement().scale(0.85).add(look.scale(0.18)));
        entity.fallDistance = 0.0F;
        entity.hurtMarked = true;
        if (level instanceof ServerLevel serverLevel && duration % 2 == 0) {
            FireKarmaHandler.spawnFireJumpBurst(serverLevel, entity, false);
        }
        return entity.onGround() || entity.isInWater() || duration >= 80;
    }
}
