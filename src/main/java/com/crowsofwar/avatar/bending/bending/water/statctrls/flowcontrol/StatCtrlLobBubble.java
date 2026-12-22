package com.crowsofwar.avatar.bending.bending.water.statctrls.flowcontrol;

import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityWaterBubble;
import com.crowsofwar.avatar.entity.data.WaterBubbleBehavior;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.world.entity.LivingEntity;

public class StatCtrlLobBubble extends StatusControl {
    public StatCtrlLobBubble() {
        super(7, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        EntityWaterBubble bubble = AvatarEntity.lookupOwnedEntity(ctx.getWorld(), EntityWaterBubble.class, entity);
        if (bubble != null) {
            bubble.setBehavior(new WaterBubbleBehavior.Thrown());
            bubble.setVelocity(entity.getLookAngle().scale(1.2));
        }
        return true;
    }
}
