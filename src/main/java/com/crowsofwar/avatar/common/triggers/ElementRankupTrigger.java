package com.crowsofwar.avatar.common.triggers;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

public class ElementRankupTrigger extends SimpleCriterionTrigger<ElementRankupTrigger.TriggerInstance> {
    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, String elementName, int oldRank, int newRank) {
        this.trigger(player, instance -> instance.matches(elementName, oldRank, newRank));
    }

    public record TriggerInstance(
            Optional<ContextAwarePredicate> player,
            Optional<String> element,
            Optional<Integer> minRank
    ) implements SimpleCriterionTrigger.SimpleInstance {

        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
                Codec.STRING.optionalFieldOf("element").forGetter(TriggerInstance::element),
                Codec.INT.optionalFieldOf("rank").forGetter(TriggerInstance::minRank)
        ).apply(instance, TriggerInstance::new));

        public boolean matches(String elementName, int oldRank, int newRank) {
            boolean elementMatches = this.element.isEmpty() || this.element.get().equalsIgnoreCase(elementName);
            boolean rankMatches = this.minRank.isEmpty() || newRank >= this.minRank.get();
            return elementMatches && rankMatches && newRank > oldRank;
        }
    }
}
