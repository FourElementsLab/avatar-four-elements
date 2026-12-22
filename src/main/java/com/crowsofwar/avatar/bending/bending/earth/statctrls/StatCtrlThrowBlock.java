package com.crowsofwar.avatar.bending.bending.earth.statctrls;

import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityFloatingBlock;
import com.crowsofwar.avatar.entity.data.FloatingBlockBehavior;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class StatCtrlThrowBlock extends StatusControl {
    public StatCtrlThrowBlock() {
        super(2, "CONTROL_LEFT_CLICK_DOWN", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        EntityFloatingBlock fb = AvatarEntity.lookupControlledEntity(level, EntityFloatingBlock.class, entity);
        if (fb != null) {
            fb.setFloatingBehavior(new FloatingBlockBehavior.Thrown());
            fb.setVelocity(entity.getLookAngle().scale(1.5));
            level.playSound(null, fb.blockPosition(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 0.8F, 1.1F);

            List<EntityFloatingBlock> remaining = level.getEntitiesOfClass(
                    EntityFloatingBlock.class,
                    entity.getBoundingBox().inflate(32.0),
                    b -> b != fb && b.getController() == entity
            );
            if (remaining.isEmpty()) {
                ctx.getData().removeStatusControl(StatusControlController.PLACE_BLOCK);
                return true;
            }
            return false;
        }
        ctx.getData().removeStatusControl(StatusControlController.PLACE_BLOCK);
        return true;
    }
}
