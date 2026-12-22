package com.crowsofwar.avatar.common.triggers;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

public class AbilityUnlockTrigger extends SimpleCriterionTrigger<AbilityUnlockTrigger.TriggerInstance> {
    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, String abilityName) {
        this.trigger(player, instance -> instance.matches(abilityName));
    }

    public record TriggerInstance(
            Optional<ContextAwarePredicate> player,
            Optional<String> ability
    ) implements SimpleCriterionTrigger.SimpleInstance {

        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
                Codec.STRING.optionalFieldOf("ability").forGetter(TriggerInstance::ability)
        ).apply(instance, TriggerInstance::new));

        public boolean matches(String abilityName) {
            return this.ability.isEmpty() || this.ability.get().equalsIgnoreCase(abilityName);
        }
    }
}
