package com.crowsofwar.avatar.bending.bending.earth.statctrls;

import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.earth.AbilityWall;
import com.crowsofwar.avatar.bending.bending.earth.Earthbending;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityFloatingBlock;
import com.crowsofwar.avatar.entity.EntityWall;
import com.crowsofwar.avatar.entity.EntityWallSegment;
import com.crowsofwar.avatar.entity.data.FloatingBlockBehavior;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class StatCtrlShootWall extends StatusControl {
    public StatCtrlShootWall() {
        super(22, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        BendingData data = ctx.getData();
        if (!data.hasBendingId(Earthbending.ID)) {
            return true;
        }
        if (level.isClientSide) {
            return false;
        }
        AbilityWall wallAbility = (AbilityWall) Abilities.get("wall");
        AbilityData abilityData = AbilityData.get(entity, "wall");
        if (wallAbility == null || abilityData == null) {
            return false;
        }

        EntityWall controlledWall = AvatarEntity.lookupControlledEntity(level, EntityWall.class, entity);
        if (controlledWall == null || controlledWall.getSegments().isEmpty()) {
            return false;
        }

        Vec3 eyePos = entity.getEyePosition();
        Vec3 look = entity.getLookAngle().normalize();
        Vec3 aimTarget = eyePos.add(look.scale(26.0));

        // Pick the segment closest to the player's aim ray (instead of a random side segment)
        List<EntityWallSegment> segments = controlledWall.getSegments();
        EntityWallSegment chosen = null;
        BlockState chosenState = Blocks.AIR.defaultBlockState();
        int chosenIdx = -1;
        double bestDot = -2.0;

        for (EntityWallSegment seg : segments) {
            if (seg == null || !seg.isAlive()) {
                continue;
            }
            int topIdx = -1;
            BlockState topState = Blocks.AIR.defaultBlockState();
            for (int j = seg.getSegmentHeight() - 1; j >= 0; j--) {
                BlockState s = seg.getBlock(j);
                if (!s.isAir()) {
                    topIdx = j;
                    topState = s;
                    break;
                }
            }
            if (topIdx < 0) {
                continue;
            }
            Vec3 segPos = new Vec3(seg.getX(), seg.getY() + topIdx + seg.getBlocksOffset(), seg.getZ());
            Vec3 toSeg = segPos.subtract(eyePos);
            double dot = toSeg.lengthSqr() > 0.001 ? toSeg.normalize().dot(look) : 1.0;
            if (dot > bestDot) {
                bestDot = dot;
                chosen = seg;
                chosenState = topState;
                chosenIdx = topIdx;
            }
        }

        if (chosen == null || chosenState.isAir()) {
            return false;
        }

        chosen.setBlock(chosenIdx, Blocks.AIR.defaultBlockState());

        EntityFloatingBlock floating = AvatarEntities.FLOATING_BLOCK.get().create(level);
        if (floating != null) {
            double spawnY = chosen.getY() + chosenIdx + chosen.getBlocksOffset() + 0.15;
            Vec3 spawnPos = new Vec3(chosen.getX() + look.x * 0.85, spawnY, chosen.getZ() + look.z * 0.85);
            Vec3 shotDir = aimTarget.subtract(spawnPos);
            if (shotDir.lengthSqr() < 0.01) {
                shotDir = look;
            } else {
                shotDir = shotDir.normalize();
            }

            floating.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            floating.setBlockState(chosenState);
            floating.setVelocity(shotDir.scale(1.85));
            floating.setFloatingBehavior(new FloatingBlockBehavior.Thrown());
            floating.setAbilityName("wall");
            floating.setTier(wallAbility.getCurrentTier(abilityData));
            Ability earthControl = Abilities.get("earth_control");
            float dmg = earthControl != null ? earthControl.getProperty(Ability.DAMAGE, abilityData, 5.0F) : 5.0F;
            floating.setDamage((float) (dmg * abilityData.getXpModifier() * abilityData.getDamageMult()));
            floating.setChiHit(wallAbility.getChiCost(abilityData) / 2.0F);
            floating.setOwner(entity);
            level.addFreshEntity(floating);

            if (level instanceof ServerLevel sl) {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, chosenState), spawnPos.x, spawnPos.y, spawnPos.z, 12, 0.25, 0.25, 0.25, 0.12);
                sl.sendParticles(ParticleTypes.POOF, spawnPos.x, spawnPos.y, spawnPos.z, 5, 0.18, 0.18, 0.18, 0.05);
            }
            entity.swing(InteractionHand.MAIN_HAND, true);
            level.playSound(null, chosen.blockPosition(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.0F, 0.85F);
            level.playSound(null, chosen.blockPosition(), SoundEvents.DISPENSER_LAUNCH, SoundSource.PLAYERS, 0.75F, 0.75F);
        }

        data.chi().consumeChi(wallAbility.getChiCost(abilityData) / 5.0F);
        if (entity instanceof Player player) {
            player.causeFoodExhaustion(wallAbility.getExhaustion(abilityData) / 5.0F);
        }
        abilityData.addBurnout(wallAbility.getBurnOut(abilityData) / 10.0F);
        return false;
    }
}
