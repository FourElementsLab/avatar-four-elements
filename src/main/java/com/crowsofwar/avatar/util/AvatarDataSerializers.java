package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.data.Behavior;
import com.crowsofwar.avatar.item.BisonArmorTier;
import com.crowsofwar.avatar.item.BisonSaddleTier;
import com.crowsofwar.avatar.util.data.BenderInfo;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class AvatarDataSerializers {
    public static final DeferredRegister<EntityDataSerializer<?>> DATA_SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.ENTITY_DATA_SERIALIZERS, Avatar.MODID);

    public static final EntityDataSerializer<Vec3> VEC3_SERIALIZER =
            EntityDataSerializer.forValueType(AvatarByteBufUtils.VEC3_CODEC);

    public static final EntityDataSerializer<BenderInfo> BENDER_INFO_SERIALIZER =
            EntityDataSerializer.forValueType(StreamCodec.of(
                    (RegistryFriendlyByteBuf buf, BenderInfo info) -> info.writeToBytes(buf),
                    BenderInfo::readFromBytes
            ));

    public static final EntityDataSerializer<BlockState> BLOCK_STATE_SERIALIZER =
            EntityDataSerializer.forValueType(StreamCodec.of(
                    (RegistryFriendlyByteBuf buf, BlockState state) -> buf.writeVarInt(Block.getId(state)),
                    buf -> Block.stateById(buf.readVarInt())
            ));

    public static final EntityDataSerializer<Optional<BisonSaddleTier>> SADDLE_TIER_SERIALIZER =
            EntityDataSerializer.forValueType(StreamCodec.of(
                    (RegistryFriendlyByteBuf buf, Optional<BisonSaddleTier> opt) -> buf.writeVarInt(opt.map(BisonSaddleTier::id).orElse(-1)),
                    buf -> Optional.ofNullable(BisonSaddleTier.get(buf.readVarInt()))
            ));

    public static final EntityDataSerializer<Optional<BisonArmorTier>> ARMOR_TIER_SERIALIZER =
            EntityDataSerializer.forValueType(StreamCodec.of(
                    (RegistryFriendlyByteBuf buf, Optional<BisonArmorTier> opt) -> buf.writeVarInt(opt.map(BisonArmorTier::id).orElse(-1)),
                    buf -> Optional.ofNullable(BisonArmorTier.get(buf.readVarInt()))
            ));

    public static final EntityDataSerializer<Optional<Behavior<?>>> BEHAVIOR_SERIALIZER =
            EntityDataSerializer.forValueType(StreamCodec.of(
                    (RegistryFriendlyByteBuf buf, Optional<Behavior<?>> opt) -> {
                        if (opt.isEmpty()) {
                            buf.writeVarInt(0);
                        } else {
                            Behavior<?> behavior = opt.get();
                            buf.writeVarInt(behavior.getId());
                            behavior.toBytes(buf);
                        }
                    },
                    buf -> {
                        int id = buf.readVarInt();
                        if (id == 0) {
                            return Optional.empty();
                        }
                        Behavior<?> behavior = Behavior.lookup(id);
                        if (behavior != null) {
                            behavior.fromBytes(buf);
                        }
                        return Optional.ofNullable(behavior);
                    }
            ));

    public static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<Vec3>> VEC3 =
            DATA_SERIALIZERS.register("vec3", () -> VEC3_SERIALIZER);

    public static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<BenderInfo>> BENDER_INFO =
            DATA_SERIALIZERS.register("bender_info", () -> BENDER_INFO_SERIALIZER);

    public static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<BlockState>> BLOCK_STATE =
            DATA_SERIALIZERS.register("block_state", () -> BLOCK_STATE_SERIALIZER);

    public static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<Optional<BisonSaddleTier>>> SADDLE_TIER =
            DATA_SERIALIZERS.register("saddle_tier", () -> SADDLE_TIER_SERIALIZER);

    public static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<Optional<BisonArmorTier>>> ARMOR_TIER =
            DATA_SERIALIZERS.register("armor_tier", () -> ARMOR_TIER_SERIALIZER);

    public static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<Optional<Behavior<?>>>> BEHAVIOR =
            DATA_SERIALIZERS.register("behavior", () -> BEHAVIOR_SERIALIZER);

    private AvatarDataSerializers() {
    }

    public static void register(IEventBus modEventBus) {
        DATA_SERIALIZERS.register(modEventBus);
    }
}
