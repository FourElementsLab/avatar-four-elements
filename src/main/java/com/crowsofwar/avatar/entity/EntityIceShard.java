package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.IWaterEntity;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class EntityIceShard extends EntityOffensive implements IWaterEntity {
    public EntityIceShard(EntityType<? extends EntityIceShard> type, Level level) {
        super(type, level);
        this.setAbilityName("ice_burst");
        this.setElement(BendingStyleIds.ICE);
        this.setDamageTypeKey(AvatarDamageSource.ICE_SHARD);
    }
}
