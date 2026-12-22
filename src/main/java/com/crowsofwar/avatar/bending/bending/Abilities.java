package com.crowsofwar.avatar.bending.bending;

import com.crowsofwar.avatar.util.data.Bender;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

public final class Abilities {
    private static final List<Ability> ABILITIES = new ArrayList<>();
    private static final Map<String, Ability> BY_NAME = new HashMap<>();

    private Abilities() {
    }

    public static void register(Ability ability) {
        if (BY_NAME.containsKey(ability.getName())) {
            return;
        }
        ABILITIES.add(ability);
        BY_NAME.put(ability.getName(), ability);
    }

    @Nullable
    public static Ability get(String name) {
        return name == null ? null : BY_NAME.get(name);
    }

    @Nullable
    public static BendingAi getAi(String name, Mob entity, Bender bender) {
        Ability ability = get(name);
        return ability != null ? ability.getAi(entity, bender) : null;
    }

    public static List<Ability> all() {
        return Collections.unmodifiableList(ABILITIES);
    }

    public static List<Ability> getAbilitiesToRegister(UUID elementId) {
        return ABILITIES.stream()
                .filter(a -> a.getBendingId().equals(elementId))
                .sorted(Comparator.comparingInt(Ability::getBaseTier))
                .toList();
    }
}
