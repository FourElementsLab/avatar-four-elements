package com.crowsofwar.avatar.bending.bending.fire.statctrls;

import com.crowsofwar.avatar.bending.bending.fire.FireRedirectHandler;
import com.crowsofwar.avatar.util.RedirectCancelHandler;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlFireRedirect extends StatusControl {
    public StatCtrlFireRedirect() {
        super(10, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        if (ctx.getBenderEntity() != null && ctx.getBenderEntity().isShiftKeyDown()) {
            RedirectCancelHandler.cancelAllRedirects(ctx.getBenderEntity(), ctx.getData(), true);
            return true;
        }
        if (FireRedirectHandler.redirectNearbyFire(ctx.getBenderEntity(), 8.0)) {
            ctx.getData().removeStatusControl(StatusControlController.SPLIT_FIRE);
            ctx.getData().removeStatusControl(StatusControlController.CANCEL_REDIRECT);
            return true;
        }
        return false;
    }
}
