package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import java.util.function.BiPredicate;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class BisonLeftClickHandler {
    private static BiPredicate<LivingEntity, LeftClickContext> leftClickInterceptor = (target, ctx) -> false;

    private BisonLeftClickHandler() {
    }

    public static void setLeftClickInterceptor(BiPredicate<LivingEntity, LeftClickContext> interceptor) {
        leftClickInterceptor = interceptor != null ? interceptor : (target, ctx) -> false;
    }

    @SubscribeEvent
    public static void onLeftClickBison(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (source.getEntity() instanceof Player player) {
            if (leftClickInterceptor.test(event.getEntity(), new LeftClickContext(player, source))) {
                event.setCanceled(true);
            }
        }
    }

    public record LeftClickContext(Player attacker, DamageSource source) {
    }
}
