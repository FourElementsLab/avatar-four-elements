package com.crowsofwar.avatar.common.triggers;

import com.crowsofwar.avatar.Avatar;
import java.util.function.Supplier;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AvatarTriggers {
    public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS =
            DeferredRegister.create(Registries.TRIGGER_TYPE, Avatar.MODID);

    public static final Supplier<UnlockBendingTrigger> UNLOCK_ELEMENT =
            TRIGGERS.register("unlock_bending", UnlockBendingTrigger::new);

    public static final Supplier<LevelAbilityTrigger> ABILITY_LEVEL =
            TRIGGERS.register("level_ability", LevelAbilityTrigger::new);

    public static final Supplier<UseAbilityTrigger> ABILITY_USE =
            TRIGGERS.register("use_ability", UseAbilityTrigger::new);

    public static final Supplier<ElementRankupTrigger> ELEMENT_RANK =
            TRIGGERS.register("rankup_bending", ElementRankupTrigger::new);

    public static final Supplier<AbilityUnlockTrigger> UNLOCK_ABILITY =
            TRIGGERS.register("unlock_ability", AbilityUnlockTrigger::new);

    private AvatarTriggers() {
    }

    public static void register(IEventBus modEventBus) {
        TRIGGERS.register(modEventBus);
    }
}
