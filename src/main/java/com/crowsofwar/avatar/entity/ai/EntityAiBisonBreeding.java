package com.crowsofwar.avatar.entity.ai;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import com.crowsofwar.avatar.registry.AvatarEntities;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

public class EntityAiBisonBreeding extends Goal {
    private final EntitySkyBison bison;
    @Nullable
    private EntitySkyBison mate;
    private int breedTicks = 0;

    public EntityAiBisonBreeding(EntitySkyBison bison) {
        this.bison = bison;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!this.bison.isInLove()) {
            return false;
        }
        List<EntitySkyBison> nearby = this.bison.level().getEntitiesOfClass(
                EntitySkyBison.class,
                this.bison.getBoundingBox().inflate(12.0),
                other -> other != this.bison && other.isInLove()
        );
        if (nearby.isEmpty()) {
            return false;
        }
        this.mate = nearby.get(0);
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return this.mate != null && this.mate.isAlive() && this.mate.isInLove() && this.breedTicks < 60;
    }

    @Override
    public void stop() {
        this.mate = null;
        this.breedTicks = 0;
    }

    @Override
    public void tick() {
        if (this.mate == null) {
            return;
        }
        this.bison.getLookControl().setLookAt(this.mate, 10.0F, this.bison.getMaxHeadXRot());
        this.bison.getNavigation().moveTo(this.mate, 1.0);
        this.breedTicks++;
        if (this.breedTicks >= 60 && this.bison.distanceToSqr(this.mate) < 16.0 && !this.bison.level().isClientSide) {
            EntitySkyBison baby = AvatarEntities.SKY_BISON.get().create(this.bison.level());
            if (baby != null) {
                baby.moveTo(this.bison.getX(), this.bison.getY(), this.bison.getZ(), 0.0F, 0.0F);
                baby.setOwnerUUID(this.bison.getOwnerUUID());
                this.bison.level().addFreshEntity(baby);
            }
            this.bison.setLoveTicks(0);
            this.mate.setLoveTicks(0);
        }
    }
}
