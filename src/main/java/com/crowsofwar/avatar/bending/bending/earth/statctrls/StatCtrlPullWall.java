package com.crowsofwar.avatar.bending.bending.earth.statctrls;

import com.crowsofwar.avatar.bending.bending.earth.Earthbending;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityWallSegment;
import com.crowsofwar.avatar.entity.data.WallBehavior;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class StatCtrlPullWall extends StatusControl {
    public StatCtrlPullWall() {
        super(24, "CONTROL_LEFT_CLICK_DOWN", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        BendingData data = ctx.getData();
        if (!data.hasBendingId(Earthbending.ID)) {
            return true;
        }
        AbilityData abilityData = data.getAbilityData("wall");
        EntityWallSegment sample = AvatarEntity.lookupOwnedEntity(level, EntityWallSegment.class, entity);
        if (sample != null
                && sample.getBehavior() instanceof WallBehavior.Waiting
                && abilityData.getAbilityCooldown(entity) <= 0) {
            List<EntityWallSegment> segments = level.getEntitiesOfClass(
                    EntityWallSegment.class,
                    entity.getBoundingBox().inflate(64.0),
                    seg -> seg != null && seg.getOwner() == entity
            );
            for (EntityWallSegment seg : segments) {
                if (seg.getBehavior() instanceof WallBehavior.Waiting) {
                    seg.setBehavior(new WallBehavior.Pull());
                }
            }
            return true;
        }
        return false;
    }
}
