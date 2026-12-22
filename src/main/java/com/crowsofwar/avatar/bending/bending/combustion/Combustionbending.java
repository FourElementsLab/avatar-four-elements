package com.crowsofwar.avatar.bending.bending.combustion;

import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.fire.Firebending;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class Combustionbending extends BendingStyle {
    public static final UUID ID = BendingStyleIds.COMBUSTION;

    public Combustionbending() {
        super(Firebending.ID);
    }

    @Override
    public String getName() {
        return "combustionbending";
    }

    @Override
    public UUID getId() {
        return ID;
    }

    @Override
    public int getTextColour() {
        return 0x555555;
    }

    @Override
    public ChatFormatting getTextFormattingColour() {
        return ChatFormatting.DARK_GRAY;
    }

    @Override
    public SoundEvent getRadialMenuSound() {
        return SoundEvents.GENERIC_EXPLODE.value();
    }
}
