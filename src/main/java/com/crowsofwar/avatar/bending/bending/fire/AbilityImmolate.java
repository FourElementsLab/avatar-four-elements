package com.crowsofwar.avatar.bending.bending.fire;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.fire.powermods.ImmolatePowerModifier;
import com.crowsofwar.avatar.util.data.PowerRatingManager;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public class AbilityImmolate extends Ability {
    public AbilityImmolate() {
        super(Firebending.ID, "immolate");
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
        entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, duration, 0));
        entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration, 1));
        PowerRatingManager pr = ctx.getData().getPowerRatingManager(Firebending.ID);
        if (pr != null) {
            ImmolatePowerModifier mod = new ImmolatePowerModifier();
            mod.setTicks(duration);
            pr.addModifier(mod, ctx);
        }
        ctx.getData().addTickHandler(TickHandlerController.IMMOLATE_HANDLER, ctx);
    }
}
