package com.crowsofwar.avatar.bending.bending.fire;

import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class FireStatusControlHandler extends TickHandler {
    public FireStatusControlHandler(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        return ctx.getData().getTickHandlerDuration(this) >= 100;
    }
}
