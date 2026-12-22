package com.crowsofwar.avatar.bending.bending.water;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class Waterbending extends BendingStyle {
    public static final UUID ID = BendingStyleIds.WATER;

    /**
     * Returns true when the player has unlocked Waterbending and mastered all base
     * Waterbending abilities to Level IV (MAX_LEVEL), unlocking the "Water from Thin Air" passive.
     */
    public static boolean hasMasteredWaterbending(BendingData data) {
        if (data == null || !data.hasBendingId(ID)) {
            return false;
        }
        BendingStyle waterStyle = BendingStyles.get(ID);
        if (waterStyle == null) {
            return false;
        }
        List<Ability> abilities = waterStyle.getAllAbilities();
        if (abilities.isEmpty()) {
            return false;
        }
        for (Ability ability : abilities) {
            AbilityData ad = data.getAbilityData(ability.getName());
            if (ad.isLocked() || ad.getLevel() < AbilityData.MAX_LEVEL) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String getName() {
        return "waterbending";
    }

    @Override
    public UUID getId() {
        return ID;
    }

    @Override
    public int getTextColour() {
        return 0x3399FF;
    }

    @Override
    public ChatFormatting getTextFormattingColour() {
        return ChatFormatting.BLUE;
    }

    @Override
    public SoundEvent getRadialMenuSound() {
        return SoundEvents.GENERIC_SPLASH;
    }
}
