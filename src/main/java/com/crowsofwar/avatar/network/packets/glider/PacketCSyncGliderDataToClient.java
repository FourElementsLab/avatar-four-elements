package com.crowsofwar.avatar.network.packets.glider;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.data.GliderData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketCSyncGliderDataToClient(CompoundTag nbt) implements CustomPacketPayload {

    public static final Type<PacketCSyncGliderDataToClient> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "c_sync_glider_data"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCSyncGliderDataToClient> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.COMPOUND_TAG, PacketCSyncGliderDataToClient::nbt,
                    PacketCSyncGliderDataToClient::new
            );

    public static PacketCSyncGliderDataToClient fromGliderData(GliderData data) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("isGliderDeployed", data.isGliderDeployed());
        tag.putBoolean("isPlayerGliding", data.isPlayerGliding());
        return new PacketCSyncGliderDataToClient(tag);
    }

    public void applyTo(GliderData data) {
        data.setGliderDeployed(this.nbt.getBoolean("isGliderDeployed"));
        data.setPlayerGliding(this.nbt.getBoolean("isPlayerGliding"));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
