package com.crowsofwar.avatar.bending.bending.water.statctrls.flowcontrol;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlPushShield extends StatusControl {
    private final boolean push;

    public StatCtrlPushShield(boolean push) {
        super(20, push ? "CONTROL_LEFT_CLICK_DOWN" : "CONTROL_LEFT_CLICK_UP", CrosshairPosition.LEFT_OF_CROSSHAIR);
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
