package com.crowsofwar.avatar.bending.bending.water.statctrls;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlModifyWater extends StatusControl {
    public StatCtrlModifyWater() {
        super(3, "CONTROL_MIDDLE_CLICK", CrosshairPosition.ABOVE_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        return true;
    }
}
