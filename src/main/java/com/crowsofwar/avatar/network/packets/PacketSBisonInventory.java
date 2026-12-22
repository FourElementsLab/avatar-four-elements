package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketSBisonInventory() implements CustomPacketPayload {

    public static final PacketSBisonInventory INSTANCE = new PacketSBisonInventory();

    public static final Type<PacketSBisonInventory> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "s_bison_inventory"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSBisonInventory> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
