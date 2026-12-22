package com.crowsofwar.avatar.bending.bending.earth;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.RedirectCancelHandler;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;

public class AbilityEarthRedirect extends Ability {
    public AbilityEarthRedirect() {
        super(Earthbending.ID, "earth_redirect");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        if (ctx.getData().hasStatusControl(StatusControlController.EARTH_REDIRECT)) {
            RedirectCancelHandler.cancelAllRedirects(ctx.getBenderEntity(), ctx.getData(), true);
            return;
        }
        if (ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            ctx.getData().addStatusControl(StatusControlController.EARTH_REDIRECT);
            ctx.getData().addStatusControl(StatusControlController.CANCEL_REDIRECT);
        }
    }
}
