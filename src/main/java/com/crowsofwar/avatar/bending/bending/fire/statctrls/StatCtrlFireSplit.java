package com.crowsofwar.avatar.bending.bending.fire.statctrls;

import com.crowsofwar.avatar.bending.bending.fire.FireRedirectHandler;
import com.crowsofwar.avatar.util.RedirectCancelHandler;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class StatCtrlFireSplit extends StatusControl {
    public StatCtrlFireSplit() {
        super(18, "CONTROL_RIGHT_CLICK", CrosshairPosition.RIGHT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        if (ctx.getBenderEntity() != null && ctx.getBenderEntity().isShiftKeyDown()) {
            RedirectCancelHandler.cancelAllRedirects(ctx.getBenderEntity(), ctx.getData(), true);
            return true;
        }
        if (FireRedirectHandler.redirectNearbyFire(ctx.getBenderEntity(), 8.0)) {
            ctx.getData().removeStatusControl(StatusControlController.REDIRECT_FIRE);
            ctx.getData().removeStatusControl(StatusControlController.CANCEL_REDIRECT);
            return true;
        }
        return false;
    }
}
