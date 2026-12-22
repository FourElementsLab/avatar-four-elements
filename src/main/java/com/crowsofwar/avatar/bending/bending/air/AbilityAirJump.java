package com.crowsofwar.avatar.bending.bending.air;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.bending.bending.air.statctrls.StatCtrlAirJump;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public class AbilityAirJump extends Ability {
    public AbilityAirJump() {
        super(Airbending.ID, "air_jump");
        this.setBaseTier(1);
    }

    @Override
    public void execute(AbilityContext ctx) {
        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        LivingEntity entity = ctx.getBenderEntity();
        StatCtrlAirJump.armFreshJump(entity, ctx.getAbilityData());
        ctx.getData().addStatusControl(StatusControlController.AIR_JUMP);

        // If already airborne, trigger the air leap immediately so mid-air casting feels instant!
        if (entity != null && !entity.onGround()) {
            boolean consumed = StatusControlController.AIR_JUMP.execute(ctx);
            if (consumed) {
                ctx.getData().removeStatusControl(StatusControlController.AIR_JUMP);
            }
            return;
        }

        // Crisp audio & swirling wind-ring cue on the ground so the player feels it's primed
        if (entity != null && entity.level() instanceof ServerLevel sl) {
            for (int i = 0; i < 12; i++) {
                double ang = (i / 12.0) * Math.PI * 2.0;
                sl.sendParticles(AvatarParticles.AIR.get(),
                        entity.getX() + Math.cos(ang) * 0.85,
                        entity.getY() + 0.15,
                        entity.getZ() + Math.sin(ang) * 0.85,
                        1, 0.04, 0.04, 0.04, 0.02);
            }
            sl.playSound(null, entity.blockPosition(), SoundEvents.WIND_CHARGE_THROW, SoundSource.PLAYERS, 0.50F, 1.45F);
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiAirJump(this, entity, bender);
    }
}
