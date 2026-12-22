package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.AvatarByteBufUtils;
import com.crowsofwar.avatar.util.RaytraceResult;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public record PacketSUseStatusControl(
        int statusControlId,
        RaytraceResult raytrace
) implements CustomPacketPayload {

    public static final Type<PacketSUseStatusControl> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "s_use_status_control"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSUseStatusControl> STREAM_CODEC =
            StreamCodec.composite(
                    AvatarByteBufUtils.STATUS_CONTROL_ID_CODEC, PacketSUseStatusControl::statusControlId,
                    AvatarByteBufUtils.RAYTRACE_CODEC, PacketSUseStatusControl::raytrace,
                    PacketSUseStatusControl::new
            );

    public PacketSUseStatusControl(StatusControl control, RaytraceResult raytrace) {
        this(control.id(), raytrace);
    }

    @Nullable
    public StatusControl resolveStatusControl() {
        return StatusControlController.lookup(this.statusControlId);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
