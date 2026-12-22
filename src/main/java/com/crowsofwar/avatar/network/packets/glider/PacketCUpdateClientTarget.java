package com.crowsofwar.avatar.network.packets.glider;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public record PacketCUpdateClientTarget(int targetEntityId, boolean isGliding) implements CustomPacketPayload {

    public static final Type<PacketCUpdateClientTarget> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "c_update_client_target"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCUpdateClientTarget> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, PacketCUpdateClientTarget::targetEntityId,
                    ByteBufCodecs.BOOL, PacketCUpdateClientTarget::isGliding,
                    PacketCUpdateClientTarget::new
            );

    public PacketCUpdateClientTarget(Player target, boolean isGliding) {
        this(target.getId(), isGliding);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
