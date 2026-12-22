package com.crowsofwar.avatar.bending.bending;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.BendingData;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class WallJumpEvents {
    private WallJumpEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || !Bender.isBenderSupported(player)) {
            return;
        }
        if (player.onGround()) {
            BendingData data = BendingData.getFromEntity(player);
            if (data != null && data.getMiscData().isWallJumping()) {
                data.getMiscData().setWallJumping(false);
            }
        }
    }
}
