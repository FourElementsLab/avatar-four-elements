package com.crowsofwar.avatar.bending.bending.fire.tickhandlers;

import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class FireSmashGroundHandlerBig extends TickHandler {
    public FireSmashGroundHandlerBig(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        return ctx.getBenderEntity().onGround() || ctx.getData().getTickHandlerDuration(this) >= 60;
    }
}
