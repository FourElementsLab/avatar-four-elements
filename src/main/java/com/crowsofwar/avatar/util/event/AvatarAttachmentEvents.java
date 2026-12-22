package com.crowsofwar.avatar.util.event;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.registry.AvatarAttachments;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.GliderData;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class AvatarAttachmentEvents {
    private AvatarAttachmentEvents() {
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        Player cloned = event.getEntity();
        HolderLookup.Provider registries = cloned.registryAccess();

        if (original.hasData(AvatarAttachments.BENDING_DATA)) {
            BendingData oldData = original.getData(AvatarAttachments.BENDING_DATA);
            BendingData newData = cloned.getData(AvatarAttachments.BENDING_DATA);
            if (event.isWasDeath()) {
                newData.copyPersistentFrom(oldData, registries);
            } else {
                newData.deserializeNBT(registries, oldData.serializeNBT(registries));
                newData.markAllDirty();
            }
        }

        if (original.hasData(AvatarAttachments.GLIDER_DATA)) {
            if (event.isWasDeath()) {
                cloned.setData(AvatarAttachments.GLIDER_DATA, new GliderData());
            } else {
                cloned.setData(AvatarAttachments.GLIDER_DATA, original.getData(AvatarAttachments.GLIDER_DATA).copy());
            }
        }
    }
}
