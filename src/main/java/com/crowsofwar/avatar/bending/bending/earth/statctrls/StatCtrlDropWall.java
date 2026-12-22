package com.crowsofwar.avatar.bending.bending.earth.statctrls;

import com.crowsofwar.avatar.bending.bending.earth.Earthbending;
import com.crowsofwar.avatar.entity.EntityWallSegment;
import com.crowsofwar.avatar.entity.data.WallBehavior;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class StatCtrlDropWall extends StatusControl {
    public StatCtrlDropWall() {
        super(2, "CONTROL_MIDDLE_CLICK_DOWN", CrosshairPosition.BELOW_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        BendingData data = ctx.getData();
        if (!data.hasBendingId(Earthbending.ID)) {
            return true;
        }
        List<EntityWallSegment> segments = level.getEntitiesOfClass(
                EntityWallSegment.class,
                entity.getBoundingBox().inflate(64.0),
                seg -> seg != null && seg.getOwner() == entity
        );
        for (EntityWallSegment seg : segments) {
            seg.setBehavior(new WallBehavior.Drop());
        }
        data.removeStatusControl(StatusControlController.PLACE_WALL);
        data.removeStatusControl(StatusControlController.SHOOT_WALL);
        data.removeStatusControl(StatusControlController.PUSH_WALL);
        data.removeStatusControl(StatusControlController.PULL_WALL);
        return true;
    }
}
