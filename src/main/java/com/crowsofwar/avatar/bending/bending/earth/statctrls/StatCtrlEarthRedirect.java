package com.crowsofwar.avatar.bending.bending.earth.statctrls;

import com.crowsofwar.avatar.bending.bending.earth.EarthRedirectHandler;
import com.crowsofwar.avatar.util.RedirectCancelHandler;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlEarthRedirect extends StatusControl {
    public StatCtrlEarthRedirect() {
        super(2, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        if (ctx.getBenderEntity() != null && ctx.getBenderEntity().isShiftKeyDown()) {
            RedirectCancelHandler.cancelAllRedirects(ctx.getBenderEntity(), ctx.getData(), true);
            return true;
        }
        if (EarthRedirectHandler.redirectNearbyEarth(ctx.getBenderEntity(), 8.0)) {
            ctx.getData().removeStatusControl(StatusControlController.CANCEL_REDIRECT);
            return true;
        }
        return false;
    }
}
