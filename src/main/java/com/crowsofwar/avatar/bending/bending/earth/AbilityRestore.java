package com.crowsofwar.avatar.bending.bending.earth;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.earth.powermods.RestorePowerModifier;
import com.crowsofwar.avatar.util.data.PowerRatingManager;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public class AbilityRestore extends Ability {
    public AbilityRestore() {
        super(Earthbending.ID, "restore");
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
        entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, 1));
        entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, duration / 2, 0));
        PowerRatingManager pr = ctx.getData().getPowerRatingManager(Earthbending.ID);
        if (pr != null) {
            RestorePowerModifier mod = new RestorePowerModifier();
            mod.setTicks(duration);
            pr.addModifier(mod, ctx);
        }
        ctx.getData().addTickHandler(TickHandlerController.RESTORE_PARTICLE_SPAWNER, ctx);
    }
}
