package com.crowsofwar.avatar.bending.bending.air;

import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class Airbending extends BendingStyle {
    public static final UUID ID = BendingStyleIds.AIR;

    @Override
    public String getName() {
        return "airbending";
    }

    @Override
    public UUID getId() {
        return ID;
    }

    @Override
    public int getTextColour() {
        return 0xFFFFFF;
    }

    @Override
    public ChatFormatting getTextFormattingColour() {
        return ChatFormatting.WHITE;
    }

    @Override
    public SoundEvent getRadialMenuSound() {
        return SoundEvents.ELYTRA_FLYING;
    }
}
