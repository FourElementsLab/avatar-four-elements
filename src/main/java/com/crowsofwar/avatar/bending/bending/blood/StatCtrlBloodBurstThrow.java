package com.crowsofwar.avatar.bending.bending.blood;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlBloodBurstThrow extends StatusControl {
    public StatCtrlBloodBurstThrow() {
        super(11, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        return BloodBurstHandler.throwAllTargets(ctx.getBenderEntity(), ctx.getData());
    }
}
