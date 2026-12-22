package com.crowsofwar.avatar.bending.bending.spirit;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import com.crowsofwar.avatar.common.AvatarAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

public class AbilitySpiritProjection extends Ability {
    public AbilitySpiritProjection() {
        super(Spiritbending.ID, "spirit_projection");
        this.setBaseTier(4);
        this.setBuff(true);
    }

    @Override
    public void execute(AbilityContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        if (!(entity instanceof ServerPlayer player) || player.level().isClientSide) {
            return;
        }
        if (SpiritProjectionHandler.isProjecting(player)) {
            SpiritProjectionHandler.endProjection(player, ctx.getData());
            return;
        }
        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        int maxDuration = this.getIntProperty(DURATION, ctx, 400);
        SpiritProjectionHandler.startProjection(player, maxDuration);
        AvatarAdvancements.onSpiritProjectionCast(player);
        ctx.getData().addTickHandler(TickHandlerController.SPIRIT_PROJECTION_HANDLER, ctx);
    }
}
