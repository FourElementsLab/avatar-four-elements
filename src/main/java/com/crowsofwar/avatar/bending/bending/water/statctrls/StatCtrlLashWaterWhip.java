package com.crowsofwar.avatar.bending.bending.water.statctrls;

import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityWaterWhip;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * Left-click control while holding an active Water Whip:
 * LMB = wide alternating cleave, Shift+LMB = focused forward pull lash.
 * Stays active until all charges are spent or the whip is dismissed.
 */
public class StatCtrlLashWaterWhip extends StatusControl {
    public StatCtrlLashWaterWhip() {
        super(3, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        LivingEntity owner = ctx.getBenderEntity();
        Level level = ctx.getWorld();
        if (owner == null || level == null) {
            return true;
        }
        EntityWaterWhip whip = AvatarEntity.lookupOwnedEntity(level, EntityWaterWhip.class, owner);
        if (whip == null || !whip.isAlive()) {
            return true;
        }
        // Ignore clicks while a swing is still in progress (prevents overlapping lashes or wasted charges)
        if (whip.isSwinging()) {
            return false;
        }
        boolean pullMode = owner.isShiftKeyDown() || owner.isCrouching();
        boolean depleted = whip.triggerLash(pullMode);
        return depleted;
    }
}
