package com.crowsofwar.avatar.bending.bending.water.statctrls.flowcontrol;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlResetBubble extends StatusControl {
    public StatCtrlResetBubble(String control, CrosshairPosition position) {
        super(position == CrosshairPosition.RIGHT_OF_CROSSHAIR ? 36 : 19, control, position);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        return true;
    }
}
