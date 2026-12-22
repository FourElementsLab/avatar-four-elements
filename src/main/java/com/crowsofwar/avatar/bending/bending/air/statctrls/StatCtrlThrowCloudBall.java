package com.crowsofwar.avatar.bending.bending.air.statctrls;

import com.crowsofwar.avatar.entity.EntityCloudBall;
import com.crowsofwar.avatar.entity.data.CloudburstBehavior;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

public class StatCtrlThrowCloudBall extends StatusControl {
    public StatCtrlThrowCloudBall() {
        super(16, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        if (entity == null || ctx.getWorld() == null) {
            return true;
        }
        AABB box = entity.getBoundingBox().inflate(16.0);
        List<EntityCloudBall> balls = ctx.getWorld().getEntitiesOfClass(
                EntityCloudBall.class,
                box,
                b -> b.getOwner() == entity && b.getCloudburstBehavior() instanceof CloudburstBehavior.PlayerControlled
        );
        for (EntityCloudBall ball : balls) {
            ball.setCloudburstBehavior(new CloudburstBehavior.Thrown());
            ball.setVelocity(entity.getLookAngle().scale(1.45));
        }
        return true;
    }
}
