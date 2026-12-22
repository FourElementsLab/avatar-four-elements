package com.crowsofwar.avatar.bending.bending.earth;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.AvatarWorldData;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class AbilityMining extends Ability {
    private static final String MINING_DELAY = "miningDelay";
    private static final String MINE_ORES = "oreVein";
    private static final String FORTUNE = "fortune";

    public AbilityMining() {
        super(Earthbending.ID, "mine_blocks");
        this.setBaseTier(1);
        this.setUtility(true);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        Bender bender = ctx.getBender();
        if (level == null || level.isClientSide || !bender.consumeChi(this.getChiCost(ctx))) {
            return;
        }
        LivingEntity entity = ctx.getBenderEntity();
        AbilityData abilityData = ctx.getAbilityData();

        Vec3 look = entity.getLookAngle();
        int dx = (int) Math.round(look.x);
        int dy = (int) Math.round(look.y);
        int dz = (int) Math.round(look.z);
        if (dx == 0 && dy == 0 && dz == 0) {
            Direction d = entity.getDirection();
            dx = d.getStepX();
            dz = d.getStepZ();
        }

        float maxRange = this.getProperty(RANGE, ctx, 5.0F);
        float minRange = maxRange * 0.6F;
        int dist = Math.max(3, (int) ((minRange + Math.random() * (maxRange - minRange)) * abilityData.getDamageMult() * abilityData.getXpModifier()));
        int fortune = Math.max(0, (int) (this.getIntProperty(FORTUNE, ctx, 0) * abilityData.getDamageMult() * abilityData.getXpModifier()));
        int delay = Math.max(1, this.getIntProperty(MINING_DELAY, ctx, 2));

        List<BlockPos> rays = getRaysStartPos(entity, dx, dy, dz);
        Queue<BlockPos> oresToMine = new LinkedList<>();
        Set<BlockPos> alreadyQueued = new HashSet<>();
        int scheduledCount = 0;

        for (BlockPos rayStart : rays) {
            for (int i = 1; i <= dist; i++) {
                BlockPos pos = rayStart.offset(dx * i, dy * i, dz * i);
                BlockState state = level.getBlockState(pos);
                if (isBreakableOre(level, pos, state)) {
                    if (alreadyQueued.add(pos)) {
                        oresToMine.add(pos);
                    }
                }
                if (alreadyQueued.add(pos) || isBreakableOre(level, pos, state)) {
                    boolean scheduled = scheduleBreak(level, pos, ctx, (i - 1) * delay, fortune);
                    if (!scheduled && !state.isAir()) {
                        break;
                    }
                    if (scheduled) {
                        scheduledCount++;
                        abilityData.addXp(this.getProperty(XP_USE, ctx, 2.0F) * (0.25F / dist));
                    }
                }
            }
        }

        if (this.getBooleanProperty(MINE_ORES, ctx, false)) {
            int oresMined = 0;
            while (!oresToMine.isEmpty() && oresMined < 15) {
                BlockPos pos = oresToMine.poll();
                if (scheduleBreak(level, pos, ctx, oresMined * 2 + 6, Math.max(fortune, 3))) {
                    oresMined++;
                    scheduledCount++;
                }
                for (Direction dir : Direction.values()) {
                    BlockPos neighbor = pos.relative(dir);
                    if (!alreadyQueued.contains(neighbor) && isBreakableOre(level, neighbor, level.getBlockState(neighbor))) {
                        alreadyQueued.add(neighbor);
                        oresToMine.add(neighbor);
                    }
                }
            }
        }

        if (scheduledCount > 0) {
            level.playSound(null, entity.blockPosition(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 0.9F, 0.85F);
        }
    }

    private List<BlockPos> getRaysStartPos(LivingEntity entity, int dx, int dy, int dz) {
        List<BlockPos> rays = new ArrayList<>();
        BlockPos base = entity.blockPosition();
        rays.add(base);
        rays.add(base.above());
        if (dx != 0 && dz != 0) {
            rays.add(base.east());
            rays.add(base.east().above());
        }
        if (dy != 0) {
            rays.add(base.above(2));
        }
        return rays;
    }

    private boolean isMineableBlock(Level level, BlockPos pos, BlockState state) {
        if (state == null || state.isAir() || state.getBlock() instanceof LiquidBlock) {
            return false;
        }
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0.0F || hardness > 6.0F) {
            return false;
        }
        if (Earthbending.isBendable(state)) {
            return true;
        }
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                || state.is(BlockTags.MINEABLE_WITH_SHOVEL)
                || state.is(BlockTags.BASE_STONE_NETHER);
    }

    private boolean scheduleBreak(Level level, BlockPos pos, AbilityContext ctx, int delay, int fortune) {
        BlockState state = level.getBlockState(pos);
        if (isMineableBlock(level, pos, state)) {
            boolean drop = !ctx.getBender().isCreativeMode();
            AvatarWorldData.getDataFromLevel(level).addScheduledDestroyBlock(pos, delay, drop, fortune);
            return true;
        }
        return false;
    }

    private boolean isBreakableOre(Level level, BlockPos pos, BlockState state) {
        boolean isOre = state.is(BlockTags.COAL_ORES)
                || state.is(BlockTags.IRON_ORES)
                || state.is(BlockTags.COPPER_ORES)
                || state.is(BlockTags.GOLD_ORES)
                || state.is(BlockTags.REDSTONE_ORES)
                || state.is(BlockTags.LAPIS_ORES)
                || state.is(BlockTags.DIAMOND_ORES)
                || state.is(BlockTags.EMERALD_ORES);
        return isOre && isMineableBlock(level, pos, state);
    }
}
