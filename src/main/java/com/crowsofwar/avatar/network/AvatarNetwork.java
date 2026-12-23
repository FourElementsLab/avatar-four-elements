package com.crowsofwar.avatar.network;

import com.crowsofwar.avatar.network.packets.PacketCCelestialEvent;
import com.crowsofwar.avatar.network.packets.PacketCEnergyUnlockAnim;
import com.crowsofwar.avatar.network.packets.PacketCMeditate;
import com.crowsofwar.avatar.network.packets.PacketCSpiritVoice;
import com.crowsofwar.avatar.network.packets.PacketCErrorMessage;
import com.crowsofwar.avatar.network.packets.PacketCOpenSkillCard;
import com.crowsofwar.avatar.network.packets.PacketCParticles;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import com.crowsofwar.avatar.network.packets.PacketCPowerRating;
import com.crowsofwar.avatar.network.packets.PacketCRemoveStatusControl;
import com.crowsofwar.avatar.network.packets.PacketCStatusControl;
import com.crowsofwar.avatar.network.packets.PacketCSyncAbilityProperties;
import com.crowsofwar.avatar.network.packets.PacketCUseAbility;
import com.crowsofwar.avatar.network.packets.PacketSBisonInventory;
import com.crowsofwar.avatar.network.packets.PacketSConfirmTransfer;
import com.crowsofwar.avatar.network.packets.PacketSCycleBending;
import com.crowsofwar.avatar.network.packets.PacketSSetActiveBending;
import com.crowsofwar.avatar.network.packets.PacketSOpenUnlockGui;
import com.crowsofwar.avatar.network.packets.PacketSParticleCollideEvent;
import com.crowsofwar.avatar.network.packets.PacketSRequestData;
import com.crowsofwar.avatar.network.packets.PacketSSendViewStatus;
import com.crowsofwar.avatar.network.packets.PacketSSkillsMenu;
import com.crowsofwar.avatar.network.packets.PacketSMeditate;
import com.crowsofwar.avatar.network.packets.PacketSToggleAvatarState;
import com.crowsofwar.avatar.network.packets.PacketSUnlockBending;
import com.crowsofwar.avatar.network.packets.PacketSUseAbility;
import com.crowsofwar.avatar.network.packets.PacketSUseBending;
import com.crowsofwar.avatar.network.packets.PacketSUseScroll;
import com.crowsofwar.avatar.network.packets.PacketSUseStatusControl;
import com.crowsofwar.avatar.network.packets.PacketSWallJump;
import com.crowsofwar.avatar.network.packets.glider.PacketCClientGliding;
import com.crowsofwar.avatar.network.packets.glider.PacketCSyncGliderDataToClient;
import com.crowsofwar.avatar.network.packets.glider.PacketCUpdateClientTarget;
import com.crowsofwar.avatar.network.packets.glider.PacketSServerGliding;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class AvatarNetwork {
    public static final String PROTOCOL_VERSION = "1";

    private AvatarNetwork() {
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        // Clientbound (Server -> Client): 14 packets
        registrar.playToClient(PacketCPlayerData.TYPE, PacketCPlayerData.STREAM_CODEC, PacketHandlerClient::handlePlayerData);
        registrar.playToClient(PacketCParticles.TYPE, PacketCParticles.STREAM_CODEC, PacketHandlerClient::handleParticles);
        registrar.playToClient(PacketCErrorMessage.TYPE, PacketCErrorMessage.STREAM_CODEC, PacketHandlerClient::handleErrorMessage);
        registrar.playToClient(PacketCOpenSkillCard.TYPE, PacketCOpenSkillCard.STREAM_CODEC, PacketHandlerClient::handleOpenSkillCard);
        registrar.playToClient(PacketCPowerRating.TYPE, PacketCPowerRating.STREAM_CODEC, PacketHandlerClient::handlePowerRating);
        registrar.playToClient(PacketCRemoveStatusControl.TYPE, PacketCRemoveStatusControl.STREAM_CODEC, PacketHandlerClient::handleRemoveStatusControl);
        registrar.playToClient(PacketCStatusControl.TYPE, PacketCStatusControl.STREAM_CODEC, PacketHandlerClient::handleStatusControl);
        registrar.playToClient(PacketCSyncAbilityProperties.TYPE, PacketCSyncAbilityProperties.STREAM_CODEC, PacketHandlerClient::handleSyncAbilityProperties);
        registrar.playToClient(PacketCUseAbility.TYPE, PacketCUseAbility.STREAM_CODEC, PacketHandlerClient::handleUseAbility);
        registrar.playToClient(PacketCClientGliding.TYPE, PacketCClientGliding.STREAM_CODEC, PacketHandlerClient::handleClientGliding);
        registrar.playToClient(PacketCSyncGliderDataToClient.TYPE, PacketCSyncGliderDataToClient.STREAM_CODEC, PacketHandlerClient::handleSyncGliderData);
        registrar.playToClient(PacketCUpdateClientTarget.TYPE, PacketCUpdateClientTarget.STREAM_CODEC, PacketHandlerClient::handleUpdateClientTarget);
        registrar.playToClient(PacketCCelestialEvent.TYPE, PacketCCelestialEvent.STREAM_CODEC, PacketHandlerClient::handleCelestialEvent);
        registrar.playToClient(PacketCEnergyUnlockAnim.TYPE, PacketCEnergyUnlockAnim.STREAM_CODEC, PacketHandlerClient::handleEnergyUnlockAnim);
        registrar.playToClient(PacketCSpiritVoice.TYPE, PacketCSpiritVoice.STREAM_CODEC, PacketHandlerClient::handleSpiritVoice);
        registrar.playToClient(PacketCMeditate.TYPE, PacketCMeditate.STREAM_CODEC, PacketHandlerClient::handleMeditate);

        // Serverbound (Client -> Server): 18 packets
        registrar.playToServer(PacketSUseAbility.TYPE, PacketSUseAbility.STREAM_CODEC, PacketHandlerServer::handleUseAbility);
        registrar.playToServer(PacketSRequestData.TYPE, PacketSRequestData.STREAM_CODEC, PacketHandlerServer::handleRequestData);
        registrar.playToServer(PacketSUseStatusControl.TYPE, PacketSUseStatusControl.STREAM_CODEC, PacketHandlerServer::handleUseStatusControl);
        registrar.playToServer(PacketSWallJump.TYPE, PacketSWallJump.STREAM_CODEC, PacketHandlerServer::handleWallJump);
        registrar.playToServer(PacketSSkillsMenu.TYPE, PacketSSkillsMenu.STREAM_CODEC, PacketHandlerServer::handleSkillsMenu);
        registrar.playToServer(PacketSUseScroll.TYPE, PacketSUseScroll.STREAM_CODEC, PacketHandlerServer::handleUseScroll);
        registrar.playToServer(PacketSBisonInventory.TYPE, PacketSBisonInventory.STREAM_CODEC, PacketHandlerServer::handleBisonInventory);
        registrar.playToServer(PacketSOpenUnlockGui.TYPE, PacketSOpenUnlockGui.STREAM_CODEC, PacketHandlerServer::handleOpenUnlockGui);
        registrar.playToServer(PacketSUnlockBending.TYPE, PacketSUnlockBending.STREAM_CODEC, PacketHandlerServer::handleUnlockBending);
        registrar.playToServer(PacketSConfirmTransfer.TYPE, PacketSConfirmTransfer.STREAM_CODEC, PacketHandlerServer::handleConfirmTransfer);
        registrar.playToServer(PacketSCycleBending.TYPE, PacketSCycleBending.STREAM_CODEC, PacketHandlerServer::handleCycleBending);
        registrar.playToServer(PacketSSetActiveBending.TYPE, PacketSSetActiveBending.STREAM_CODEC, PacketHandlerServer::handleSetActiveBending);
        registrar.playToServer(PacketSUseBending.TYPE, PacketSUseBending.STREAM_CODEC, PacketHandlerServer::handleUseBending);
        registrar.playToServer(PacketSSendViewStatus.TYPE, PacketSSendViewStatus.STREAM_CODEC, PacketHandlerServer::handleSendViewStatus);
        registrar.playToServer(PacketSParticleCollideEvent.TYPE, PacketSParticleCollideEvent.STREAM_CODEC, PacketHandlerServer::handleParticleCollideEvent);
        registrar.playToServer(PacketSServerGliding.TYPE, PacketSServerGliding.STREAM_CODEC, PacketHandlerServer::handleServerGliding);
        registrar.playToServer(PacketSToggleAvatarState.TYPE, PacketSToggleAvatarState.STREAM_CODEC, PacketHandlerServer::handleToggleAvatarState);
        registrar.playToServer(PacketSMeditate.TYPE, PacketSMeditate.STREAM_CODEC, PacketHandlerServer::handleMeditate);
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    public static void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, payload);
    }

    public static void sendToAllPlayers(CustomPacketPayload payload) {
        PacketDistributor.sendToAllPlayers(payload);
    }

    public static void sendToAllNear(ServerLevel level, double x, double y, double z, double radius, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayersNear(level, null, x, y, z, radius, payload);
    }

    public static void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }
}
