package com.crowsofwar.avatar.bending.bending.air.statctrls;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlSummonTornado extends StatusControl {
    public StatCtrlSummonTornado() {
        super(10, "CONTROL_RIGHT_CLICK", CrosshairPosition.ABOVE_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        return true;
    }
}
