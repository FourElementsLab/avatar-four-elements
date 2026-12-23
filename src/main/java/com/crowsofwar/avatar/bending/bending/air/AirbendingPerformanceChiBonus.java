package com.crowsofwar.avatar.bending.bending.air;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.AvatarPlayerTick;
import com.crowsofwar.avatar.util.data.BendingData;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class AirbendingPerformanceChiBonus {
    private AirbendingPerformanceChiBonus() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 20 != 0) {
            return;
        }
        BendingData data = BendingData.getFromEntity(player);
        if (data != null && data.hasBendingId(Airbending.ID)) {
            double score = data.getPerformance().getScore();
            if (score > 10.0) {
                AvatarPlayerTick.addPassiveElementChi(data, (float) (score * 0.004));
            }
        }
    }
}
