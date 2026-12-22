package com.crowsofwar.avatar.bending.bending.blood;

import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.water.Waterbending;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class Bloodbending extends BendingStyle {
    public static final UUID ID = BendingStyleIds.BLOOD;

    public Bloodbending() {
        super(Waterbending.ID);
    }

    @Override
    public String getName() {
        return "bloodbending";
    }

    @Override
    public UUID getId() {
        return ID;
    }

    @Override
    public int getTextColour() {
        return 0x990F1E;
    }

    @Override
    public ChatFormatting getTextFormattingColour() {
        return ChatFormatting.DARK_RED;
    }

    @Override
    public SoundEvent getRadialMenuSound() {
        return SoundEvents.WARDEN_HEARTBEAT;
    }
}
