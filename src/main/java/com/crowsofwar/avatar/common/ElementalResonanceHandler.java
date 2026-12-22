package com.crowsofwar.avatar.common;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.common.triggers.AvatarTriggers;
import com.crowsofwar.avatar.config.ConfigSkills;
import com.crowsofwar.avatar.config.ConfigStats;
import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.DataCategory;
import com.crowsofwar.avatar.util.data.GliderData;
import com.crowsofwar.avatar.util.data.MiscData;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Organic Elemental Resonance system for unlocking the 2nd, 3rd, and 4th base elements
 * through natural Minecraft survival gameplay (active only when Hardcore Canon Unlock is off
 * and ConfigStats.enableElementalResonance is enabled).
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class ElementalResonanceHandler {
    public static final int IDX_AIR = 0;
    public static final int IDX_WATER = 1;
    public static final int IDX_EARTH = 2;
    public static final int IDX_FIRE = 3;

    public static final UUID[] BASE_ELEMENTS = {
            BendingStyleIds.AIR,
            BendingStyleIds.WATER,
            BendingStyleIds.EARTH,
            BendingStyleIds.FIRE
    };

    private static final float OPPOSITE_MULTIPLIER = 0.65F;
    private static final int JUMP_COOLDOWN_TICKS = 30;   // 1.5s anti-spam for sprint-jumps
    private static final int DAMAGE_COOLDOWN_TICKS = 40; // 2.0s anti-spam for combat damage

    private static final Map<UUID, Vec3> LAST_POS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_JUMP_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_DAMAGE_TICK = new ConcurrentHashMap<>();

    private ElementalResonanceHandler() {
    }

    public static boolean isEnabled() {
        return ConfigStats.INSTANCE.enableElementalResonance.get() && !ConfigSkills.isHardcoreCanonUnlock();
    }

    public static int elementIndexFor(UUID id) {
        if (BendingStyleIds.AIR.equals(id)) return IDX_AIR;
        if (BendingStyleIds.WATER.equals(id)) return IDX_WATER;
        if (BendingStyleIds.EARTH.equals(id)) return IDX_EARTH;
        if (BendingStyleIds.FIRE.equals(id)) return IDX_FIRE;
        return -1;
    }

    public static int elementIndexForScrollType(String scrollType) {
        if ("air".equals(scrollType)) return IDX_AIR;
        if ("water".equals(scrollType)) return IDX_WATER;
        if ("earth".equals(scrollType)) return IDX_EARTH;
        if ("fire".equals(scrollType)) return IDX_FIRE;
        return -1;
    }

    public static int getOppositeIndex(int elementIdx) {
        return switch (elementIdx) {
            case IDX_AIR -> IDX_EARTH;
            case IDX_EARTH -> IDX_AIR;
            case IDX_FIRE -> IDX_WATER;
            case IDX_WATER -> IDX_FIRE;
            default -> -1;
        };
    }

    public static int countUnlockedBaseElements(BendingData data) {
        if (data == null) {
            return 0;
        }
        int count = 0;
        for (UUID id : BASE_ELEMENTS) {
            if (data.hasBendingId(id)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Dynamic threshold based on already-unlocked base elements:
     * 1 unlocked -> 100 (for 2nd element)
     * 2 unlocked -> 150 (for 3rd element)
     * 3 unlocked -> 200 (for 4th element)
     */
    public static float getRequiredThreshold(BendingData data) {
        int unlocked = countUnlockedBaseElements(data);
        if (unlocked <= 1) return 100.0F;
        if (unlocked == 2) return 150.0F;
        return 200.0F;
    }

    public static int getPrimaryElementIndex(BendingData data) {
        if (data == null) {
            return -1;
        }
        int stored = data.getMiscData().getPrimaryElementIndex();
        if (stored >= 0 && stored < 4) {
            return stored;
        }
        for (UUID id : data.getAllBendingIds()) {
            int idx = elementIndexFor(id);
            if (idx >= 0) {
                return idx;
            }
        }
        return -1;
    }

    private static boolean canAccumulate(ServerPlayer player, BendingData data, int elementIdx) {
        if (!isEnabled() || player == null || data == null || elementIdx < 0 || elementIdx >= 4) {
            return false;
        }
        if (player.isSpectator()) {
            return false;
        }
        int unlocked = countUnlockedBaseElements(data);
        if (unlocked < 1 || unlocked >= 4) {
            return false;
        }
        return !data.hasBendingId(BASE_ELEMENTS[elementIdx]);
    }

    /**
     * Applies a scroll boost (+25% of current required threshold) to a locked base element
     * and syncs immediately to the client so AvatarGuideScreen bars update right away.
     */
    public static boolean applyScrollBoost(ServerPlayer player, String scrollType) {
        int idx = elementIndexForScrollType(scrollType);
        if (idx < 0) {
            return false;
        }
        BendingData data = BendingData.get(player);
        if (!canAccumulate(player, data, idx)) {
            return false;
        }
        float threshold = getRequiredThreshold(data);
        float boost = threshold * 0.25F;
        addResonance(player, data, idx, boost, true);
        return true;
    }

    public static void addResonance(ServerPlayer player, BendingData data, int elementIdx, float rawAmount, boolean forceSync) {
        if (rawAmount <= 0.0F || !canAccumulate(player, data, elementIdx)) {
            return;
        }

        float amount = rawAmount;
        if (ConfigStats.INSTANCE.enableElementAsymmetry.get()) {
            int primaryIdx = getPrimaryElementIndex(data);
            if (primaryIdx >= 0 && getOppositeIndex(primaryIdx) == elementIdx) {
                amount *= OPPOSITE_MULTIPLIER;
            }
        }

        MiscData misc = data.getMiscData();
        float threshold = getRequiredThreshold(data);
        float oldVal = misc.getResonance(elementIdx);
        float newVal = Math.min(threshold, oldVal + amount);
        if (newVal <= oldVal) {
            return;
        }

        float oldPct = (oldVal / threshold) * 100.0F;
        float newPct = (newVal / threshold) * 100.0F;

        misc.setResonanceSilent(elementIdx, newVal);

        // 100% Awakening!
        if (newVal >= threshold - 0.001F) {
            awakenElementByResonance(player, data, elementIdx);
            return;
        }

        // Atmospheric milestone hints at 25% / 50% / 75%
        boolean crossedMilestone = false;
        int[] milestones = {25, 50, 75};
        for (int tier = 0; tier < milestones.length; tier++) {
            int pct = milestones[tier];
            if (newPct >= pct && !misc.hasResonanceHint(elementIdx, tier)) {
                misc.setResonanceHintSilent(elementIdx, tier);
                crossedMilestone = true;
                sendMilestoneFeedback(player, elementIdx, pct);
            }
        }

        // Throttle network sync: sync on 5% steps, milestone crossings, or explicit scroll boost
        int oldBucket = (int) (oldPct / 5.0F);
        int newBucket = (int) (newPct / 5.0F);
        if (forceSync || crossedMilestone || newBucket > oldBucket) {
            misc.markDirty();
            syncMiscData(player, data);
        }
    }

    private static void sendMilestoneFeedback(ServerPlayer player, int elementIdx, int pct) {
        String key = switch (elementIdx) {
            case IDX_AIR -> "avatar.resonance.hint.air";
            case IDX_WATER -> "avatar.resonance.hint.water";
            case IDX_EARTH -> "avatar.resonance.hint.earth";
            default -> "avatar.resonance.hint.fire";
        };
        player.displayClientMessage(Component.translatable(key, pct), true);
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(getParticleFor(elementIdx), player.getX(), player.getY() + 1.0, player.getZ(),
                    14, 0.5, 0.5, 0.5, 0.05);
        }
    }

    private static void awakenElementByResonance(ServerPlayer player, BendingData data, int elementIdx) {
        UUID styleId = BASE_ELEMENTS[elementIdx];
        MiscData misc = data.getMiscData();
        misc.setResonanceSilent(elementIdx, 0.0F);

        data.addBendingId(styleId);
        if (data.getActiveBendingId() == null) {
            data.setActiveBendingId(styleId);
        }

        // Auto-unlock first starter ability of the newly awakened element
        List<Ability> abilities = Abilities.getAbilitiesToRegister(styleId);
        if (!abilities.isEmpty()) {
            AbilityData ad = data.getAbilityData(abilities.get(0).getName());
            if (ad != null && ad.isLocked()) {
                ad.unlockAbility();
            }
        }

        // Clear milestone flags for still-locked elements whose percentage dropped below a milestone after threshold scaling
        float nextThreshold = getRequiredThreshold(data);
        for (int i = 0; i < 4; i++) {
            if (!data.hasBendingId(BASE_ELEMENTS[i])) {
                float pct = (misc.getResonance(i) / nextThreshold) * 100.0F;
                misc.pruneResonanceHintsBelow(i, pct);
            }
        }
        misc.markDirty();

        var dirty = data.consumeDirtyCategories();
        dirty.add(DataCategory.BENDING_LIST);
        dirty.add(DataCategory.ABILITY_DATA);
        dirty.add(DataCategory.MISC_DATA);
        AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, PacketCPlayerData.of(player.getUUID(), data, dirty));

        String styleName = BendingStyles.getName(styleId);
        if (styleName != null) {
            AvatarTriggers.UNLOCK_ELEMENT.get().trigger(player, styleName);
        }
        AvatarAdvancements.onElementUnlocked(player, styleId, data);

        BendingStyle style = BendingStyles.get(styleId);
        Component elementName = style != null
                ? Component.translatable("avatar." + style.getName())
                : Component.literal("?");
        player.sendSystemMessage(Component.translatable("avatar.resonance.awakened", elementName));

        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(getParticleFor(elementIdx), player.getX(), player.getY() + 1.0, player.getZ(),
                    40, 0.75, 0.75, 0.75, 0.09);
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(),
                    16, 0.5, 0.6, 0.5, 0.05);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    getSoundFor(elementIdx), SoundSource.PLAYERS, 0.95F, 1.0F);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
        }
    }

    private static void syncMiscData(ServerPlayer player, BendingData data) {
        var dirty = data.consumeDirtyCategories();
        dirty.add(DataCategory.MISC_DATA);
        AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, PacketCPlayerData.of(player.getUUID(), data, dirty));
    }

    private static ParticleOptions getParticleFor(int elementIdx) {
        return switch (elementIdx) {
            case IDX_AIR -> ParticleTypes.CLOUD;
            case IDX_WATER -> ParticleTypes.SPLASH;
            case IDX_EARTH -> ParticleTypes.CAMPFIRE_COSY_SMOKE;
            default -> ParticleTypes.FLAME;
        };
    }

    private static SoundEvent getSoundFor(int elementIdx) {
        return switch (elementIdx) {
            case IDX_AIR -> SoundEvents.ELYTRA_FLYING;
            case IDX_WATER -> SoundEvents.GENERIC_SPLASH;
            case IDX_EARTH -> SoundEvents.STONE_BREAK;
            default -> SoundEvents.FIRECHARGE_USE;
        };
    }

    // -------------------------------------------------------------------------
    // NeoForge Event Listeners
    // -------------------------------------------------------------------------

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        if (!isEnabled()) {
            return;
        }
        BendingData data = BendingData.get(player);
        int unlocked = countUnlockedBaseElements(data);
        if (unlocked < 1 || unlocked >= 4) {
            return;
        }

        // Anti-AFK movement check
        Vec3 curPos = player.position();
        Vec3 prevPos = LAST_POS.put(player.getUUID(), curPos);
        boolean moved = prevPos != null && curPos.distanceToSqr(prevPos) >= 0.04;
        boolean flying = player.isFallFlying()
                || GliderData.get(player).isPlayerGliding()
                || player.getVehicle() instanceof EntitySkyBison;

        if (!moved && !flying && !player.isSwimming()) {
            return;
        }

        Level level = player.level();
        BlockPos pos = player.blockPosition();

        // WATER: swimming, underwater, or moving in water/rain
        if (!data.hasBendingId(BendingStyleIds.WATER)) {
            float waterGain = 0.0F;
            if (player.isUnderWater() || player.isSwimming()) {
                waterGain = 1.0F;
            } else if (player.isInWaterRainOrBubble()) {
                waterGain = 0.35F;
            }
            if (waterGain > 0.0F) {
                if (WorldCelestialEvents.isFullMoon(level)) {
                    waterGain *= 1.5F;
                }
                addResonance(player, data, IDX_WATER, waterGain, false);
            }
        }

        // EARTH: exploring deep underground caves
        if (!data.hasBendingId(BendingStyleIds.EARTH)) {
            if (player.getY() < 30.0 && !level.canSeeSky(pos)) {
                float earthGain = player.getY() < 0.0 ? 0.4F : 0.25F;
                addResonance(player, data, IDX_EARTH, earthGain, false);
            }
        }

        // FIRE: Nether exploration or moving near lava
        if (!data.hasBendingId(BendingStyleIds.FIRE)) {
            boolean nearHeat = Level.NETHER.equals(level.dimension()) || isNearLava(level, pos);
            if (nearHeat) {
                float fireGain = 0.5F;
                if (WorldCelestialEvents.isSozinsComet(level)) {
                    fireGain *= 1.5F;
                }
                addResonance(player, data, IDX_FIRE, fireGain, false);
            }
        }

        // AIR: flying (elytra / glider / sky bison) or high-altitude mountain traversal
        if (!data.hasBendingId(BendingStyleIds.AIR)) {
            float airGain = 0.0F;
            if (flying) {
                airGain = 1.0F;
            } else if (player.getY() > 110.0 && level.canSeeSky(pos)) {
                airGain = 0.45F;
            }
            if (airGain > 0.0F) {
                addResonance(player, data, IDX_AIR, airGain, false);
            }
        }
    }

    private static boolean isNearLava(Level level, BlockPos pos) {
        if (level.getBlockState(pos).is(Blocks.LAVA) || level.getBlockState(pos.below()).is(Blocks.LAVA)) {
            return true;
        }
        return level.getBlockState(pos.north(2)).is(Blocks.LAVA)
                || level.getBlockState(pos.south(2)).is(Blocks.LAVA)
                || level.getBlockState(pos.east(2)).is(Blocks.LAVA)
                || level.getBlockState(pos.west(2)).is(Blocks.LAVA);
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !isEnabled()) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (!canAccumulate(player, data, IDX_EARTH)) {
            return;
        }
        BlockState state = event.getState();
        float gain = 0.0F;
        if (state.is(BlockTags.COAL_ORES)
                || state.is(BlockTags.IRON_ORES)
                || state.is(BlockTags.COPPER_ORES)
                || state.is(BlockTags.GOLD_ORES)
                || state.is(BlockTags.REDSTONE_ORES)
                || state.is(BlockTags.LAPIS_ORES)
                || state.is(BlockTags.DIAMOND_ORES)
                || state.is(BlockTags.EMERALD_ORES)) {
            gain = 1.0F;
        } else if (state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.STONE_ORE_REPLACEABLES)
                || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)) {
            gain = 0.35F;
        }
        if (gain > 0.0F) {
            addResonance(player, data, IDX_EARTH, gain, false);
        }
    }

    @SubscribeEvent
    public static void onItemFished(ItemFishedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isEnabled()) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (!canAccumulate(player, data, IDX_WATER)) {
            return;
        }
        float gain = 4.0F;
        if (WorldCelestialEvents.isFullMoon(player.level())) {
            gain *= 1.5F;
        }
        addResonance(player, data, IDX_WATER, gain, false);
    }

    @SubscribeEvent
    public static void onItemSmelted(PlayerEvent.ItemSmeltedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isEnabled()) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (!canAccumulate(player, data, IDX_FIRE)) {
            return;
        }
        int count = Math.max(1, event.getSmelting().getCount());
        // Hard cap +6 per stack/click to prevent instant single-furnace unlock
        float gain = Math.min(6.0F, count * 0.5F);
        addResonance(player, data, IDX_FIRE, gain, false);
    }

    @SubscribeEvent
    public static void onLivingJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isEnabled()) {
            return;
        }
        if (!player.isSprinting() || !player.level().canSeeSky(player.blockPosition())) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (!canAccumulate(player, data, IDX_AIR)) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        Long last = LAST_JUMP_TICK.get(player.getUUID());
        if (last != null && now - last >= 0 && now - last < JUMP_COOLDOWN_TICKS) {
            return;
        }
        LAST_JUMP_TICK.put(player.getUUID(), now);
        addResonance(player, data, IDX_AIR, 0.8F, false);
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isEnabled()) {
            return;
        }
        float distance = event.getDistance();
        if (distance < 4.0F) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (!canAccumulate(player, data, IDX_AIR)) {
            return;
        }
        BlockState below = player.level().getBlockState(player.blockPosition().below());
        boolean softLanding = player.isInWater()
                || event.getDamageMultiplier() <= 0.25F
                || below.is(Blocks.HAY_BLOCK)
                || below.is(Blocks.SLIME_BLOCK)
                || below.is(Blocks.POWDER_SNOW);
        if (softLanding) {
            addResonance(player, data, IDX_AIR, Math.min(4.0F, 2.0F + distance * 0.15F), false);
        }
    }

    @SubscribeEvent
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isEnabled()) {
            return;
        }
        if (!player.isAlive() || event.getNewDamage() <= 0.5F) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        Long last = LAST_DAMAGE_TICK.get(player.getUUID());
        if (last != null && now - last >= 0 && now - last < DAMAGE_COOLDOWN_TICKS) {
            return;
        }
        LAST_DAMAGE_TICK.put(player.getUUID(), now);

        BendingData data = BendingData.get(player);
        DamageSource source = event.getSource();
        Level level = player.level();

        if (source.is(DamageTypeTags.IS_FIRE)) {
            float gain = 4.0F;
            if (WorldCelestialEvents.isSozinsComet(level)) {
                gain *= 1.5F;
            }
            addResonance(player, data, IDX_FIRE, gain, false);
        } else if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_EXPLOSION)) {
            addResonance(player, data, IDX_EARTH, 5.0F, false);
        }

        if (WorldCelestialEvents.isFullMoon(level)) {
            addResonance(player, data, IDX_WATER, 3.0F, false);
        } else if (WorldCelestialEvents.isSozinsComet(level)) {
            addResonance(player, data, IDX_FIRE, 3.0F, false);
        }
    }
}
