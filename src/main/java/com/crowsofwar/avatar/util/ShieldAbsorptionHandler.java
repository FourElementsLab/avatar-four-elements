package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import java.util.function.BiPredicate;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class ShieldAbsorptionHandler {
    private static BiPredicate<LivingEntity, IncomingHit> shieldAbsorber = (entity, hit) -> false;

    private ShieldAbsorptionHandler() {
    }

    public static void setShieldAbsorber(BiPredicate<LivingEntity, IncomingHit> absorber) {
        shieldAbsorber = absorber != null ? absorber : (entity, hit) -> false;
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity attacked = event.getEntity();
        if (attacked.level().isClientSide) {
            return;
        }
        if (shieldAbsorber.test(attacked, new IncomingHit(event.getSource(), event.getAmount()))) {
            event.setCanceled(true);
            attacked.level().playSound(
                    null,
                    attacked.blockPosition(),
                    SoundEvents.SHIELD_BLOCK,
                    SoundSource.PLAYERS,
                    1.0F,
                    1.0F
            );
        }
    }

    public record IncomingHit(DamageSource source, float amount) {
    }
}
