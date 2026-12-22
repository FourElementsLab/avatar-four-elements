package com.crowsofwar.avatar.bending.bending.water;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

public class AbilityWaterSkate extends Ability {
    public AbilityWaterSkate() {
        super(Waterbending.ID, "water_skate");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        BendingData data = ctx.getData();
        LivingEntity entity = ctx.getBenderEntity();

        // Clean toggle: pressing ability again turns Water Skate off
        if (data.hasTickHandler(TickHandlerController.WATER_SKATE)) {
            data.removeTickHandler(TickHandlerController.WATER_SKATE);
            data.removeStatusControl(StatusControlController.SKATING_START);
            data.removeStatusControl(StatusControlController.SKATING_JUMP);
            if (!ctx.getWorld().isClientSide) {
                ctx.getWorld().playSound(null, entity.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.55F, 1.25F);
            }
            return;
        }

        if (ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            data.addStatusControl(StatusControlController.SKATING_JUMP);
            data.addTickHandler(TickHandlerController.WATER_SKATE, ctx);
            if (!ctx.getWorld().isClientSide) {
                ctx.getWorld().playSound(null, entity.blockPosition(), SoundEvents.DOLPHIN_SWIM, SoundSource.PLAYERS, 0.85F, 1.2F);
            }
        }
    }
}
