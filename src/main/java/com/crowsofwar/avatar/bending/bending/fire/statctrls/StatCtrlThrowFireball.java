package com.crowsofwar.avatar.bending.bending.fire.statctrls;

import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityFireball;
import com.crowsofwar.avatar.entity.data.FireballBehavior;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

public class StatCtrlThrowFireball extends StatusControl {
    public StatCtrlThrowFireball() {
        super(10, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        EntityFireball fireball = AvatarEntity.lookupOwnedEntity(ctx.getWorld(), EntityFireball.class, entity);
        if (fireball != null) {
            fireball.setFireballBehavior(new FireballBehavior.Thrown());
            fireball.setVelocity(entity.getLookAngle().scale(1.4));
            entity.level().playSound(null, entity.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return true;
    }
}
