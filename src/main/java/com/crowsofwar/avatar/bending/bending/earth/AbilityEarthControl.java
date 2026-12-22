package com.crowsofwar.avatar.bending.bending.earth;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.util.data.Bender;
import net.minecraft.world.entity.Mob;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityFloatingBlock;
import com.crowsofwar.avatar.entity.data.FloatingBlockBehavior;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class AbilityEarthControl extends Ability {
    public AbilityEarthControl() {
        super(Earthbending.ID, "earth_control");
        this.setBaseTier(1);
        this.requireRaytrace(10.0, false);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide) {
            return;
        }
        AbilityData abilityData = ctx.getAbilityData();
        int maxBlocks = abilityData.getLevel() >= 2 ? 2 : 1;
        List<EntityFloatingBlock> existing = level.getEntitiesOfClass(
                EntityFloatingBlock.class,
                entity.getBoundingBox().inflate(32.0),
                fb -> fb.getController() == entity
        );
        if (existing.size() >= maxBlocks) {
            return;
        }

        BlockPos pos = ctx.getLookPosI();
        if (pos == null || !Earthbending.isBendable(level, pos, level.getBlockState(pos), 2)) {
            pos = Earthbending.getClosestEarthbendableBlock(entity, ctx, RANGE, this, 2);
        }
        if (pos == null) {
            ctx.getBender().sendMessage("avatar.earthSourceFail");
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!Earthbending.isBendable(level, pos, state, 2)) {
            ctx.getBender().sendMessage("avatar.earthSourceFail");
            return;
        }
        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }

        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        EntityFloatingBlock fb = AvatarEntities.FLOATING_BLOCK.get().create(level);
        if (fb != null) {
            fb.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            fb.setOwner(entity);
            fb.setBlockState(state);
            fb.setAbilityName("earth_control");
            fb.setDamage((float) (this.getProperty(DAMAGE, ctx, 4.0F) * abilityData.getDamageMult() * abilityData.getXpModifier()));
            fb.setXp(this.getProperty(XP_HIT, ctx, 3.0F));
            fb.setPlaceId(existing.size());
            fb.setFloatingBehavior(new FloatingBlockBehavior.PlayerControlled());
            level.addFreshEntity(fb);
            ctx.getData().addStatusControl(StatusControlController.THROW_BLOCK);
            ctx.getData().addStatusControl(StatusControlController.PLACE_BLOCK);
            level.playSound(null, pos, state.getSoundType(level, pos, entity).getBreakSound(), SoundSource.PLAYERS, 1.0F, 0.9F);
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiEarthControl(this, entity, bender);
    }
}
