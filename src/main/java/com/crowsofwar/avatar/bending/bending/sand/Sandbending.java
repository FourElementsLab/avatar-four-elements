package com.crowsofwar.avatar.bending.bending.sand;

import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.earth.Earthbending;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class Sandbending extends BendingStyle {
    public static final UUID ID = BendingStyleIds.SAND;

    public Sandbending() {
        super(Earthbending.ID);
    }

    @Override
    public String getName() {
        return "sandbending";
    }

    @Override
    public UUID getId() {
        return ID;
    }

    @Override
    public int getTextColour() {
        return 0xE6C27A;
    }

    @Override
    public ChatFormatting getTextFormattingColour() {
        return ChatFormatting.GOLD;
    }

    @Override
    public SoundEvent getRadialMenuSound() {
        return SoundEvents.SAND_BREAK;
    }
}
