package com.crowsofwar.avatar.bending.bending.air.statctrls;

import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityCloudBall;
import com.crowsofwar.avatar.entity.data.CloudburstBehavior;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.world.entity.LivingEntity;

public class StatCtrlThrowCloudBall extends StatusControl {
    public StatCtrlThrowCloudBall() {
        super(16, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        EntityCloudBall ball = AvatarEntity.lookupOwnedEntity(ctx.getWorld(), EntityCloudBall.class, entity);
        if (ball != null) {
            ball.setCloudburstBehavior(new CloudburstBehavior.Thrown());
            ball.setVelocity(entity.getLookAngle().scale(1.3));
        }
        return true;
    }
}
