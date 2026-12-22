package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class IceActionCanceller {
    private static Predicate<LivingEntity> trappedPredicate = entity -> false;

    private IceActionCanceller() {
    }

    public static void setTrappedPredicate(Predicate<LivingEntity> predicate) {
        trappedPredicate = predicate != null ? predicate : entity -> false;
    }

    public static boolean isTrapped(LivingEntity entity) {
        return trappedPredicate.test(entity);
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        if (!isTrapped(entity)) {
            return;
        }
        Vec3 motion = entity.getDeltaMovement();
        if (entity.onGround()) {
            entity.setDeltaMovement(motion.x, 0.0, motion.z);
        } else {
            entity.setDeltaMovement(0.0, motion.y, 0.0);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isTrapped(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (isTrapped(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (isTrapped(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (isTrapped(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
