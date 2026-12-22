package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Syncs the active Spirit Realm cutscene stage (for golden vs cold fog mood) and optionally
 * triggers a localized voice line in the player's own client language.
 */
public record PacketCSpiritVoice(String clipBase, int stage) implements CustomPacketPayload {

    public static final Type<PacketCSpiritVoice> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "c_spirit_voice"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCSpiritVoice> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, PacketCSpiritVoice::clipBase,
                    ByteBufCodecs.VAR_INT, PacketCSpiritVoice::stage,
                    PacketCSpiritVoice::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
