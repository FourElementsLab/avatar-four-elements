package com.crowsofwar.avatar.bending.bending.water.statctrls.flowcontrol;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlPushRing extends StatusControl {
    private final boolean push;

    public StatCtrlPushRing(boolean push) {
        super(20, push ? "CONTROL_RIGHT_CLICK_DOWN" : "CONTROL_RIGHT_CLICK_UP", CrosshairPosition.RIGHT_OF_CROSSHAIR);
        this.push = push;
    }

    public boolean isPush() {
        return this.push;
    }

    @Override
    public boolean execute(BendingContext ctx) {
        return true;
    }
}
