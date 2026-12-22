package com.crowsofwar.avatar.bending.bending.lightning;

import com.crowsofwar.avatar.util.RedirectCancelHandler;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

public class StatCtrlLightningDeflect extends StatusControl {
    public StatCtrlLightningDeflect() {
        super(14, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        LivingEntity bender = ctx.getBenderEntity();
        if (bender != null && bender.isShiftKeyDown()) {
            RedirectCancelHandler.cancelAllRedirects(bender, ctx.getData(), true);
            return true;
        }
        if (bender != null && LightningDeflectHandler.deflectNearbyLightning(bender, 10.5)) {
            bender.level().playSound(null, bender.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.0F, 1.25F);
            ctx.getData().removeStatusControl(StatusControlController.CANCEL_REDIRECT);
            return true;
        }
        return false;
    }
}
