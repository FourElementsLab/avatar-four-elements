package com.crowsofwar.avatar.bending.bending.fire.statctrls;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlSetFlamethrowing extends StatusControl {
    private final boolean setting;

    public StatCtrlSetFlamethrowing(boolean setting) {
        super(setting ? 4 : 5, setting ? "CONTROL_RIGHT_CLICK_DOWN" : "CONTROL_RIGHT_CLICK_UP", CrosshairPosition.RIGHT_OF_CROSSHAIR);
        this.setting = setting;
    }

    @Override
    public boolean execute(BendingContext ctx) {
        if (this.setting) {
            ctx.getData().addTickHandler(TickHandlerController.FLAMETHROWER, ctx);
            ctx.getData().addStatusControl(StatusControlController.STOP_FLAMETHROW);
        } else {
            ctx.getData().removeTickHandler(TickHandlerController.FLAMETHROWER, ctx);
        }
        return true;
    }
}
