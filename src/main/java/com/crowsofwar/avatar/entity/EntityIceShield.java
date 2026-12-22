package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.IWaterEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class EntityIceShield extends EntityShield implements IWaterEntity {
    private boolean pitchYawLocked = false;

    public EntityIceShield(EntityType<? extends EntityIceShield> type, Level level) {
        super(type, level);
        this.setAbilityName("ice_burst");
        this.setElement(BendingStyleIds.ICE);
    }

    public boolean isPitchYawLocked() {
        return this.pitchYawLocked;
    }

    public void setPitchYawLocked(boolean pitchYawLocked) {
        this.pitchYawLocked = pitchYawLocked;
    }
}
