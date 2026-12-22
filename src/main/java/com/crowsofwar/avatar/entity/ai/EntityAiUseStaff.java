package com.crowsofwar.avatar.entity.ai;

import com.crowsofwar.avatar.entity.mob.EntityHumanBender;
import com.crowsofwar.avatar.registry.AvatarItems;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;

public class EntityAiUseStaff extends Goal {
    private final EntityHumanBender bender;
    private int cooldown = 0;

    public EntityAiUseStaff(EntityHumanBender bender) {
        this.bender = bender;
        this.setFlags(EnumSet.of(Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.bender.getTarget();
        ItemStack held = this.bender.getMainHandItem();
        boolean hasGlider = held.is(AvatarItems.BASIC_GLIDER.get()) || held.is(AvatarItems.MASTER_GLIDER.get());
        return hasGlider && target != null && target.isAlive() && this.bender.distanceToSqr(target) <= 36.0;
    }

    @Override
    public void tick() {
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }
        LivingEntity target = this.bender.getTarget();
        if (target != null) {
            this.bender.getLookControl().setLookAt(target, 30.0F, 30.0F);
            this.cooldown = 40;
        }
    }
}
