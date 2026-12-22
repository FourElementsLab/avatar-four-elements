package com.crowsofwar.avatar.bending.bending.water.statctrls.waterarc;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlShieldWater extends StatusControl {
    public StatCtrlShieldWater() {
        super(32, "CONTROL_SHIFT", CrosshairPosition.BELOW_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        return true;
    }
}
