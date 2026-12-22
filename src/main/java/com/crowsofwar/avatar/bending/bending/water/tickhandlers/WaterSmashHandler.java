package com.crowsofwar.avatar.bending.bending.water.tickhandlers;

import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class WaterSmashHandler extends TickHandler {
    public WaterSmashHandler(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        return ctx.getBenderEntity().onGround() || ctx.getData().getTickHandlerDuration(this) >= 60;
    }
}
