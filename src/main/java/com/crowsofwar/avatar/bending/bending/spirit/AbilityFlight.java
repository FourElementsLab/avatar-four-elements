package com.crowsofwar.avatar.bending.bending.spirit;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

public class AbilityFlight extends Ability {
    public AbilityFlight() {
        super(Spiritbending.ID, "flight");
        this.setBaseTier(4);
        this.setBuff(true);
    }

    @Override
    public void execute(AbilityContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        if (entity == null || entity.level().isClientSide) {
            return;
        }
        if (ctx.getData().hasTickHandler(TickHandlerController.FLIGHT_HANDLER)) {
            FlightHandler.stopFlight(entity, ctx.getData());
            return;
        }
        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        FlightHandler.startFlight(entity);
        ctx.getData().addTickHandler(TickHandlerController.FLIGHT_HANDLER, ctx);
        ctx.getData().addTickHandler(TickHandlerController.SLIPSTREAM_WALK_HANDLER, ctx);

        if (entity.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(AvatarParticles.AIR.get(), entity.getX(), entity.getY() + 0.5, entity.getZ(), 18, 0.5, 0.3, 0.5, 0.08);
            serverLevel.sendParticles(ParticleTypes.CLOUD, entity.getX(), entity.getY() + 0.2, entity.getZ(), 12, 0.45, 0.15, 0.45, 0.05);
        }
        entity.level().playSound(null, entity.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 1.0F, 1.25F);
    }
}
