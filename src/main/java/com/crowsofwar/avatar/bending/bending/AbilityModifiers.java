package com.crowsofwar.avatar.bending.bending;

import java.util.UUID;

public final class AbilityModifiers {
    public static final AbilityModifier CONFIG_MODIFIER =
            new AbilityModifier(UUID.fromString("4c29f8a1-8e4c-4c31-91f2-11a7c4590001"));
    public static final AbilityModifier STAFF_MODIFIER =
            new AbilityModifier(UUID.fromString("4c29f8a1-8e4c-4c31-91f2-11a7c4590002"));
    public static final AbilityModifier POWER_RATING_MODIFIER =
            new AbilityModifier(UUID.fromString("4c29f8a1-8e4c-4c31-91f2-11a7c4590003"));

    private AbilityModifiers() {
    }

    public static void init() {
        STAFF_MODIFIER.addProperty(Ability.CHI_COST, 0.875F);
        STAFF_MODIFIER.addProperty(Ability.COOLDOWN, 0.875F);
    }
}
