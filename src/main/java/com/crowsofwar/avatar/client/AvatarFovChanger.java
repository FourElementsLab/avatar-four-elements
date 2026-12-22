package com.crowsofwar.avatar.client;

import com.crowsofwar.avatar.registry.AvatarItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;

/**
 * Zooms FOV smoothly while blowing the Sky Bison whistle.
 */
public final class AvatarFovChanger {
    private static final AvatarFovChanger INSTANCE = new AvatarFovChanger();

    private AvatarFovChanger() {
    }

    public static AvatarFovChanger getInstance() {
        return INSTANCE;
    }

    public void onComputeFovModifier(ComputeFovModifierEvent event) {
        Player player = event.getPlayer();
        ItemStack activeStack = player.getUseItem();
        if (player.isUsingItem() && activeStack.is(AvatarItems.BISON_WHISTLE.get())) {
            int maxDuration = activeStack.getUseDuration(player);
            float progress = maxDuration - player.getUseItemRemainingTicks();
            float percent = Math.min(1.0F, Math.max(0.0F, progress / 20.0F));
            float inverse = 1.0F - percent;
            float fov = event.getNewFovModifier();
            fov *= 1.0F - (1.0F - inverse * inverse) * 0.3F;
            event.setNewFovModifier(fov);
        }
    }
}
