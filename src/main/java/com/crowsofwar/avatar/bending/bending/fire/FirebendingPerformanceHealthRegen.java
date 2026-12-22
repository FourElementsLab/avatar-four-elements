package com.crowsofwar.avatar.bending.bending.fire;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.data.BendingData;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class FirebendingPerformanceHealthRegen {
    private FirebendingPerformanceHealthRegen() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 40 != 0) {
            return;
        }
        BendingData data = BendingData.getFromEntity(player);
        if (data != null && data.hasBendingId(Firebending.ID) && data.getPerformance().getScore() > 20.0) {
            player.heal(0.5F);
        }
    }
}
