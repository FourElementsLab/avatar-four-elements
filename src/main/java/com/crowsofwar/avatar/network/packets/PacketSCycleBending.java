package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketSCycleBending(boolean cycleRight) implements CustomPacketPayload {

    public static final Type<PacketSCycleBending> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "s_cycle_bending"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSCycleBending> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, PacketSCycleBending::cycleRight,
                    PacketSCycleBending::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
