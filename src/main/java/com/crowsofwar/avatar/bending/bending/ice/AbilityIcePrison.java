package com.crowsofwar.avatar.bending.bending.ice;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityIcePrison;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.Raytrace;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.shapes.VoxelShape;

public class AbilityIcePrison extends Ability {
    public AbilityIcePrison() {
        super(Icebending.ID, "ice_prison");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide) {
            return;
        }
        Entity target = Raytrace.getTargetEntity(entity, 12.0, e -> e instanceof LivingEntity);
        if (!(target instanceof LivingEntity living)) {
            return;
        }
        if (!ctx.consumeWater(2) || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityIcePrison prison = AvatarEntities.ICE_PRISON.get().create(level);
        if (prison != null) {
            double spawnY = findFloorY(level, living.getX(), living.getY(), living.getZ());
            prison.setPos(living.getX(), spawnY, living.getZ());
            prison.setOwner(entity);
            prison.setImprisoned(living);
            int duration = this.getIntProperty(DURATION, ctx, 80);
            prison.setMaxImprisonedTime(duration);
            prison.setImprisonedTime(duration);
            level.addFreshEntity(prison);
        }
    }

    private static double findFloorY(Level level, double x, double y, double z) {
        BlockPos start = BlockPos.containing(x, y - 0.05, z);
        for (int dy = 0; dy <= 3; dy++) {
            BlockPos check = start.below(dy);
            VoxelShape shape = level.getBlockState(check).getCollisionShape(level, check);
            if (!shape.isEmpty()) {
                return check.getY() + shape.max(Direction.Axis.Y);
            }
        }
        return y;
    }
}
