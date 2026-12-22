package com.crowsofwar.avatar.bending.bending.earth;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.Bender;
import net.minecraft.world.entity.Mob;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;

public class AbilityEarthspikes extends Ability {
    public static final String TRACE_SPIKES = "traceSpikes";
    public static final String SPREAD_CIRCULAR = "spreadCircular";

    public AbilityEarthspikes() {
        super(Earthbending.ID, "earth_spikes");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        AbilityData abilityData = ctx.getAbilityData();
        Bender bender = ctx.getBender();
        BendingData data = ctx.getData();
        if (bender.consumeChi(this.getChiCost(ctx) / 4.0F)) {
            data.addStatusControl(StatusControlController.CHARGE_EARTH_SPIKE);
        }
        abilityData.setRegenBurnout(false);
    }

    @Override
    public int getCooldown(AbilityContext ctx) {
        return 0;
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiEarthspikes(this, entity, bender);
    }
}
