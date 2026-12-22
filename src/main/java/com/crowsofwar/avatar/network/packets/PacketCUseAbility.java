package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.AvatarByteBufUtils;
import com.crowsofwar.avatar.util.RaytraceResult;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PacketCUseAbility(
        String abilityName,
        RaytraceResult raytrace,
        boolean switchPath,
        UUID bender
) implements CustomPacketPayload {

    public static final Type<PacketCUseAbility> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "c_use_ability"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCUseAbility> STREAM_CODEC =
            StreamCodec.composite(
                    AvatarByteBufUtils.ABILITY_NAME_CODEC, PacketCUseAbility::abilityName,
                    AvatarByteBufUtils.RAYTRACE_CODEC, PacketCUseAbility::raytrace,
                    ByteBufCodecs.BOOL, PacketCUseAbility::switchPath,
                    AvatarByteBufUtils.UUID_CODEC, PacketCUseAbility::bender,
                    PacketCUseAbility::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
