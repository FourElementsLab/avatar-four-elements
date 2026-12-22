package com.crowsofwar.avatar.bending.bending.earth.statctrls;

import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityFloatingBlock;
import com.crowsofwar.avatar.entity.data.FloatingBlockBehavior;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class StatCtrlPlaceBlock extends StatusControl {
    public StatCtrlPlaceBlock() {
        super(1, "CONTROL_RIGHT_CLICK_DOWN", CrosshairPosition.RIGHT_OF_CROSSHAIR);
        this.requireRaytrace(8, false);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        EntityFloatingBlock fb = AvatarEntity.lookupControlledEntity(level, EntityFloatingBlock.class, entity);
        BlockPos pos = ctx.getLookPosI();
        if (fb != null && pos != null && ctx.getLookSide() != null) {
            fb.setFloatingBehavior(new FloatingBlockBehavior.Place(pos.relative(ctx.getLookSide())));
            List<EntityFloatingBlock> remaining = level.getEntitiesOfClass(
                    EntityFloatingBlock.class,
                    entity.getBoundingBox().inflate(32.0),
                    b -> b != fb && b.getController() == entity
            );
            if (remaining.isEmpty()) {
                ctx.getData().removeStatusControl(StatusControlController.THROW_BLOCK);
                return true;
            }
            return false;
        }
        if (fb == null) {
            ctx.getData().removeStatusControl(StatusControlController.THROW_BLOCK);
            return true;
        }
        return false;
    }
}
