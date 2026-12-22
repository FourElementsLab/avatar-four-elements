package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.MiscData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class FallAbsorptionHandler {
    private FallAbsorptionHandler() {
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player player && !player.level().isClientSide && !(player instanceof FakePlayer)) {
            BendingData data = BendingData.getFromEntity(player);
            if (data != null) {
                MiscData miscData = data.getMiscData();
                float absorption = miscData.getFallAbsorption();
                if (absorption > 0.0F) {
                    event.setDistance(Math.max(0.0F, event.getDistance() - absorption));
                    miscData.setFallAbsorption(0.0F);
                }
            }
        }
    }
}
