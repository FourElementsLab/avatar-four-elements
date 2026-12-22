package com.crowsofwar.avatar.bending.bending.earth.statctrls;

import com.crowsofwar.avatar.bending.bending.earth.Earthbending;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityWallSegment;
import com.crowsofwar.avatar.entity.data.WallBehavior;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class StatCtrlPushWall extends StatusControl {
    public StatCtrlPushWall() {
        super(23, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        BendingData data = ctx.getData();
        if (!data.hasBendingId(Earthbending.ID)) {
            return true;
        }
        EntityWallSegment sample = AvatarEntity.lookupOwnedEntity(level, EntityWallSegment.class, entity);
        if (sample != null
                && (sample.getBehavior() instanceof WallBehavior.Waiting
                || sample.getBehavior() instanceof WallBehavior.Rising)) {
            List<EntityWallSegment> segments = level.getEntitiesOfClass(
                    EntityWallSegment.class,
                    entity.getBoundingBox().inflate(64.0),
                    seg -> seg != null && seg.getOwner() == entity
            );
            for (EntityWallSegment seg : segments) {
                if (seg.getBehavior() instanceof WallBehavior.Waiting
                        || seg.getBehavior() instanceof WallBehavior.Rising) {
                    seg.setBehavior(new WallBehavior.Push());
                }
            }
            entity.swing(InteractionHand.MAIN_HAND, true);
            level.playSound(null, entity.blockPosition(), SoundEvents.RAVAGER_STEP, SoundSource.PLAYERS, 1.15F, 0.78F);
            data.removeStatusControl(StatusControlController.PLACE_WALL);
            return true;
        }
        return false;
    }
}
