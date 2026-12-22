package com.crowsofwar.avatar.bending.bending;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.Nullable;

public abstract class BendingStyle {
    public static final Random RANDOM = new Random();

    private final List<Ability> abilities = new ArrayList<>();
    @Nullable
    private final UUID parentBendingId;

    protected BendingStyle() {
        this(null);
    }

    protected BendingStyle(@Nullable UUID parentBendingId) {
        this.parentBendingId = parentBendingId;
    }

    public void registerAbilities() {
        this.abilities.clear();
        for (Ability ability : Abilities.getAbilitiesToRegister(this.getId())) {
            this.addAbility(ability);
        }
    }

    public boolean canEntityUse() {
        return true;
    }

    protected void addAbility(String abilityName) {
        Ability ability = Abilities.get(abilityName);
        if (ability != null && !this.abilities.contains(ability)) {
            this.abilities.add(ability);
        }
    }

    protected void addAbility(Ability ability) {
        if (ability != null && !this.abilities.contains(ability)) {
            this.abilities.add(ability);
        }
    }

    public abstract String getName();

    public abstract UUID getId();

    public int getTextColour() {
        return 0xFFFFFF;
    }

    public ChatFormatting getTextFormattingColour() {
        return ChatFormatting.WHITE;
    }

    public byte getNetworkId() {
        return BendingStyles.getNetworkId(this.getId());
    }

    public List<Ability> getAllAbilities() {
        return Collections.unmodifiableList(this.abilities);
    }

    public boolean isSpecialtyBending() {
        return this.parentBendingId != null;
    }

    public boolean isParentBending() {
        return this.parentBendingId == null;
    }

    public SoundEvent getRadialMenuSound() {
        return SoundEvents.UI_BUTTON_CLICK.value();
    }

    @Nullable
    public UUID getParentBendingId() {
        return this.parentBendingId;
    }
}
