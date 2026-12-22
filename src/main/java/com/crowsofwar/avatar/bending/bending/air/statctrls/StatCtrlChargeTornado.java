package com.crowsofwar.avatar.bending.bending.air.statctrls;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlChargeTornado extends StatusControl {
    public StatCtrlChargeTornado() {
        super(7, "CONTROL_RIGHT_CLICK_DOWN", CrosshairPosition.RIGHT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        return true;
    }
}
