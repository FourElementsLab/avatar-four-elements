package com.crowsofwar.avatar.bending.bending.air;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.Mob;

public class AbilityAirBurst extends Ability {
    public AbilityAirBurst() {
        super(Airbending.ID, "air_burst");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        if (ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            ctx.getData().addStatusControl(StatusControlController.CHARGE_AIR_BURST);
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiAirBurst(this, entity, bender);
    }
}
