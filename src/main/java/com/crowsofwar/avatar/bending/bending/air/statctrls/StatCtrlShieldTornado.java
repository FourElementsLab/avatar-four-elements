package com.crowsofwar.avatar.bending.bending.air.statctrls;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlShieldTornado extends StatusControl {
    public StatCtrlShieldTornado() {
        super(8, "CONTROL_SHIFT", CrosshairPosition.BELOW_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        return true;
    }
}
