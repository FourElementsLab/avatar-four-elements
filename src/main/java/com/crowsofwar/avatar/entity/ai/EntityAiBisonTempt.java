package com.crowsofwar.avatar.entity.ai;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

public class EntityAiBisonTempt extends Goal {
    private final EntitySkyBison bison;
    private final double speed;
    @Nullable
    private Player temptingPlayer;

    public EntityAiBisonTempt(EntitySkyBison bison, double speed) {
        this.bison = bison;
        this.speed = speed;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private static boolean isTemptItem(ItemStack stack) {
        return stack.is(Items.APPLE) || stack.is(Items.WHEAT) || stack.is(Items.HAY_BLOCK);
    }

    @Override
    public boolean canUse() {
        if (this.bison.isOrderedToSit() || this.bison.isVehicle()) {
            return false;
        }
        this.temptingPlayer = this.bison.level().getNearestPlayer(this.bison, 10.0);
        if (this.temptingPlayer == null) {
            return false;
        }
        return isTemptItem(this.temptingPlayer.getMainHandItem()) || isTemptItem(this.temptingPlayer.getOffhandItem());
    }

    @Override
    public void tick() {
        if (this.temptingPlayer == null) {
            return;
        }
        this.bison.getLookControl().setLookAt(this.temptingPlayer, 30.0F, 30.0F);
        if (this.bison.distanceToSqr(this.temptingPlayer) > 9.0) {
            this.bison.getMoveControl().setWantedPosition(
                    this.temptingPlayer.getX(),
                    this.temptingPlayer.getY(),
                    this.temptingPlayer.getZ(),
                    this.speed
            );
        }
    }
}
