package com.crowsofwar.avatar.bending.bending.ice;

import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.water.Waterbending;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class Icebending extends BendingStyle {
    public static final UUID ID = BendingStyleIds.ICE;

    public Icebending() {
        super(Waterbending.ID);
    }

    @Override
    public String getName() {
        return "icebending";
    }

    @Override
    public UUID getId() {
        return ID;
    }

    @Override
    public int getTextColour() {
        return 0x66FFFF;
    }

    @Override
    public ChatFormatting getTextFormattingColour() {
        return ChatFormatting.DARK_AQUA;
    }

    @Override
    public SoundEvent getRadialMenuSound() {
        return SoundEvents.GLASS_BREAK;
    }
}
