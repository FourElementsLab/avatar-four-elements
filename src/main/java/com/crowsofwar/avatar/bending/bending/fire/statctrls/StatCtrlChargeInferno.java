package com.crowsofwar.avatar.bending.bending.fire.statctrls;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlChargeInferno extends StatusControl {
    public StatCtrlChargeInferno() {
        super(10, "CONTROL_RIGHT_CLICK_DOWN", CrosshairPosition.RIGHT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        return true;
    }
}
