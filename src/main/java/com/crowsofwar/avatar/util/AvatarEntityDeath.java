package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.AvatarLog;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class AvatarEntityDeath {
    private AvatarEntityDeath() {
    }

    @SubscribeEvent
    public static void onMobDeath(LivingDeathEvent event) {
        LivingEntity killed = event.getEntity();
        DamageSource source = event.getSource();
        if (!killed.level().isClientSide
                && AvatarDamageSource.isAvatarDamageSource(source)
                && source.getEntity() instanceof Player player) {
            AvatarLog.debug("Player " + player.getGameProfile().getName() + " defeated " + killed.getType().getDescriptionId() + " with bending");
        }
    }
}
