package com.crowsofwar.avatar.bending.bending.blood;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlBloodPuppetThrow extends StatusControl {
    public StatCtrlBloodPuppetThrow() {
        super(11, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        return BloodPuppetHandler.throwHeldTarget(ctx.getBenderEntity(), ctx.getData());
    }
}
