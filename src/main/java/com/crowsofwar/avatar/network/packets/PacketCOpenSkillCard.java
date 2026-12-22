package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.AvatarByteBufUtils;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketCOpenSkillCard(String abilityName) implements CustomPacketPayload {

    public static final Type<PacketCOpenSkillCard> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "c_open_skill_card"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCOpenSkillCard> STREAM_CODEC =
            StreamCodec.composite(
                    AvatarByteBufUtils.ABILITY_NAME_CODEC, PacketCOpenSkillCard::abilityName,
                    PacketCOpenSkillCard::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
