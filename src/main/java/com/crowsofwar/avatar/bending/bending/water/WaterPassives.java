package com.crowsofwar.avatar.bending.bending.water;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.config.ConfigChi;
import com.crowsofwar.avatar.util.AvatarPlayerTick;
import com.crowsofwar.avatar.util.data.BendingData;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class WaterPassives {
    private WaterPassives() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 20 != 0 || !player.isInWater()) {
            return;
        }
        BendingData data = BendingData.getFromEntity(player);
        if (data != null && data.hasBendingId(Waterbending.ID)) {
            AvatarPlayerTick.addPassiveElementChi(data, ConfigChi.INSTANCE.regenInWater.get().floatValue());
        }
    }
}
