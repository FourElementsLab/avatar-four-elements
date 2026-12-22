package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.BendingData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class AvatarPlayerDeath {
    private AvatarPlayerDeath() {
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        LivingEntity died = event.getEntity();
        if (died instanceof Player && Bender.isBenderSupported(died)) {
            BendingData data = BendingData.getFromEntity(died);
            if (data != null) {
                data.clearStatusControls();
                data.clearTickHandlers();
                data.setVision(null);
            }
        }
    }
}
