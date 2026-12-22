package com.crowsofwar.avatar.entity.ai;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;

public class EntityAiBisonEatGrass extends Goal {
    private final EntitySkyBison bison;
    private int eatTicks = 0;

    public EntityAiBisonEatGrass(EntitySkyBison bison) {
        this.bison = bison;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.bison.isFlying() || this.bison.isOrderedToSit() || this.bison.isVehicle() || this.bison.getRandom().nextInt(200) != 0) {
            return false;
        }
        BlockPos below = this.bison.blockPosition().below();
        return this.bison.level().getBlockState(below).is(Blocks.GRASS_BLOCK);
    }

    @Override
    public void start() {
        this.eatTicks = 40;
        this.bison.getNavigation().stop();
    }

    @Override
    public boolean canContinueToUse() {
        return this.eatTicks > 0 && !this.bison.isOrderedToSit() && !this.bison.isVehicle();
    }

    @Override
    public void tick() {
        this.eatTicks--;
        if (this.eatTicks == 4 && !this.bison.level().isClientSide) {
            BlockPos below = this.bison.blockPosition().below();
            if (this.bison.level().getBlockState(below).is(Blocks.GRASS_BLOCK)) {
                this.bison.level().setBlock(below, Blocks.DIRT.defaultBlockState(), 2);
                this.bison.getCondition().addFoodPoints(4.0F);
                this.bison.heal(2.0F);
            }
        }
    }
}
