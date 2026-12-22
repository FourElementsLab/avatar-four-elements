package com.crowsofwar.avatar.util.command;

import com.crowsofwar.avatar.Avatar;
import java.util.function.Supplier;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import net.minecraft.commands.synchronization.SingletonArgumentInfo;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AvatarArgumentTypes {
    public static final DeferredRegister<ArgumentTypeInfo<?, ?>> ARGUMENT_TYPES =
            DeferredRegister.create(Registries.COMMAND_ARGUMENT_TYPE, Avatar.MODID);

    public static final Supplier<ArgumentTypeInfo<ArgumentAbility, ?>> ABILITY = ARGUMENT_TYPES.register(
            "ability",
            () -> ArgumentTypeInfos.registerByClass(ArgumentAbility.class, SingletonArgumentInfo.contextFree(ArgumentAbility::ability))
    );

    public static final Supplier<ArgumentTypeInfo<ArgumentBendingController, ?>> BENDING = ARGUMENT_TYPES.register(
            "bending",
            () -> ArgumentTypeInfos.registerByClass(ArgumentBendingController.class, SingletonArgumentInfo.contextFree(ArgumentBendingController::bending))
    );

    private AvatarArgumentTypes() {
    }

    public static void register(IEventBus modEventBus) {
        ARGUMENT_TYPES.register(modEventBus);
    }
}
