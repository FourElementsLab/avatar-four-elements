package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.config.ConfigChi;
import com.crowsofwar.avatar.config.ConfigStats;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.Chi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class SleepChiRegenHandler {
    private SleepChiRegenHandler() {
    }

    @SubscribeEvent
    public static void onSlept(PlayerWakeUpEvent event) {
        Player player = event.getEntity();
        Level level = player.level();
        if (level.isClientSide) {
            return;
        }
        BendingData data = BendingData.getFromEntity(player);
        if (data != null && level.getDayTime() % 24000L <= 2L) {
            Chi chi = data.chi();
            chi.changeTotalChi(ConfigStats.INSTANCE.sleepChiRegen.get().floatValue());
            float targetAvail = AvatarPlayerTick.getEffectiveMaxAvailableChi(data);
            if (chi.getAvailableChi() < targetAvail) {
                chi.setAvailableChi(targetAvail);
            }
        }
    }
}
