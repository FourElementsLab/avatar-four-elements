package com.crowsofwar.avatar.bending.bending.air.tickhandlers;

import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class SmashGroundHandler extends TickHandler {
    public SmashGroundHandler(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        return ctx.getBenderEntity().onGround() || ctx.getData().getTickHandlerDuration(this) >= 60;
    }
}
