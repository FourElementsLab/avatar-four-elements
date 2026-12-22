package com.crowsofwar.avatar.bending.bending.water.statctrls.waterskate;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlSkateStart extends StatusControl {
    public StatCtrlSkateStart() {
        super(8, "CONTROL_SHIFT", CrosshairPosition.BELOW_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        ctx.getData().addStatusControl(StatusControlController.SKATING_JUMP);
        return true;
    }
}
