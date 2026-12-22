package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Triggers the synchronized 4-phase canonical Energybending unlock cinematic
 * for the unlocking player and all observers within 32 blocks.
 */
public record PacketCEnergyUnlockAnim(
        int playerEntityId,
        double altarX,
        double altarY,
        double altarZ,
        int durationTicks
) implements CustomPacketPayload {

    public static final Type<PacketCEnergyUnlockAnim> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "c_energy_unlock_anim"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCEnergyUnlockAnim> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, PacketCEnergyUnlockAnim::playerEntityId,
                    ByteBufCodecs.DOUBLE, PacketCEnergyUnlockAnim::altarX,
                    ByteBufCodecs.DOUBLE, PacketCEnergyUnlockAnim::altarY,
                    ByteBufCodecs.DOUBLE, PacketCEnergyUnlockAnim::altarZ,
                    ByteBufCodecs.VAR_INT, PacketCEnergyUnlockAnim::durationTicks,
                    PacketCEnergyUnlockAnim::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
