package com.crowsofwar.avatar.bending.bending.air;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.air.powermods.SlipstreamPowerModifier;
import com.crowsofwar.avatar.util.data.PowerRatingManager;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public class AbilitySlipstream extends Ability {
    public AbilitySlipstream() {
        super(Airbending.ID, "slipstream");
        this.setBaseTier(3);
        this.setBuff(true);
    }

    @Override
    public void execute(AbilityContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        if (entity.level().isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        int duration = this.getIntProperty(DURATION, ctx, 200);
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 1));
        entity.addEffect(new MobEffectInstance(MobEffects.JUMP, duration, 1));
        PowerRatingManager pr = ctx.getData().getPowerRatingManager(Airbending.ID);
        if (pr != null) {
            SlipstreamPowerModifier mod = new SlipstreamPowerModifier();
            mod.setTicks(duration);
            pr.addModifier(mod, ctx);
        }
        ctx.getData().addTickHandler(TickHandlerController.SLIPSTREAM_WALK_HANDLER, ctx);
    }
}
