package com.crowsofwar.avatar.bending.bending.plant;

import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.water.Waterbending;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Waterbending sub-element: Plantbending (Foggy Swamp Style).
 */
public class Plantbending extends BendingStyle {
    public static final UUID ID = BendingStyleIds.PLANT;

    public Plantbending() {
        super(Waterbending.ID);
    }

    @Override
    public String getName() {
        return "plantbending";
    }

    @Override
    public UUID getId() {
        return ID;
    }

    @Override
    public int getTextColour() {
        return 0x38D96C;
    }

    @Override
    public ChatFormatting getTextFormattingColour() {
        return ChatFormatting.GREEN;
    }

    @Override
    public SoundEvent getRadialMenuSound() {
        return SoundEvents.AZALEA_LEAVES_PLACE;
    }
}
