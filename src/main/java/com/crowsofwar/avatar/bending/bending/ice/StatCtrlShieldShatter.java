package com.crowsofwar.avatar.bending.bending.ice;

import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityIceShard;
import com.crowsofwar.avatar.entity.EntityIceShield;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class StatCtrlShieldShatter extends StatusControl {
    public StatCtrlShieldShatter() {
        super(13, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        EntityIceShield shield = AvatarEntity.lookupControlledEntity(level, EntityIceShield.class, entity);
        if (shield != null) {
            shield.discard();
            if (level != null && !level.isClientSide) {
                for (int i = 0; i < 6; i++) {
                    double angle = i * (Math.PI * 2.0 / 6.0);
                    EntityIceShard shard = AvatarEntities.ICE_SHARD.get().create(level);
                    if (shard != null) {
                        Vec3 dir = new Vec3(Math.cos(angle), 0.15, Math.sin(angle));
                        shard.setPos(entity.getX() + dir.x, entity.getY() + 1.0, entity.getZ() + dir.z);
                        shard.setOwner(entity);
                        shard.setVelocity(dir.scale(1.1));
                        shard.setDamage(3.0F);
                        level.addFreshEntity(shard);
                    }
                }
            }
        }
        return true;
    }
}
