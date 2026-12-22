package com.crowsofwar.avatar.common;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.mob.EntityAzula;
import com.crowsofwar.avatar.entity.mob.EntityBender;
import com.crowsofwar.avatar.entity.mob.EntityHumanBender;
import com.crowsofwar.avatar.entity.mob.EntityOstrichHorse;
import com.crowsofwar.avatar.entity.mob.EntityOtterPenguin;
import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import com.crowsofwar.avatar.blocks.tiles.TempBlockEntity;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import com.crowsofwar.avatar.registry.AvatarBlocks;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.MiscData;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Dynamic Fire Color & Fire Karma system (-100 to +100, default 0):
 * - Neutral (-39..+39): standard orange fire.
 * - Blue Fire (<= -40, Azula's path): vivid cyan-blue flame, +15% Fire/Combustion/Lightning damage, +15% Chi cost.
 * - Dragon Fire (>= +40, Ran & Shaw's path): warm bright golden / white-yellow flame, -20% Chi cost,
 *   faster BattlePerformanceScore recovery & buildup.
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class FireKarmaHandler {
    public static final int MIN_KARMA = -100;
    public static final int MAX_KARMA = 100;
    public static final int BLUE_THRESHOLD = -40;
    public static final int GOLDEN_THRESHOLD = 40;

    public static final int OVERRIDE_AUTO = 0;
    public static final int OVERRIDE_DEFAULT = 1;
    public static final int OVERRIDE_BLUE = 2;
    public static final int OVERRIDE_GOLDEN = 3;

    public enum FireColor {
        DEFAULT(0, "default", "avatar.firecolor.default"),
        BLUE(1, "blue", "avatar.firecolor.blue"),
        GOLDEN(2, "golden", "avatar.firecolor.golden");

        private final int id;
        private final String key;
        private final String translationKey;

        FireColor(int id, String key, String translationKey) {
            this.id = id;
            this.key = key;
            this.translationKey = translationKey;
        }

        public int getId() {
            return this.id;
        }

        public String getKey() {
            return this.key;
        }

        public String getTranslationKey() {
            return this.translationKey;
        }
    }

    private FireKarmaHandler() {
    }

    public static FireColor getFireColor(@Nullable BendingData data) {
        if (data == null) {
            return FireColor.DEFAULT;
        }
        MiscData misc = data.getMiscData();
        int override = misc.getFireColorOverride();
        if (override == OVERRIDE_DEFAULT) {
            return FireColor.DEFAULT;
        }
        if (override == OVERRIDE_BLUE) {
            return FireColor.BLUE;
        }
        if (override == OVERRIDE_GOLDEN) {
            return FireColor.GOLDEN;
        }
        int karma = misc.getFireKarma();
        if (karma <= BLUE_THRESHOLD) {
            return FireColor.BLUE;
        }
        if (karma >= GOLDEN_THRESHOLD) {
            return FireColor.GOLDEN;
        }
        return FireColor.DEFAULT;
    }

    public static FireColor getFireColor(@Nullable LivingEntity entity) {
        if (entity == null) {
            return FireColor.DEFAULT;
        }
        if (entity instanceof EntityAzula) {
            return FireColor.BLUE;
        }
        return getFireColor(BendingData.getFromEntity(entity));
    }

    /**
     * Resolves the fire color of the nearest player within 12 blocks (for client particle tinting).
     */
    public static FireColor getFireColorNear(@Nullable Level level, double x, double y, double z) {
        if (level == null) {
            return FireColor.DEFAULT;
        }
        List<EntityAzula> azulas = level.getEntitiesOfClass(
                EntityAzula.class,
                new AABB(x - 12.0, y - 12.0, z - 12.0, x + 12.0, y + 12.0, z + 12.0)
        );
        if (!azulas.isEmpty()) {
            return FireColor.BLUE;
        }
        Player nearest = level.getNearestPlayer(x, y, z, 12.0, false);
        if (nearest == null) {
            return FireColor.DEFAULT;
        }
        return getFireColor(nearest);
    }

    public static boolean isFireStyle(@Nullable UUID bendingId) {
        return BendingStyleIds.FIRE.equals(bendingId)
                || BendingStyleIds.COMBUSTION.equals(bendingId)
                || BendingStyleIds.LIGHTNING.equals(bendingId);
    }

    public static Vector3f getFireRgb(FireColor color) {
        return switch (color) {
            case BLUE -> new Vector3f(0.18F, 0.78F, 1.0F);
            case GOLDEN -> new Vector3f(1.0F, 0.85F, 0.30F); // Warm bright golden (#FFD84D)
            default -> new Vector3f(1.0F, 0.48F, 0.10F);
        };
    }

    public static Vector3f getCoreRgb(FireColor color) {
        return switch (color) {
            case BLUE -> new Vector3f(0.76F, 0.96F, 1.0F);
            case GOLDEN -> new Vector3f(1.0F, 0.95F, 0.69F); // Warm white-yellow core (#FFF3B0)
            default -> new Vector3f(1.0F, 0.85F, 0.35F);
        };
    }

    /**
     * Spawns fire, spark, and light flash particles under a firebender's feet during Fire Jump / Flame Glide,
     * colored according to their current FireColor (Default, Azula Blue, or Ran & Shaw Golden).
     */
    public static void spawnFireJumpBurst(ServerLevel level, LivingEntity entity, boolean activation) {
        FireColor fc = getFireColor(entity);
        double x = entity.getX();
        double y = entity.getY() + 0.15;
        double z = entity.getZ();
        DustParticleOptions flameDust = new DustParticleOptions(getFireRgb(fc), activation ? 1.45F : 1.15F);
        DustParticleOptions coreSpark = new DustParticleOptions(getCoreRgb(fc), activation ? 1.05F : 0.85F);

        if (activation) {
            level.sendParticles(ParticleTypes.FLASH, x, y + 0.08, z, 1, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(AvatarParticles.FIRE.get(), x, y, z, 14, 0.36, 0.12, 0.36, 0.06);
            level.sendParticles(AvatarParticles.FLAMES.get(), x, y, z, 10, 0.30, 0.10, 0.30, 0.05);
            level.sendParticles(
                    fc == FireColor.BLUE ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                    x, y, z, 12, 0.32, 0.10, 0.32, 0.07
            );
            level.sendParticles(flameDust, x, y, z, 16, 0.38, 0.14, 0.38, 0.06);
            level.sendParticles(coreSpark, x, y + 0.05, z, 10, 0.28, 0.12, 0.28, 0.08);
        } else {
            level.sendParticles(AvatarParticles.FIRE.get(), x, y, z, 4, 0.22, 0.08, 0.22, 0.03);
            level.sendParticles(
                    fc == FireColor.BLUE ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                    x, y, z, 3, 0.20, 0.08, 0.20, 0.03
            );
            level.sendParticles(flameDust, x, y, z, 5, 0.24, 0.08, 0.24, 0.03);
            level.sendParticles(coreSpark, x, y, z, 3, 0.18, 0.08, 0.18, 0.04);
            if (entity.tickCount % 10 == 0) {
                level.sendParticles(AvatarParticles.BIG_FLAME.get(), x, y, z, 2, 0.18, 0.06, 0.18, 0.02);
            }
        }
    }

    /**
     * Spawns Soul Fire flames and blue sparks on Blue Fire impact.
     */
    public static void spawnBlueFireImpactParticles(ServerLevel level, double x, double y, double z, int count) {
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.2, z, count, 0.35, 0.28, 0.35, 0.05);
        level.sendParticles(new DustParticleOptions(getFireRgb(FireColor.BLUE), 1.35F), x, y + 0.2, z, count, 0.38, 0.30, 0.38, 0.06);
        level.sendParticles(new DustParticleOptions(getCoreRgb(FireColor.BLUE), 0.95F), x, y + 0.25, z, Math.max(4, count / 2), 0.25, 0.25, 0.25, 0.07);
    }

    /**
     * Places Blue Soul Fire at {@code pos}: real {@link Blocks#SOUL_FIRE} on soul soil/sand,
     * or a temporary burning {@link TempBlockEntity} rendering {@link Blocks#SOUL_FIRE} on ordinary blocks.
     */
    public static boolean placeSoulFire(Level level, BlockPos pos) {
        if (level.isClientSide || !level.isInWorldBounds(pos)) {
            return false;
        }
        BlockState existing = level.getBlockState(pos);
        if (!existing.isAir() && !existing.canBeReplaced()) {
            return false;
        }
        if (existing.is(Blocks.WATER) || existing.is(Blocks.LAVA) || existing.is(AvatarBlocks.TEMP_BLOCK.get())) {
            return false;
        }
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        if (!belowState.isFaceSturdy(level, below, Direction.UP)) {
            return false;
        }
        BlockState soulFire = Blocks.SOUL_FIRE.defaultBlockState();
        if (soulFire.canSurvive(level, pos)) {
            level.setBlockAndUpdate(pos, soulFire);
            return true;
        }
        BlockState tempState = AvatarBlocks.TEMP_BLOCK.get().defaultBlockState();
        level.setBlock(pos, tempState, Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof TempBlockEntity be) {
            be.setRenderBlock(soulFire);
            be.setRestoreBlock(existing);
            be.setLifetime(110 + level.random.nextInt(50)); // 5.5 - 8 seconds
            return true;
        }
        return false;
    }

    /**
     * Blue Fire (+15% damage on Fire/Combustion/Lightning).
     */
    public static float getDamageMultiplier(@Nullable LivingEntity entity, @Nullable UUID bendingId) {
        if (entity == null || !isFireStyle(bendingId)) {
            return 1.0F;
        }
        return getFireColor(entity) == FireColor.BLUE ? 1.15F : 1.0F;
    }

    /**
     * Blue Fire (+15% Chi cost), Dragon Fire (-20% Chi cost).
     */
    public static float getChiCostMultiplier(@Nullable LivingEntity entity, @Nullable UUID bendingId) {
        if (entity == null || !isFireStyle(bendingId)) {
            return 1.0F;
        }
        FireColor color = getFireColor(entity);
        if (color == FireColor.BLUE) {
            return 1.15F;
        }
        if (color == FireColor.GOLDEN) {
            return 0.80F;
        }
        return 1.0F;
    }

    public static void addKarma(ServerPlayer player, int delta) {
        if (player == null || delta == 0) {
            return;
        }
        BendingData data = BendingData.get(player);
        FireColor before = getFireColor(data);
        MiscData misc = data.getMiscData();
        misc.setFireKarma(Mth.clamp(misc.getFireKarma() + delta, MIN_KARMA, MAX_KARMA));
        FireColor after = getFireColor(data);
        syncAndNotify(player, data, before, after);
    }

    public static void setKarma(ServerPlayer player, int karma) {
        if (player == null) {
            return;
        }
        BendingData data = BendingData.get(player);
        FireColor before = getFireColor(data);
        MiscData misc = data.getMiscData();
        misc.setFireColorOverride(OVERRIDE_AUTO);
        misc.setFireKarma(Mth.clamp(karma, MIN_KARMA, MAX_KARMA));
        FireColor after = getFireColor(data);
        syncAndNotify(player, data, before, after);
    }

    public static void setColorOverride(ServerPlayer player, int overrideId) {
        if (player == null) {
            return;
        }
        BendingData data = BendingData.get(player);
        FireColor before = getFireColor(data);
        MiscData misc = data.getMiscData();
        misc.setFireColorOverride(overrideId);
        // Also align karma cleanly with the chosen preset so HUD/stats stay intuitive
        if (overrideId == OVERRIDE_DEFAULT) {
            misc.setFireKarma(0);
        } else if (overrideId == OVERRIDE_BLUE) {
            misc.setFireKarma(-60);
        } else if (overrideId == OVERRIDE_GOLDEN) {
            misc.setFireKarma(60);
        }
        FireColor after = getFireColor(data);
        syncAndNotify(player, data, before, after);
    }

    private static void syncAndNotify(ServerPlayer player, BendingData data, FireColor before, FireColor after) {
        var dirty = data.consumeDirtyCategories();
        if (!dirty.isEmpty()) {
            AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, PacketCPlayerData.of(player.getUUID(), data, dirty));
        } else {
            AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, PacketCPlayerData.full(player.getUUID(), data));
        }

        AvatarAdvancements.onFireColorChanged(player, after);
        if (after != before) {
            String key = switch (after) {
                case BLUE -> "avatar.firecolor.switched.blue";
                case GOLDEN -> "avatar.firecolor.switched.golden";
                default -> "avatar.firecolor.switched.default";
            };
            player.displayClientMessage(Component.translatable(key), true);
            if (after == FireColor.BLUE) {
                player.level().playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.75F, 1.35F);
            } else if (after == FireColor.GOLDEN) {
                player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.15F);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim == null || victim == player) {
            return;
        }

        int delta = computeKillKarmaDelta(player, victim);
        if (delta != 0) {
            addKarma(player, delta);
        }
    }

    private static int computeKillKarmaDelta(ServerPlayer player, LivingEntity victim) {
        // 1. Slaying peaceful villagers, Sky Bison, or peaceful NPC benders -> strong negative karma (-20)
        if (victim instanceof AbstractVillager || victim instanceof EntitySkyBison) {
            return -20;
        }
        if (victim instanceof EntityHumanBender npcBender) {
            boolean wasHostile = npcBender.getTarget() != null || npcBender.getLastHurtByMob() != null;
            return wasHostile ? 6 : -20;
        }

        // 2. Slaying tamed pets -> strong negative karma (-15)
        if (victim instanceof TamableAnimal tamable && tamable.isTame()) {
            return -15;
        }

        // 3. Slaying peaceful Avatar creatures (Otter Penguins, Ostrich Horses) -> negative karma (-10)
        // Ordinary survival livestock (cows, pigs, sheep, chickens, etc.) give 0 karma so hunting for food isn't punished.
        if (victim instanceof EntityOtterPenguin || victim instanceof EntityOstrichHorse) {
            return -10;
        }

        // 3. Slaying hostile monsters, bosses, or hostile benders -> positive karma (+3 to +10)
        if (victim instanceof Monster || victim instanceof Enemy || victim instanceof EntityBender) {
            if (victim.getMaxHealth() >= 50.0F) {
                return 10; // Boss / elite hostile mob
            }
            // Bonus karma for defending nearby villagers
            if (victim.level() instanceof ServerLevel level) {
                List<AbstractVillager> nearbyVillagers = level.getEntitiesOfClass(
                        AbstractVillager.class,
                        victim.getBoundingBox().inflate(14.0),
                        LivingEntity::isAlive
                );
                if (!nearbyVillagers.isEmpty()) {
                    return 8;
                }
            }
            return 3;
        }

        return 0;
    }
}
