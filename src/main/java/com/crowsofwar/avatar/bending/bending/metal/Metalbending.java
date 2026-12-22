package com.crowsofwar.avatar.bending.bending.metal;

import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.earth.Earthbending;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class Metalbending extends BendingStyle {
    public static final UUID ID = BendingStyleIds.METAL;

    public Metalbending() {
        super(Earthbending.ID);
    }

    @Override
    public String getName() {
        return "metalbending";
    }

    @Override
    public UUID getId() {
        return ID;
    }

    @Override
    public int getTextColour() {
        return 0xA0B0B8;
    }

    @Override
    public ChatFormatting getTextFormattingColour() {
        return ChatFormatting.GRAY;
    }

    @Override
    public SoundEvent getRadialMenuSound() {
        return SoundEvents.ANVIL_PLACE;
    }
}
