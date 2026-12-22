package com.crowsofwar.avatar.bending.bending.lava;

import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.earth.Earthbending;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class Lavabending extends BendingStyle {
    public static final UUID ID = BendingStyleIds.LAVA;

    public Lavabending() {
        super(Earthbending.ID);
    }

    @Override
    public String getName() {
        return "lavabending";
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
        return ChatFormatting.GOLD;
    }

    @Override
    public SoundEvent getRadialMenuSound() {
        return SoundEvents.LAVA_POP;
    }
}
