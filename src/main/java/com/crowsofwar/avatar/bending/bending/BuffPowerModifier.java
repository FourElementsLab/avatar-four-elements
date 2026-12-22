package com.crowsofwar.avatar.bending.bending;

import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.PowerRatingModifier;
import com.crowsofwar.avatar.util.data.Vision;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import org.jetbrains.annotations.Nullable;

public abstract class BuffPowerModifier extends PowerRatingModifier {
    protected abstract Vision[] getVisions();

    protected abstract String getAbilityName();

    @Nullable
    private Vision selectVision(BendingContext ctx) {
        Vision[] visions = this.getVisions();
        if (visions == null || visions.length < 3) {
            return null;
        }
        AbilityData abilityData = ctx.getData().getAbilityData(this.getAbilityName());
        return switch (abilityData.getLevel()) {
            case -1, 0, 1 -> visions[0];
            case 2 -> visions[1] != null ? visions[1] : visions[0];
            default -> visions[2] != null ? visions[2] : visions[0];
        };
    }

    @Override
    public boolean onUpdate(BendingContext ctx) {
        if (ctx.getData().getVision() == null) {
            Vision target = this.selectVision(ctx);
            if (target != null) {
                ctx.getData().setVision(target);
            }
        }
        return super.onUpdate(ctx);
    }

    @Override
    public void onRemoval(BendingContext ctx) {
        Vision[] visions = this.getVisions();
        Vision current = ctx.getData().getVision();
        if (current != null && visions != null) {
            for (Vision v : visions) {
                if (current == v) {
                    ctx.getData().setVision(null);
                    break;
                }
            }
        }
        super.onRemoval(ctx);
    }
}
