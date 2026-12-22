package com.crowsofwar.avatar.registry;

import com.crowsofwar.avatar.Avatar;
import com.mojang.serialization.Codec;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AvatarDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Avatar.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> BOUND_BISON =
            DATA_COMPONENTS.registerComponentType(
                    "bound_bison",
                    builder -> builder.persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WATER_LEVEL =
            DATA_COMPONENTS.registerComponentType(
                    "water_level",
                    builder -> builder.persistent(ExtraCodecs.intRange(0, 5)).networkSynchronized(ByteBufCodecs.VAR_INT)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SCROLL_TIER =
            DATA_COMPONENTS.registerComponentType(
                    "scroll_tier",
                    builder -> builder.persistent(ExtraCodecs.intRange(1, 7)).networkSynchronized(ByteBufCodecs.VAR_INT)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> GLIDER_DEPLOYED =
            DATA_COMPONENTS.registerComponentType(
                    "glider_deployed",
                    builder -> builder.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> GLIDER_UPGRADED =
            DATA_COMPONENTS.registerComponentType(
                    "glider_upgraded",
                    builder -> builder.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL)
            );

    private AvatarDataComponents() {
    }

    public static void register(IEventBus modEventBus) {
        DATA_COMPONENTS.register(modEventBus);
    }
}
