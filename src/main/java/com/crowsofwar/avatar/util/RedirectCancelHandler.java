package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Unified redirect cancellation & anti-stick guard for Fire, Earth, Lightning, Sand, and Water redirects:
 * - Instant cancel on Shift (CANCEL_REDIRECT StatusControl) or re-casting the redirect ability.
 * - Automatic clean release if the player switches hotbar slots or after 12 seconds (240 ticks) of waiting.
 * - Plays a soft dissipate sound + cloud particles and notifies the Action Bar.
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class RedirectCancelHandler {
    private static final int MAX_REDIRECT_WAIT_TICKS = 240;

    private static final Map<UUID, Integer> ACTIVE_TICKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> LAST_SLOT = new ConcurrentHashMap<>();

    private RedirectCancelHandler() {
    }

    public static boolean hasAnyRedirectControl(BendingData data) {
        if (data == null) {
            return false;
        }
        return data.hasStatusControl(StatusControlController.REDIRECT_FIRE)
                || data.hasStatusControl(StatusControlController.SPLIT_FIRE)
                || data.hasStatusControl(StatusControlController.EARTH_REDIRECT)
                || data.hasStatusControl(StatusControlController.DEFLECT_LIGHTNING)
                || data.hasStatusControl(StatusControlController.SANDSTORM_REDIRECT);
    }

    public static boolean cancelAllRedirects(LivingEntity entity, BendingData data, boolean feedback) {
        if (data == null) {
            return false;
        }
        boolean removed = false;
        StatusControl[] redirectControls = new StatusControl[]{
                StatusControlController.REDIRECT_FIRE,
                StatusControlController.SPLIT_FIRE,
                StatusControlController.EARTH_REDIRECT,
                StatusControlController.DEFLECT_LIGHTNING,
                StatusControlController.SANDSTORM_REDIRECT,
                StatusControlController.CANCEL_REDIRECT
        };
        for (StatusControl sc : redirectControls) {
            if (data.hasStatusControl(sc)) {
                data.removeStatusControl(sc);
                removed = true;
            }
        }
        if (entity != null) {
            ACTIVE_TICKS.remove(entity.getUUID());
            LAST_SLOT.remove(entity.getUUID());
            if (removed && feedback && !entity.level().isClientSide) {
                playDissipateFeedback(entity);
            }
        }
        return removed;
    }

    public static void playDissipateFeedback(LivingEntity entity) {
        if (entity.level() instanceof ServerLevel sl) {
            sl.playSound(null, entity.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.45F, 1.45F);
            sl.sendParticles(ParticleTypes.CLOUD, entity.getX(), entity.getY() + 1.15, entity.getZ(), 8, 0.35, 0.25, 0.35, 0.03);
        }
        if (entity instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.translatable("avatar.redirect.cancelled"), true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }
        UUID id = player.getUUID();
        if (!hasAnyRedirectControl(data)) {
            if (data.hasStatusControl(StatusControlController.CANCEL_REDIRECT)) {
                data.removeStatusControl(StatusControlController.CANCEL_REDIRECT);
            }
            ACTIVE_TICKS.remove(id);
            LAST_SLOT.remove(id);
            return;
        }

        // Ensure CANCEL_REDIRECT control is present alongside any active redirect
        if (!data.hasStatusControl(StatusControlController.CANCEL_REDIRECT)) {
            data.addStatusControl(StatusControlController.CANCEL_REDIRECT);
        }

        int currentSlot = player.getInventory().selected;
        Integer prevSlot = LAST_SLOT.putIfAbsent(id, currentSlot);
        int ticks = ACTIVE_TICKS.merge(id, 1, Integer::sum);

        // Auto-cancel cleanly on hotbar slot switch or 12-second timeout
        if ((prevSlot != null && prevSlot != currentSlot) || ticks >= MAX_REDIRECT_WAIT_TICKS) {
            cancelAllRedirects(player, data, true);
        }
    }
}
