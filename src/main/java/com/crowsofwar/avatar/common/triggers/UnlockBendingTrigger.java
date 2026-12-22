package com.crowsofwar.avatar.common.triggers;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

public class UnlockBendingTrigger extends SimpleCriterionTrigger<UnlockBendingTrigger.TriggerInstance> {
    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, String elementName) {
        this.trigger(player, instance -> instance.matches(elementName));
    }

    public record TriggerInstance(
            Optional<ContextAwarePredicate> player,
            Optional<String> element
    ) implements SimpleCriterionTrigger.SimpleInstance {

        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
                Codec.STRING.optionalFieldOf("element").forGetter(TriggerInstance::element)
        ).apply(instance, TriggerInstance::new));

        public boolean matches(String elementName) {
            return this.element.isEmpty() || this.element.get().equalsIgnoreCase(elementName);
        }
    }
}
