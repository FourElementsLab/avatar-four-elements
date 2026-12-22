package com.crowsofwar.avatar.common.triggers;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

public class LevelAbilityTrigger extends SimpleCriterionTrigger<LevelAbilityTrigger.TriggerInstance> {
    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, String abilityName, int oldLevel, int newLevel) {
        this.trigger(player, instance -> instance.matches(abilityName, oldLevel, newLevel));
    }

    public record TriggerInstance(
            Optional<ContextAwarePredicate> player,
            Optional<String> ability,
            Optional<Integer> minLevel
    ) implements SimpleCriterionTrigger.SimpleInstance {

        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
                Codec.STRING.optionalFieldOf("ability").forGetter(TriggerInstance::ability),
                Codec.INT.optionalFieldOf("level").forGetter(TriggerInstance::minLevel)
        ).apply(instance, TriggerInstance::new));

        public boolean matches(String abilityName, int oldLevel, int newLevel) {
            boolean abilityMatches = this.ability.isEmpty() || this.ability.get().equalsIgnoreCase(abilityName);
            boolean levelMatches = this.minLevel.isEmpty() || newLevel >= this.minLevel.get();
            return abilityMatches && levelMatches && newLevel > oldLevel;
        }
    }
}
