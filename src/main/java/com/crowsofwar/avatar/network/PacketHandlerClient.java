package com.crowsofwar.avatar.network;

import com.crowsofwar.avatar.client.SpiritRealmClientHandler;

import com.crowsofwar.avatar.client.event.BendingAnimationHandler;
import com.crowsofwar.avatar.network.packets.PacketCMeditate;
import com.crowsofwar.avatar.network.packets.PacketCSpiritVoice;
import com.crowsofwar.avatar.registry.AvatarSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;

import com.crowsofwar.avatar.AvatarLog;
import com.crowsofwar.avatar.config.AbilityPropertiesManager;
import com.crowsofwar.avatar.common.WorldCelestialEvents;
import com.crowsofwar.avatar.client.event.CelestialVisualsClient;
import com.crowsofwar.avatar.client.event.EnergyUnlockCinematicsClient;
import com.crowsofwar.avatar.network.packets.PacketCCelestialEvent;
import com.crowsofwar.avatar.network.packets.PacketCEnergyUnlockAnim;
import com.crowsofwar.avatar.network.packets.PacketCErrorMessage;
import com.crowsofwar.avatar.network.packets.PacketCOpenSkillCard;
import com.crowsofwar.avatar.network.packets.PacketCParticles;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import com.crowsofwar.avatar.network.packets.PacketCPowerRating;
import com.crowsofwar.avatar.network.packets.PacketCRemoveStatusControl;
import com.crowsofwar.avatar.network.packets.PacketCStatusControl;
import com.crowsofwar.avatar.network.packets.PacketCSyncAbilityProperties;
import com.crowsofwar.avatar.network.packets.PacketCUseAbility;
import com.crowsofwar.avatar.network.packets.glider.PacketCClientGliding;
import com.crowsofwar.avatar.network.packets.glider.PacketCSyncGliderDataToClient;
import com.crowsofwar.avatar.network.packets.glider.PacketCUpdateClientTarget;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.GliderData;
import com.crowsofwar.avatar.util.data.PowerRatingManager;
import com.crowsofwar.avatar.util.data.StatusControl;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class PacketHandlerClient {
    private static Consumer<String> errorMessageHook = null;
    private static Consumer<String> openSkillCardHook = null;

    private PacketHandlerClient() {
    }

    public static void setErrorMessageHook(Consumer<String> hook) {
        errorMessageHook = hook;
    }

    public static void setOpenSkillCardHook(Consumer<String> hook) {
        openSkillCardHook = hook;
    }

    public static void handlePlayerData(PacketCPlayerData packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player localPlayer = context.player();
            Level level = localPlayer.level();
            Player target = level.getPlayerByUUID(packet.playerId());
            if (target == null && localPlayer.getUUID().equals(packet.playerId())) {
                target = localPlayer;
            }
            if (target != null) {
                BendingData data = BendingData.get(target);
                packet.applyTo(data);
            }
        });
    }

    public static void handleParticles(PacketCParticles packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Level level = context.player().level();
            ParticleType<?> particleType = BuiltInRegistries.PARTICLE_TYPE.get(packet.particleId());
            if (!(particleType instanceof ParticleOptions options)) {
                return;
            }
            RandomSource random = level.getRandom();
            int min = Math.max(0, packet.minimum());
            int max = Math.max(min, packet.maximum());
            int count = min == max ? min : min + random.nextInt(max - min + 1);
            for (int i = 0; i < count; i++) {
                double vx = packet.velIsMagnitude()
                        ? (random.nextDouble() * 2.0 - 1.0) * packet.maxVelocityX()
                        : packet.maxVelocityX();
                double vy = packet.velIsMagnitude()
                        ? (random.nextDouble() * 2.0 - 1.0) * packet.maxVelocityY()
                        : packet.maxVelocityY();
                double vz = packet.velIsMagnitude()
                        ? (random.nextDouble() * 2.0 - 1.0) * packet.maxVelocityZ()
                        : packet.maxVelocityZ();
                level.addParticle(options, packet.x(), packet.y(), packet.z(), vx, vy, vz);
            }
        });
    }

    public static void handleErrorMessage(PacketCErrorMessage packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (errorMessageHook != null) {
                errorMessageHook.accept(packet.message());
            } else {
                context.player().displayClientMessage(Component.translatable(packet.message()), true);
            }
        });
    }

    public static void handleOpenSkillCard(PacketCOpenSkillCard packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (openSkillCardHook != null) {
                openSkillCardHook.accept(packet.abilityName());
            } else {
                AvatarLog.debug("Client received open skill card request for ability: " + packet.abilityName());
            }
        });
    }

    public static void handlePowerRating(PacketCPowerRating packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            BendingData data = BendingData.get(context.player());
            for (Map.Entry<UUID, Double> entry : packet.powerRatings().entrySet()) {
                PowerRatingManager manager = data.getPowerRatingManager(entry.getKey());
                if (manager != null) {
                    manager.setCachedRatingValue(entry.getValue());
                }
            }
        });
    }

    public static void handleStatusControl(PacketCStatusControl packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            StatusControl control = packet.resolveStatusControl();
            if (control != null) {
                BendingData.get(context.player()).addStatusControl(control);
            }
        });
    }

    public static void handleRemoveStatusControl(PacketCRemoveStatusControl packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            StatusControl control = packet.resolveStatusControl();
            if (control != null) {
                BendingData.get(context.player()).removeStatusControl(control);
            }
        });
    }

    public static void handleSyncAbilityProperties(PacketCSyncAbilityProperties packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            AbilityPropertiesManager.INSTANCE.applySynced(packet.serializedProperties());
            AvatarLog.debug("Client received " + packet.serializedProperties().size() + " synced ability property entries");
        });
    }

    public static void handleUseAbility(PacketCUseAbility packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            AvatarLog.debug("Client received ability execution notification: " + packet.abilityName());
            BendingAnimationHandler.getInstance().triggerAbilityAnim(packet.bender(), packet.abilityName());
        });
    }

    public static void handleClientGliding(PacketCClientGliding packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            GliderData glider = GliderData.get(context.player());
            if (packet.isGliding()) {
                glider.setGliderDeployed(true);
            }
            glider.setPlayerGliding(packet.isGliding());
        });
    }

    public static void handleSyncGliderData(PacketCSyncGliderDataToClient packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            GliderData glider = GliderData.get(context.player());
            packet.applyTo(glider);
        });
    }

    public static void handleUpdateClientTarget(PacketCUpdateClientTarget packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Entity entity = context.player().level().getEntity(packet.targetEntityId());
            if (entity instanceof LivingEntity living) {
                GliderData glider = GliderData.get(living);
                if (packet.isGliding()) {
                    glider.setGliderDeployed(true);
                }
                glider.setPlayerGliding(packet.isGliding());
            }
        });
    }

    public static void handleCelestialEvent(PacketCCelestialEvent packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            WorldCelestialEvents.CelestialEvent event = WorldCelestialEvents.CelestialEvent.byId(packet.eventId());
            WorldCelestialEvents.CelestialEvent previous = WorldCelestialEvents.CelestialEvent.byId(packet.previousEventId());
            WorldCelestialEvents.setClientEvent(event);
            CelestialVisualsClient.INSTANCE.onCelestialPacket(event, previous, packet.remainingTicks(), packet.announce());
        });
    }

    public static void handleEnergyUnlockAnim(PacketCEnergyUnlockAnim packet, IPayloadContext context) {
        context.enqueueWork(() -> EnergyUnlockCinematicsClient.INSTANCE.startAnimation(packet));
    }

    public static void handleSpiritVoice(PacketCSpiritVoice packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            SpiritRealmClientHandler.setActiveStage(packet.stage());
            if (packet.clipBase() == null || packet.clipBase().isEmpty()) return;
            Minecraft mc = Minecraft.getInstance();
            String lang = mc.options != null ? mc.options.languageCode : "en_us";
            SoundEvent sound = AvatarSounds.getLocalizedSpiritVoice(packet.clipBase(), lang);
            if (sound != null) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F));
            }
        });
    }

    public static void handleMeditate(PacketCMeditate packet, IPayloadContext context) {
        context.enqueueWork(() -> BendingAnimationHandler.getInstance().setMeditating(packet.playerId(), packet.meditating()));
    }
}
