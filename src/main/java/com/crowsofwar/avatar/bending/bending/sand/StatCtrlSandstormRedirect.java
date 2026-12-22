package com.crowsofwar.avatar.bending.bending.sand;

import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntitySandstorm;
import com.crowsofwar.avatar.util.RedirectCancelHandler;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class StatCtrlSandstormRedirect extends StatusControl {
    public StatCtrlSandstormRedirect() {
        super(17, "CONTROL_RIGHT_CLICK_DOWN", CrosshairPosition.RIGHT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        if (entity != null && entity.isShiftKeyDown()) {
            RedirectCancelHandler.cancelAllRedirects(entity, ctx.getData(), true);
            return true;
        }
        EntitySandstorm storm = AvatarEntity.lookupOwnedEntity(ctx.getWorld(), EntitySandstorm.class, entity);
        if (storm == null || !storm.isAlive()) {
            ctx.getData().removeStatusControl(StatusControlController.CANCEL_REDIRECT);
            return true; // Remove stale status control
        }
        Vec3 dir = new Vec3(entity.getLookAngle().x, 0.0, entity.getLookAngle().z);
        if (dir.lengthSqr() > 1.0E-4) {
            storm.getMovementHandler().setTargetVelocity(dir.normalize());
            entity.level().playSound(null, storm.blockPosition(), SoundEvents.SAND_STEP, SoundSource.PLAYERS, 0.8F, 0.9F);
        }
        return false;
    }
}
