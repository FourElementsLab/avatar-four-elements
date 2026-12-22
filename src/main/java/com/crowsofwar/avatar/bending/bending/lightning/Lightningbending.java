package com.crowsofwar.avatar.bending.bending.lightning;

import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.fire.Firebending;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class Lightningbending extends BendingStyle {
    public static final UUID ID = BendingStyleIds.LIGHTNING;

    public Lightningbending() {
        super(Firebending.ID);
    }

    @Override
    public String getName() {
        return "lightningbending";
    }

    @Override
    public UUID getId() {
        return ID;
    }

    @Override
    public int getTextColour() {
        return 0x55FFFF;
    }

    @Override
    public ChatFormatting getTextFormattingColour() {
        return ChatFormatting.AQUA;
    }

    @Override
    public SoundEvent getRadialMenuSound() {
        return SoundEvents.LIGHTNING_BOLT_THUNDER;
    }
}
