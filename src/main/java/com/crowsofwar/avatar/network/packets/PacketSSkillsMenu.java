package com.crowsofwar.avatar.network.packets;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.AvatarByteBufUtils;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public record PacketSSkillsMenu(
        UUID elementId,
        String abilityName
) implements CustomPacketPayload {

    public static final Type<PacketSSkillsMenu> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "s_skills_menu"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSSkillsMenu> STREAM_CODEC =
            StreamCodec.composite(
                    AvatarByteBufUtils.UUID_CODEC, PacketSSkillsMenu::elementId,
                    AvatarByteBufUtils.ABILITY_NAME_CODEC, PacketSSkillsMenu::abilityName,
                    PacketSSkillsMenu::new
            );

    public PacketSSkillsMenu(UUID elementId) {
        this(elementId, "");
    }

    @Nullable
    public String getOptionalAbilityName() {
        return this.abilityName.isEmpty() ? null : this.abilityName;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
