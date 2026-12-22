package com.crowsofwar.avatar.bending.bending.air.statctrls;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlSetAirburstCharging extends StatusControl {
    private final boolean setting;

    public StatCtrlSetAirburstCharging(boolean setting) {
        super(setting ? 11 : 12, setting ? "CONTROL_RIGHT_CLICK_DOWN" : "CONTROL_RIGHT_CLICK_UP", CrosshairPosition.RIGHT_OF_CROSSHAIR);
        this.setting = setting;
    }

    @Override
    public boolean execute(BendingContext ctx) {
        if (this.setting) {
            ctx.getData().addTickHandler(TickHandlerController.AIRBURST_CHARGE_HANDLER, ctx);
            ctx.getData().addStatusControl(StatusControlController.RELEASE_AIR_BURST);
        } else {
            ctx.getData().removeTickHandler(TickHandlerController.AIRBURST_CHARGE_HANDLER, ctx);
            ctx.getData().addStatusControl(StatusControlController.SHOOT_AIR_BURST);
        }
        return true;
    }
}
