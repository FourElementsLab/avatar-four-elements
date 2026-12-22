package com.crowsofwar.avatar.bending.bending.fire;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.RedirectCancelHandler;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;

public class AbilityFireRedirect extends Ability {
    public AbilityFireRedirect() {
        super(Firebending.ID, "fire_redirect");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        if (ctx.getData().hasStatusControl(StatusControlController.REDIRECT_FIRE)
                || ctx.getData().hasStatusControl(StatusControlController.SPLIT_FIRE)) {
            RedirectCancelHandler.cancelAllRedirects(ctx.getBenderEntity(), ctx.getData(), true);
            return;
        }
        if (ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            ctx.getData().addStatusControl(StatusControlController.REDIRECT_FIRE);
            ctx.getData().addStatusControl(StatusControlController.SPLIT_FIRE);
            ctx.getData().addStatusControl(StatusControlController.CANCEL_REDIRECT);
        }
    }
}
