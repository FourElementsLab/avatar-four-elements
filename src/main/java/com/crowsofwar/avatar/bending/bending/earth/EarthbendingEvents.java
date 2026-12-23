package com.crowsofwar.avatar.bending.bending.earth;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.config.ConfigChi;
import com.crowsofwar.avatar.config.ConfigStats;
import com.crowsofwar.avatar.util.AvatarPlayerTick;
import com.crowsofwar.avatar.util.data.BendingData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class EarthbendingEvents {
    private EarthbendingEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 20 != 0 || !player.onGround()) {
            return;
        }
        BendingData data = BendingData.getFromEntity(player);
        if (data != null && data.hasBendingId(Earthbending.ID)) {
            Block below = player.level().getBlockState(player.blockPosition().below()).getBlock();
            if (ConfigStats.INSTANCE.isBlockInList(below, ConfigStats.INSTANCE.earthBlocks.get())) {
                AvatarPlayerTick.addPassiveElementChi(data, ConfigChi.INSTANCE.regenOnEarth.get().floatValue());
            }
        }
    }
}
