package com.crowsofwar.avatar.bending.bending.fire;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public class AbilityFlameGlide extends Ability {
    public AbilityFlameGlide() {
        super(Firebending.ID, "flame_glide");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        if (ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            ctx.getData().addStatusControl(StatusControlController.FIRE_JUMP);
            ctx.getData().addTickHandler(TickHandlerController.FLAME_GLIDE_HANDLER, ctx);
            LivingEntity entity = ctx.getBenderEntity();
            if (entity != null && entity.level() instanceof ServerLevel serverLevel) {
                FireKarmaHandler.spawnFireJumpBurst(serverLevel, entity, true);
            }
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiFlameGlide(this, entity, bender);
    }
}
