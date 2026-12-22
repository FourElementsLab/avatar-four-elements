package com.crowsofwar.avatar.bending.bending.spirit;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public class FlightHandler extends TickHandler {
    private static final Set<UUID> ACTIVE_FLIERS = ConcurrentHashMap.newKeySet();

    public FlightHandler(int id) {
        super(id);
    }

    public static void startFlight(LivingEntity entity) {
        ACTIVE_FLIERS.add(entity.getUUID());
        entity.fallDistance = 0.0F;
        if (entity instanceof ServerPlayer player) {
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
            player.getAbilities().setFlyingSpeed(0.075F);
            player.onUpdateAbilities();
        }
        Vec3 cur = entity.getDeltaMovement();
        entity.setDeltaMovement(cur.x, Math.max(cur.y, 0.45), cur.z);
        entity.hurtMarked = true;
    }

    public static void stopFlight(LivingEntity entity, BendingData data) {
        ACTIVE_FLIERS.remove(entity.getUUID());
        entity.fallDistance = 0.0F;
        if (entity instanceof ServerPlayer player) {
            boolean keepMayFly = player.isCreative() || player.isSpectator();
            player.getAbilities().mayfly = keepMayFly;
            if (!keepMayFly) {
                player.getAbilities().flying = false;
            }
            player.getAbilities().setFlyingSpeed(0.05F);
            player.onUpdateAbilities();
        }
        if (data != null) {
            data.removeTickHandler(TickHandlerController.FLIGHT_HANDLER);
        }
        entity.level().playSound(null, entity.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.5F, 1.4F);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        if (entity == null || !entity.isAlive()) {
            return true;
        }
        entity.fallDistance = 0.0F;
        boolean free = entity instanceof ServerPlayer sp && sp.isCreative();
        if (!free && !ctx.getBender().consumeChi(0.08F)) {
            stopFlight(entity, null);
            return true;
        }

        if (entity instanceof ServerPlayer player) {
            if (!player.getAbilities().mayfly) {
                player.getAbilities().mayfly = true;
                player.onUpdateAbilities();
            }
            if (player.onGround() && ctx.getData().getTickHandlerDuration(this) > 15 && player.isShiftKeyDown()) {
                stopFlight(entity, null);
                return true;
            }
        } else {
            Vec3 look = entity.getLookAngle().scale(0.45);
            entity.setDeltaMovement(look.x, look.y + 0.04, look.z);
            entity.hurtMarked = true;
        }

        int dur = ctx.getData().getTickHandlerDuration(this);
        if (dur % 3 == 0 && entity.level() instanceof ServerLevel serverLevel) {
            double angle = dur * 0.45;
            double ox = Math.cos(angle) * 0.55;
            double oz = Math.sin(angle) * 0.55;
            serverLevel.sendParticles(AvatarParticles.AIR.get(), entity.getX() + ox, entity.getY() + 0.15, entity.getZ() + oz, 2, 0.1, 0.05, 0.1, 0.02);
            if (dur % 6 == 0) {
                serverLevel.sendParticles(ParticleTypes.CLOUD, entity.getX(), entity.getY() + 0.05, entity.getZ(), 1, 0.25, 0.05, 0.25, 0.01);
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ACTIVE_FLIERS.remove(player.getUUID())) {
            boolean keepMayFly = player.isCreative() || player.isSpectator();
            player.getAbilities().mayfly = keepMayFly;
            if (!keepMayFly) {
                player.getAbilities().flying = false;
            }
            player.getAbilities().setFlyingSpeed(0.05F);
            player.onUpdateAbilities();
        }
    }
}
