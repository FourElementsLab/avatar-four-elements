package com.crowsofwar.avatar.bending.bending.water;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.water.tickhandlers.CleansePowerModifier;
import com.crowsofwar.avatar.util.data.PowerRatingManager;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public class AbilityCleanse extends Ability {
    public AbilityCleanse() {
        super(Waterbending.ID, "cleanse");
        this.setBaseTier(3);
        this.setBuff(true);
    }

    @Override
    public void execute(AbilityContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        if (entity.level().isClientSide || !ctx.consumeWater(1) || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        int duration = this.getIntProperty(DURATION, ctx, 200);
        entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, duration, 1));
        entity.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, duration, 0));
        PowerRatingManager pr = ctx.getData().getPowerRatingManager(Waterbending.ID);
        if (pr != null) {
            CleansePowerModifier mod = new CleansePowerModifier();
            mod.setTicks(duration);
            pr.addModifier(mod, ctx);
        }
    }
}
