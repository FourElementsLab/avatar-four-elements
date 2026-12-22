package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.AvatarByteBufUtils;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public record PacketCRemoveStatusControl(int statusControlId) implements CustomPacketPayload {

    public static final Type<PacketCRemoveStatusControl> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "c_remove_status_control"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketCRemoveStatusControl> STREAM_CODEC =
            StreamCodec.composite(
                    AvatarByteBufUtils.STATUS_CONTROL_ID_CODEC, PacketCRemoveStatusControl::statusControlId,
                    PacketCRemoveStatusControl::new
            );

    public PacketCRemoveStatusControl(StatusControl control) {
        this(control.id());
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
