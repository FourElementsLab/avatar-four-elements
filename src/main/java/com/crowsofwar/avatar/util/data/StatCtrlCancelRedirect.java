package com.crowsofwar.avatar.util.data;

import com.crowsofwar.avatar.util.RedirectCancelHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

/**
 * Universal Shift-cancel StatusControl paired with Fire, Earth, Lightning, and Sand redirect controls
 * so players can immediately dismiss an active redirect stance without getting stuck.
 */
public class StatCtrlCancelRedirect extends StatusControl {
    public StatCtrlCancelRedirect() {
        super(0, "CONTROL_SHIFT", CrosshairPosition.BELOW_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        RedirectCancelHandler.cancelAllRedirects(ctx.getBenderEntity(), ctx.getData(), true);
        return true;
    }
}
