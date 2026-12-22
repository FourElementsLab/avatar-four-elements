package com.crowsofwar.avatar.bending.bending.spirit;

import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.air.Airbending;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class Spiritbending extends BendingStyle {
    public static final UUID ID = BendingStyleIds.SPIRIT;

    public Spiritbending() {
        super(Airbending.ID);
    }

    @Override
    public String getName() {
        return "spiritbending";
    }

    @Override
    public UUID getId() {
        return ID;
    }

    @Override
    public int getTextColour() {
        return 0x66E6FF;
    }

    @Override
    public ChatFormatting getTextFormattingColour() {
        return ChatFormatting.AQUA;
    }

    @Override
    public SoundEvent getRadialMenuSound() {
        return SoundEvents.BEACON_AMBIENT;
    }
}
