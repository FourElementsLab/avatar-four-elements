package com.crowsofwar.avatar.bending.bending.water.statctrls.waterblast;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

public class StatCtrlChargeWaterBlast extends StatusControl {
    private final boolean charge;

    public StatCtrlChargeWaterBlast(boolean charge) {
        super(charge ? 26 : 25, charge ? "CONTROL_RIGHT_CLICK_DOWN" : "CONTROL_RIGHT_CLICK_UP", CrosshairPosition.RIGHT_OF_CROSSHAIR);
        this.charge = charge;
    }

    @Override
    public boolean execute(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        if (this.charge) {
            ctx.getData().addTickHandler(TickHandlerController.WATER_CHARGE, ctx);
            ctx.getData().addStatusControl(StatusControlController.RELEASE_WATER);
            if (entity != null && !entity.level().isClientSide) {
                entity.level().playSound(null, entity.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 0.8F, 1.1F);
            }
        } else {
            ctx.getData().removeTickHandler(TickHandlerController.WATER_CHARGE, ctx);
            ctx.getData().addTickHandler(TickHandlerController.WATER_BURST, ctx);
        }
        return true;
    }
}
