package com.crowsofwar.avatar.bending.bending.earth.powermods;

import com.crowsofwar.avatar.bending.bending.BuffPowerModifier;
import com.crowsofwar.avatar.util.data.Vision;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class RestorePowerModifier extends BuffPowerModifier {
    @Override
    protected Vision[] getVisions() {
        return new Vision[]{Vision.RESTORE_WEAK, Vision.RESTORE_MEDIUM, Vision.RESTORE_POWERFUL};
    }

    @Override
    protected String getAbilityName() {
        return "restore";
    }

    @Override
    public double get(BendingContext ctx) {
        return 25.0;
    }
}
