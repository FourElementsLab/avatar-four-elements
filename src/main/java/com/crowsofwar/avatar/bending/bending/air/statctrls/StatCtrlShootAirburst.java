package com.crowsofwar.avatar.bending.bending.air.statctrls;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlShootAirburst extends StatusControl {
    public StatCtrlShootAirburst() {
        super(16, "CONTROL_LEFT_CLICK_DOWN", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        ctx.getData().addTickHandler(TickHandlerController.SHOOT_AIRBURST, ctx);
        return true;
    }
}
