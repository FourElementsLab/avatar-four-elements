package com.crowsofwar.avatar.bending.bending.water.statctrls.waterarc;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlChargeWater extends StatusControl {
    public StatCtrlChargeWater() {
        super(26, "CONTROL_RIGHT_CLICK", CrosshairPosition.RIGHT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        return true;
    }
}
