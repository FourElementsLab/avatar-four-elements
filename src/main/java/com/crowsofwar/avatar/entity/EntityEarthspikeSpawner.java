package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class EntityEarthspikeSpawner extends EntityOffensive {
    private int maxTicks = 40;
    private float spikeSize = 1.0F;

    public EntityEarthspikeSpawner(EntityType<? extends EntityEarthspikeSpawner> type, Level level) {
        super(type, level);
        this.setAbilityName("earth_spikes");
        this.setElement(BendingStyleIds.EARTH);
        this.setDamageTypeKey(AvatarDamageSource.EARTHSPIKE);
        this.setPierces(true);
    }

    public int getMaxTicks() {
        return this.maxTicks;
    }

    public void setMaxTicks(int maxTicks) {
        this.maxTicks = maxTicks;
        this.setLifeTime(maxTicks);
    }

    public float getSpikeSize() {
        return this.spikeSize;
    }

    public void setSpikeSize(float spikeSize) {
        this.spikeSize = spikeSize;
    }
}
