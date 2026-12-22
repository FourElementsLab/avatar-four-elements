package com.crowsofwar.avatar.bending.bending.earth;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.config.ConfigStats;
import com.crowsofwar.avatar.entity.EntityWall;
import com.crowsofwar.avatar.entity.EntityWallSegment;
import com.crowsofwar.avatar.entity.data.WallBehavior;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.AvatarUtils;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.Bender;
import net.minecraft.world.entity.Mob;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class AbilityWall extends Ability {
    public static final String WALL_REACH = "wallReach";
    public static final String SIZE_MIN = "sizeMin";
    public static final String SIZE_MAX = "sizeMax";
    public static final String MULTI_WALL = "multiWall";
    public static final String SHOOT_BLOCKS = "shootBlocks";
    public static final String SHOOT_WALLS = "shootWall";

    public AbilityWall() {
        super(Earthbending.ID, "wall");
        this.setBaseTier(3);
        this.setUtility(true);
        this.requireRaytrace(20.0, false);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        Bender bender = ctx.getBender();
        if (level == null || level.isClientSide || !bender.consumeChi(this.getChiCost(ctx))) {
            return;
        }

        Direction cardinal = entity.getDirection();
        BendingData data = ctx.getData();
        AbilityData abilityData = ctx.getAbilityData();

        int reach = Math.max(2, Math.round(this.getProperty(WALL_REACH, ctx, 3.0F)));
        int whMin = Math.max(1, this.getIntProperty(SIZE_MIN, ctx, 2));
        int whMax = Math.max(whMin + 1, this.getIntProperty(SIZE_MAX, ctx, 4));
        double mult = abilityData.getDamageMult() * abilityData.getXpModifier();
        whMin = Math.max(1, Math.min(6, (int) Math.round(whMin * mult)));
        whMax = Math.max(whMin + 1, Math.min(8, (int) Math.round(whMax * mult)));
        reach = Math.max(2, Math.min(10, (int) Math.round(reach * mult)));
        int wallHeight = Math.max(2, Math.min(EntityWallSegment.MAX_HEIGHT, whMax - 1));
        int wallWidth = Math.max(3, Math.min(9, whMax));

        Random random = new Random();
        boolean wallCreated;
        if (!this.getBooleanProperty(MULTI_WALL, ctx, false)) {
            wallCreated = createLinearWall(ctx, level, reach, cardinal, entity, whMin, whMax, wallHeight, wallWidth, random);
        } else {
            BlockPos wallPos = entity.blockPosition().below();
            wallPos = findGroundPos(level, wallPos, reach);
            if (!Earthbending.isBendable(level, wallPos, level.getBlockState(wallPos), 2)) {
                BlockPos closest = Earthbending.getClosestEarthbendableBlock(entity, ctx, WALL_REACH, this, 2);
                if (closest != null) {
                    wallPos = closest;
                }
            }
            wallCreated = !level.getBlockState(wallPos).isAir()
                    && createSurroundingWalls(ctx, level, wallPos, entity, whMin, whMax, wallHeight, wallWidth, random);
        }

        if (wallCreated) {
            abilityData.addXp(this.getProperty(XP_USE, ctx, 2.0F));
            data.addStatusControl(StatusControlController.DROP_WALL);
            data.addStatusControl(StatusControlController.PLACE_WALL);
            if (this.getBooleanProperty(SHOOT_BLOCKS, ctx, false)) {
                data.addStatusControl(StatusControlController.SHOOT_WALL);
            }
            if (this.getBooleanProperty(SHOOT_WALLS, ctx, false)) {
                data.addStatusControl(StatusControlController.PUSH_WALL);
            }
            entity.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            level.playSound(null, entity.blockPosition(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.2F, 0.75F);
        } else {
            bender.sendMessage("avatar.earthSourceFail");
        }
    }

    private BlockPos findGroundPos(Level level, BlockPos start, int maxDown) {
        BlockPos pos = start;
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof TallGrassBlock) {
            pos = pos.below();
            state = level.getBlockState(pos);
        } else if (state.getBlock() instanceof DoublePlantBlock) {
            pos = pos.below(2);
            state = level.getBlockState(pos);
        }
        if (state.isAir() || !Earthbending.isBendable(level, pos, state, 2)) {
            for (int i = 0; i <= maxDown; i++) {
                BlockPos down = pos.below(i);
                BlockState downState = level.getBlockState(down);
                if (!downState.isAir()) {
                    return down;
                }
            }
        }
        return pos;
    }

    private boolean createLinearWall(
            AbilityContext ctx, Level level, int reach, Direction cardinal,
            LivingEntity entity, int whMin, int whMax, int height, int width, Random random) {
        BlockPos entityPos = entity.blockPosition().below();
        BlockPos lookPos;
        if (ctx.isLookingAtBlock() && ctx.getLookPosI() != null
                && ctx.getLookPosI().distSqr(entityPos) >= 4.0
                && ctx.getLookPosI().distSqr(entityPos) <= (double) reach * reach) {
            lookPos = ctx.getLookPosI();
        } else {
            lookPos = entityPos.relative(cardinal, Math.max(2, Math.min(reach, 3)));
        }

        lookPos = findGroundPos(level, lookPos, reach);
        if (!Earthbending.isBendable(level, lookPos, level.getBlockState(lookPos), 2)) {
            BlockPos closest = Earthbending.getClosestEarthbendableBlock(entity, ctx, WALL_REACH, this, 2);
            if (closest != null) {
                lookPos = closest;
            }
        }
        return createWall(ctx, level, lookPos, cardinal, entity, whMin, whMax, height, width, random);
    }

    private boolean createSurroundingWalls(
            AbilityContext ctx, Level level, BlockPos centerPos,
            LivingEntity entity, int whMin, int whMax, int height, int width, Random random) {
        boolean w0 = createWall(ctx, level, findGroundPos(level, centerPos.relative(Direction.EAST, 3), 4), Direction.EAST, entity, whMin, whMax, height, width, random);
        boolean w1 = createWall(ctx, level, findGroundPos(level, centerPos.relative(Direction.NORTH, 3), 4), Direction.NORTH, entity, whMin, whMax, height, width, random);
        boolean w2 = createWall(ctx, level, findGroundPos(level, centerPos.relative(Direction.SOUTH, 3), 4), Direction.SOUTH, entity, whMin, whMax, height, width, random);
        boolean w3 = createWall(ctx, level, findGroundPos(level, centerPos.relative(Direction.WEST, 3), 4), Direction.WEST, entity, whMin, whMax, height, width, random);
        return w0 || w1 || w2 || w3;
    }

    private boolean createWall(
            AbilityContext ctx, Level level, BlockPos wallPos, Direction direction,
            LivingEntity entity, int whMin, int whMax, int height, int width, Random random) {
        BlockState centerState = level.getBlockState(wallPos);
        boolean centerValid = Earthbending.isBendable(level, wallPos, centerState, 2)
                || ConfigStats.INSTANCE.isBlockInList(centerState.getBlock(), ConfigStats.INSTANCE.plantBendableBlocks.get());
        if (!centerValid) {
            return false;
        }

        EntityWall wall = AvatarEntities.WALL.get().create(level);
        if (wall == null) {
            return false;
        }
        wall.setPos(wallPos.getX() + 0.5, wallPos.getY(), wallPos.getZ() + 0.5);
        wall.setOwner(entity);
        wall.setDirection(direction);
        wall.setTier(this.getCurrentTier(ctx));
        level.addFreshEntity(wall);

        boolean anySegmentSpawned = false;
        int halfWidth = width / 2;

        for (int i = 0; i < width; i++) {
            int segTargetHeight = Math.min(height, AvatarUtils.getRandomNumberInRange(Math.max(2, whMin), Math.max(2, height)));
            int horizMod = i - halfWidth;
            int x = wallPos.getX() + (direction == Direction.NORTH || direction == Direction.SOUTH ? horizMod : 0);
            int z = wallPos.getZ() + (direction == Direction.EAST || direction == Direction.WEST ? horizMod : 0);
            int yBottom = wallPos.getY() - (height - 1);

            EntityWallSegment seg = AvatarEntities.WALL_SEGMENT.get().create(level);
            if (seg == null) {
                continue;
            }
            seg.attachToWall(wall);
            seg.setDirection(direction);
            seg.setOwner(entity);
            seg.setAbilityName("wall");
            seg.setSegmentHeight(height);
            seg.setBehavior(new WallBehavior.Rising());
            seg.setTier(this.getCurrentTier(ctx));

            boolean dontBreakMore = false;
            int lowestNonAirJ = height;
            int blockCount = 0;

            for (int j = height - 1; j >= 0; j--) {
                BlockPos pos = new BlockPos(x, yBottom + j, z);
                BlockState state = level.getBlockState(pos);
                boolean bendable = Earthbending.isBendable(level, pos, state, 2);

                if (!bendable || dontBreakMore) {
                    seg.setBlock(j, Blocks.AIR.defaultBlockState());
                    dontBreakMore = true;
                } else {
                    seg.setBlock(j, state);
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    lowestNonAirJ = j;
                    blockCount++;
                    if (blockCount >= segTargetHeight && j < height - 1 && random.nextDouble() < 0.35) {
                        dontBreakMore = true;
                    }
                }
            }

            if (blockCount == 0) {
                continue;
            }

            int startY = yBottom + lowestNonAirJ;
            seg.setBlocksOffset(-lowestNonAirJ);
            seg.setBoxHeight((float) (height - lowestNonAirJ));
            Vec3 spawnPos = new Vec3(x + 0.5, startY, z + 0.5);
            seg.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            seg.setInitialPos(spawnPos);
            level.addFreshEntity(seg);
            anySegmentSpawned = true;
        }

        if (!anySegmentSpawned) {
            wall.discard();
            return false;
        }
        return true;
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiWall(this, entity, bender);
    }
}
