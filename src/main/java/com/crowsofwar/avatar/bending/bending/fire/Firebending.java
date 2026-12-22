package com.crowsofwar.avatar.bending.bending.fire;

import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class Firebending extends BendingStyle {
    public static final UUID ID = BendingStyleIds.FIRE;

    @Override
    public String getName() {
        return "firebending";
    }

    @Override
    public UUID getId() {
        return ID;
    }

    @Override
    public int getTextColour() {
        return 0xFF4500;
    }

    @Override
    public ChatFormatting getTextFormattingColour() {
        return ChatFormatting.RED;
    }

    @Override
    public SoundEvent getRadialMenuSound() {
        return SoundEvents.FIRE_AMBIENT;
    }
}
