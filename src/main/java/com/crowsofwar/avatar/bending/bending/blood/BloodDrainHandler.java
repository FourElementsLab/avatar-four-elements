package com.crowsofwar.avatar.bending.bending.blood;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.data.BendingData;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Tracks temporary and permanent bending suppression (Blood Drain & Energybending Spirit Seal).
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class BloodDrainHandler {
    private static final String NBT_PERMANENT_SEAL = "AvatarPermanentlySealed";
    private static final Map<UUID, Long> SILENCED_UNTIL = new ConcurrentHashMap<>();

    private BloodDrainHandler() {
    }

    public static void silenceBender(LivingEntity target, int durationTicks) {
        if (target == null || target.level().isClientSide) {
            return;
        }
        long until = target.level().getGameTime() + Math.max(40, durationTicks);
        SILENCED_UNTIL.put(target.getUUID(), until);
        BendingData data = BendingData.getFromEntity(target);
        if (data != null) {
            data.getMiscData().setCanUseAbilities(false);
            data.chi().consumeChi(Math.min(10.0F, data.chi().getAvailableChi()));
        }
    }

    public static void silencePermanently(LivingEntity target) {
        if (target == null || target.level().isClientSide) {
            return;
        }
        target.getPersistentData().putBoolean(NBT_PERMANENT_SEAL, true);
        SILENCED_UNTIL.put(target.getUUID(), Long.MAX_VALUE);
        BendingData data = BendingData.getFromEntity(target);
        if (data != null) {
            data.getMiscData().setCanUseAbilities(false);
            data.chi().consumeChi(data.chi().getAvailableChi());
        }
    }

    public static void clearSilence(LivingEntity target) {
        if (target == null || target.level().isClientSide) {
            return;
        }
        target.getPersistentData().remove(NBT_PERMANENT_SEAL);
        SILENCED_UNTIL.remove(target.getUUID());
        BendingData data = BendingData.getFromEntity(target);
        if (data != null) {
            data.getMiscData().setCanUseAbilities(true);
        }
    }

    public static boolean isBendingBlocked(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        if (entity.getPersistentData().getBoolean(NBT_PERMANENT_SEAL)) {
            return true;
        }
        Long until = SILENCED_UNTIL.get(entity.getUUID());
        if (until == null) {
            return false;
        }
        if (until == Long.MAX_VALUE) {
            return true;
        }
        if (entity.level().getGameTime() >= until) {
            SILENCED_UNTIL.remove(entity.getUUID());
            BendingData data = BendingData.getFromEntity(entity);
            if (data != null) {
                data.getMiscData().setCanUseAbilities(true);
            }
            return false;
        }
        return true;
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || entity.level().isClientSide) {
            return;
        }
        if (entity.getPersistentData().getBoolean(NBT_PERMANENT_SEAL)) {
            BendingData data = BendingData.getFromEntity(entity);
            if (data != null && data.getMiscData().getCanUseAbilities()) {
                data.getMiscData().setCanUseAbilities(false);
            }
            return;
        }
        Long until = SILENCED_UNTIL.get(entity.getUUID());
        if (until != null && until != Long.MAX_VALUE && entity.level().getGameTime() >= until) {
            SILENCED_UNTIL.remove(entity.getUUID());
            BendingData data = BendingData.getFromEntity(entity);
            if (data != null) {
                data.getMiscData().setCanUseAbilities(true);
            }
        }
    }
}
