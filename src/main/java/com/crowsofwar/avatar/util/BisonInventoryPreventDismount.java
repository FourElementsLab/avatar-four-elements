package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import java.util.function.BiPredicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityMountEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class BisonInventoryPreventDismount {
    private static BiPredicate<Player, Entity> preventDismountCheck = (player, mount) -> false;

    private BisonInventoryPreventDismount() {
    }

    public static void setPreventDismountCheck(BiPredicate<Player, Entity> check) {
        preventDismountCheck = check != null ? check : (player, mount) -> false;
    }

    @SubscribeEvent
    public static void onDismount(EntityMountEvent event) {
        if (event.isDismounting()
                && event.getEntityMounting() instanceof Player player
                && !player.level().isClientSide
                && preventDismountCheck.test(player, event.getEntityBeingMounted())) {
            event.setCanceled(true);
        }
    }
}
