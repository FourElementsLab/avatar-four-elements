package com.crowsofwar.avatar.bending.bending.fire.powermods;

import com.crowsofwar.avatar.util.data.PowerRatingModifier;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class FireRedirectPowerModifier extends PowerRatingModifier {
    @Override
    public double get(BendingContext ctx) {
        return 15.0;
    }
}
