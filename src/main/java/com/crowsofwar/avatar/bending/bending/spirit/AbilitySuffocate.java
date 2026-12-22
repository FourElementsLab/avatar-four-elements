package com.crowsofwar.avatar.bending.bending.spirit;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.Raytrace;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * Suffocate: creates a vacuum sphere around the enemy's head, immobilizing them,
 * draining oxygen, and dealing periodic suffocation damage.
 */
public class AbilitySuffocate extends Ability {
    public AbilitySuffocate() {
        super(Spiritbending.ID, "suffocate");
        this.setBaseTier(4);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || entity == null) {
            return;
        }
        Entity targetEntity = Raytrace.getTargetEntity(entity, 12.0, e -> e instanceof LivingEntity && e != entity);
        if (!(targetEntity instanceof LivingEntity target)) {
            return;
        }
        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }

        int duration = this.getIntProperty(DURATION, ctx, 100);
        SuffocateHandler.startSuffocate(entity, target, duration);
        ctx.getData().addTickHandler(TickHandlerController.SUFFOCATE_HANDLER, ctx);
        level.playSound(null, target.blockPosition(), SoundEvents.PHANTOM_BITE, SoundSource.PLAYERS, 0.9F, 0.55F);
    }
}
