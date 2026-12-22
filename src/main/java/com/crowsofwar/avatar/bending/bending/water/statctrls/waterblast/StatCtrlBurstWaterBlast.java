package com.crowsofwar.avatar.bending.bending.water.statctrls.waterblast;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlBurstWaterBlast extends StatusControl {
    public StatCtrlBurstWaterBlast() {
        super(26, "CONTROL_LEFT_CLICK_DOWN", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        ctx.getData().addTickHandler(TickHandlerController.WATER_BURST, ctx);
        return true;
    }
}
