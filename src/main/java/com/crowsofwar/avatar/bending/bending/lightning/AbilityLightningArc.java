package com.crowsofwar.avatar.bending.bending.lightning;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;

public class AbilityLightningArc extends Ability {
    public AbilityLightningArc() {
        super(Lightningbending.ID, "lightning_arc");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        if (ctx.getData().hasTickHandler(TickHandlerController.LIGHTNING_CHARGE)) {
            return;
        }
        if (ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            ctx.getData().addTickHandler(TickHandlerController.LIGHTNING_CHARGE, ctx);
        }
    }
}
