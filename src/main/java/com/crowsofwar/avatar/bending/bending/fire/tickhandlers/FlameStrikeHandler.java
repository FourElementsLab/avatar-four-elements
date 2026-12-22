package com.crowsofwar.avatar.bending.bending.fire.tickhandlers;

import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class FlameStrikeHandler extends TickHandler {
    public FlameStrikeHandler(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        return ctx.getData().getTickHandlerDuration(this) >= 40;
    }
}
