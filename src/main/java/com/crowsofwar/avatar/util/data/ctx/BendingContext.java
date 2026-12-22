package com.crowsofwar.avatar.util.data.ctx;

import com.crowsofwar.avatar.bending.bending.water.Waterbending;
import com.crowsofwar.avatar.item.ItemWaterPouch;
import com.crowsofwar.avatar.util.RaytraceResult;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.BendingData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class BendingContext {
    private static final int NEARBY_WATER_RADIUS = 4;
    private static final DustParticleOptions MOISTURE_DUST = new DustParticleOptions(new Vector3f(0.76F, 0.94F, 1.0F), 0.95F);

    private final BendingData data;
    private final Bender bender;
    @Nullable
    private final RaytraceResult raytrace;
    private boolean usedAirMoisture = false;

    public BendingContext(BendingData data, LivingEntity entity, @Nullable RaytraceResult raytrace) {
        this(data, entity, Bender.get(entity), raytrace);
    }

    public BendingContext(BendingData data, LivingEntity entity, Bender bender, @Nullable RaytraceResult raytrace) {
        this.data = data;
        this.bender = bender;
        this.raytrace = raytrace;
    }

    public BendingData getData() {
        return this.data;
    }

    public Bender getBender() {
        return this.bender;
    }

    public LivingEntity getBenderEntity() {
        return this.bender.getEntity();
    }

    @Nullable
    public Level getWorld() {
        return this.bender == null ? null : this.bender.getLevel();
    }

    @Nullable
    public RaytraceResult getRaytrace() {
        return this.raytrace;
    }

    @Nullable
    public BlockPos getLookPosI() {
        return this.raytrace == null ? null : this.raytrace.getPos();
    }

    @Nullable
    public Direction getLookSide() {
        return this.raytrace == null ? null : this.raytrace.getSide();
    }

    public boolean isLookingAtBlock() {
        return this.raytrace != null && this.raytrace.hitSomething();
    }

    @Nullable
    public Vec3 getLookPos() {
        return this.raytrace == null ? null : this.raytrace.getPosPrecise();
    }

    /**
     * Returns true if the last consumeWater() call extracted moisture from thin air
     * (used by Ability.getChiCost to apply the +30% Chi surcharge).
     */
    public boolean wasAirMoistureUsed() {
        return this.usedAirMoisture;
    }

    public boolean consumeWater(int amount) {
        return consumeWater(amount, true);
    }

    public boolean consumeWater(int amount, boolean allowAirMoisture) {
        this.usedAirMoisture = false;

        if (this.consumedWater()) {
            return true;
        }

        Level level = this.getWorld();
        LivingEntity entity = this.bender == null ? null : this.bender.getEntity();

        // 1. Standing directly in water
        if (entity != null && entity.isInWater()) {
            return true;
        }

        // 2. Directly looked-at water, cauldron, ice, or snow block
        BlockPos targetPos = this.getLookPosI();
        if (level != null && targetPos != null) {
            if (tryUseWorldWaterBlock(level, targetPos, amount)) {
                return true;
            }
        }

        // 3. Nearby natural water, ice, or snow within 4 blocks
        if (level != null && entity != null) {
            BlockPos origin = entity.blockPosition();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int dy = -2; dy <= 3; dy++) {
                for (int dx = -NEARBY_WATER_RADIUS; dx <= NEARBY_WATER_RADIUS; dx++) {
                    for (int dz = -NEARBY_WATER_RADIUS; dz <= NEARBY_WATER_RADIUS; dz++) {
                        cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                        if (ItemWaterPouch.isWaterOrIceSource(level, cursor)
                                || level.getBlockState(cursor).is(Blocks.SNOW)) {
                            return true;
                        }
                    }
                }
            }
        }

        // 4. Water Pouch(es) in inventory or offhand
        if (this.bender != null && this.bender.consumeWaterLevel(amount)) {
            return true;
        }

        // 5. Master Passive: "Water from Thin Air" (Condensation) when Waterbending is fully mastered
        if (allowAirMoisture && level != null && entity instanceof Player && Waterbending.hasMasteredWaterbending(this.data)) {
            if (level.dimension() == Level.NETHER || level.dimensionType().ultraWarm()) {
                if (!level.isClientSide && this.bender != null) {
                    this.bender.sendMessage("avatar.noWater.nether");
                }
                return false;
            }
            this.usedAirMoisture = true;
            if (level instanceof ServerLevel serverLevel) {
                double px = entity.getX();
                double py = entity.getY() + 1.15;
                double pz = entity.getZ();
                serverLevel.sendParticles(ParticleTypes.CLOUD, px, py, pz, 8, 0.55, 0.35, 0.55, 0.02);
                serverLevel.sendParticles(ParticleTypes.SPLASH, px, py, pz, 10, 0.45, 0.30, 0.45, 0.06);
                serverLevel.sendParticles(MOISTURE_DUST, px, py, pz, 12, 0.55, 0.40, 0.55, 0.01);
                serverLevel.playSound(null, px, py, pz, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.PLAYERS, 0.65F, 1.55F);
                serverLevel.playSound(null, px, py, pz, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.25F, 1.85F);
            }
            return true;
        }

        // 6. Inform player clearly instead of silently ignoring the ability click
        if (level != null && !level.isClientSide && this.bender != null) {
            this.bender.sendMessage("avatar.noWater");
        }
        return false;
    }

    private static boolean tryUseWorldWaterBlock(Level level, BlockPos targetPos, int amount) {
        BlockState state = level.getBlockState(targetPos);
        if (state.is(Blocks.WATER) || state.getFluidState().is(FluidTags.WATER)) {
            if (amount >= 3 && !level.isClientSide) {
                level.setBlock(targetPos, Blocks.AIR.defaultBlockState(), 3);
            }
            return true;
        }
        if (state.is(Blocks.WATER_CAULDRON)) {
            int waterLevel = state.getValue(LayeredCauldronBlock.LEVEL);
            if (waterLevel > 0) {
                if (!level.isClientSide) {
                    LayeredCauldronBlock.lowerFillLevel(state, level, targetPos);
                }
                return true;
            }
        }
        return ItemWaterPouch.isWaterOrIceSource(level, targetPos) || state.is(Blocks.SNOW);
    }

    public boolean consumedWater() {
        Level level = this.getWorld();
        if (level == null || this.bender == null) {
            return false;
        }

        LivingEntity entity = this.bender.getEntity();
        if (level.isRainingAt(entity.blockPosition())) {
            return true;
        }
        if (entity instanceof Player player && player.isCreative()) {
            return true;
        }
        if (entity.getMainHandItem().is(Items.WATER_BUCKET)) {
            entity.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            return true;
        }
        if (entity.getOffhandItem().is(Items.WATER_BUCKET)) {
            entity.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.BUCKET));
            return true;
        }
        return false;
    }
}
