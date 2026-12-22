package com.crowsofwar.avatar.util.event;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.config.AbilityPropertiesManager;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import com.crowsofwar.avatar.network.packets.PacketCSyncAbilityProperties;
import com.crowsofwar.avatar.network.packets.glider.PacketCSyncGliderDataToClient;
import com.crowsofwar.avatar.network.packets.glider.PacketCUpdateClientTarget;
import com.crowsofwar.avatar.registry.AvatarAttachments;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.GliderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class ServerEventHandler {
    private ServerEventHandler() {
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(AbilityPropertiesManager.INSTANCE);
    }

    @SubscribeEvent
    public static void onTrack(PlayerEvent.StartTracking event) {
        Player tracker = event.getEntity();
        Entity targetEntity = event.getTarget();
        if (tracker instanceof ServerPlayer serverTracker && targetEntity instanceof ServerPlayer targetPlayer) {
            if (targetPlayer.hasData(AvatarAttachments.GLIDER_DATA)) {
                GliderData glider = GliderData.get(targetPlayer);
                AvatarNetwork.sendToPlayer(serverTracker, new PacketCUpdateClientTarget(targetPlayer, glider.isPlayerGliding()));
            }
            if (targetPlayer.hasData(AvatarAttachments.BENDING_DATA)) {
                AvatarNetwork.sendToPlayer(serverTracker, PacketCPlayerData.full(targetPlayer.getUUID(), BendingData.get(targetPlayer)));
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncPlayerState(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncPlayerState(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncPlayerState(player);
        }
    }

    private static void syncPlayerState(ServerPlayer player) {
        AvatarNetwork.sendToPlayer(player, new PacketCSyncAbilityProperties(AbilityPropertiesManager.INSTANCE.toSyncMap()));
        AvatarNetwork.sendToPlayer(player, PacketCPlayerData.full(player.getUUID(), BendingData.get(player)));
        AvatarNetwork.sendToPlayer(player, PacketCSyncGliderDataToClient.fromGliderData(GliderData.get(player)));
    }
}
