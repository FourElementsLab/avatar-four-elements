package com.crowsofwar.avatar.bending.bending.energy;

import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Ancient Energybending bestowed by the Lion Turtle.
 * Standalone top-level bending style unlocked at the Lion Turtle Ancient Energy Altar.
 */
public class Energybending extends BendingStyle {
    public static final UUID ID = BendingStyleIds.ENERGY;

    public Energybending() {
        super(null);
    }

    @Override
    public String getName() {
        return "energybending";
    }

    @Override
    public UUID getId() {
        return ID;
    }

    @Override
    public int getTextColour() {
        return 0x80F0FF;
    }

    @Override
    public ChatFormatting getTextFormattingColour() {
        return ChatFormatting.AQUA;
    }

    @Override
    public SoundEvent getRadialMenuSound() {
        return SoundEvents.BEACON_ACTIVATE;
    }
}
