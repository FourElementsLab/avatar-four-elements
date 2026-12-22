package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Syncs the active world celestial event (Full Moon, Solar Eclipse, Lunar Eclipse, Sozin's Comet, or None),
 * the previous event (for graceful 3.0s ending cinematics), and the remaining countdown ticks for the HUD.
 */
public record PacketCCelestialEvent(
        int eventId,
        int previousEventId,
        int remainingTicks,
        boolean announce
) implements CustomPacketPayload {

    public static final Type<PacketCCelestialEvent> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "c_celestial_event"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCCelestialEvent> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, PacketCCelestialEvent::eventId,
                    ByteBufCodecs.VAR_INT, PacketCCelestialEvent::previousEventId,
                    ByteBufCodecs.VAR_INT, PacketCCelestialEvent::remainingTicks,
                    ByteBufCodecs.BOOL, PacketCCelestialEvent::announce,
                    PacketCCelestialEvent::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
