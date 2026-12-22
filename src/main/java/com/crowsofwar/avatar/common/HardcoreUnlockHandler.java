package com.crowsofwar.avatar.common;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.bending.bending.spirit.FlightHandler;
import com.crowsofwar.avatar.common.triggers.AvatarTriggers;
import com.crowsofwar.avatar.config.ConfigSkills;
import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import com.crowsofwar.avatar.entity.mob.EntityWaterbender;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import com.crowsofwar.avatar.registry.AvatarItems;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Canonical Hardcore Unlock Handler for Avatar: Four Elements.
 * Unlocks elements, sub-elements, and master abilities through in-world canonical trials.
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class HardcoreUnlockHandler {
    private static final Map<UUID, Integer> STORM_FOCUS_TICKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> ICE_ENDURANCE_TICKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> DESERT_STREAK = new ConcurrentHashMap<>();

    private HardcoreUnlockHandler() {
    }

    public static void unlockElement(ServerPlayer player, UUID styleId) {
        BendingData data = BendingData.get(player);
        if (data == null || data.hasBendingId(styleId)) {
            return;
        }
        data.addBendingId(styleId);
        if (data.getActiveBendingId() == null) {
            data.setActiveBendingId(styleId);
        }
        syncData(player, data);
        String styleName = BendingStyles.getName(styleId);
        if (styleName != null) {
            AvatarTriggers.UNLOCK_ELEMENT.get().trigger(player, styleName);
        }
        AvatarAdvancements.onElementUnlocked(player, styleId, data);
        player.sendSystemMessage(Component.translatable("avatar.hardcore.unlocked_element",
                Component.translatable("avatar." + (styleName != null ? styleName : "airbending"))));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.5, 0.8, 0.5, 0.08);
        }
    }

    public static void unlockAbility(ServerPlayer player, String abilityName) {
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }
        AbilityData ab = data.getAbilityData(abilityName);
        if (!ab.isLocked()) {
            return;
        }
        ab.unlockAbility();
        syncData(player, data);
        AvatarTriggers.UNLOCK_ABILITY.get().trigger(player, abilityName);
        player.sendSystemMessage(Component.translatable("avatar.hardcore.unlocked_ability",
                Component.translatable("avatar.ability." + abilityName)));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.1F);
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.5, 0.8, 0.5, 0.08);
        }
    }

    public static void onEarthHitLava(LivingEntity owner) {
        if (!ConfigSkills.isHardcoreCanonUnlock() || !(owner instanceof ServerPlayer player)) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (data != null && data.hasBendingId(BendingStyleIds.EARTH) && !data.hasBendingId(BendingStyleIds.LAVA)) {
            unlockElement(player, BendingStyleIds.LAVA);
        }
    }

    private static void syncData(ServerPlayer player, BendingData data) {
        var dirty = data.consumeDirtyCategories();
        if (!dirty.isEmpty()) {
            AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, PacketCPlayerData.of(player.getUUID(), data, dirty));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!ConfigSkills.isHardcoreCanonUnlock() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }

        // 12. Zaheer's Flight: 100% Air mastery, falling from high altitude without elytra/glider, 15-20 blocks above ground
        if (data.hasBendingId(BendingStyleIds.AIR) && data.getAbilityData("flight").isLocked()) {
            if (!player.onGround() && player.fallDistance >= 20.0F && player.getDeltaMovement().y < -0.45
                    && !isWearingGliderOrElytra(player) && hasMasteredAir(data)) {
                int distToGround = findDistanceToGround(level, player.blockPosition(), 22);
                if (distToGround >= 12 && distToGround <= 21) {
                    player.fallDistance = 0.0F;
                    unlockElement(player, BendingStyleIds.SPIRIT);
                    unlockAbility(player, "flight");
                    FlightHandler.startFlight(player);
                    data.addTickHandler(TickHandlerController.FLIGHT_HANDLER);
                    data.addTickHandler(TickHandlerController.SLIPSTREAM_WALK_HANDLER);
                }
            }
        }

        // Periodic checks every 20 ticks (1 second)
        if (player.tickCount % 20 != 0) {
            return;
        }
        BlockPos pos = player.blockPosition();
        float temp = level.getBiome(pos).value().getBaseTemperature();

        // 1. Water: underwater in a cold biome during full moon
        if (!data.hasBendingId(BendingStyleIds.WATER) && player.isUnderWater()
                && temp <= 0.25F && level.getMoonPhase() == 0) {
            unlockElement(player, BendingStyleIds.WATER);
        }

        // 3. Fire: Nether or near lava/campfire with high BattlePerformanceScore
        if (!data.hasBendingId(BendingStyleIds.FIRE)) {
            double score = data.getPerformance() != null ? data.getPerformance().getScore() : 0.0;
            if ((level.dimension() == Level.NETHER && score >= 20.0)
                    || (score >= 45.0 && isNearHeatSource(level, pos, 4))) {
                unlockElement(player, BendingStyleIds.FIRE);
            }
        }

        // 4. Air: tamed EntitySkyBison nearby
        if (!data.hasBendingId(BendingStyleIds.AIR)) {
            List<EntitySkyBison> bisons = level.getEntitiesOfClass(
                    EntitySkyBison.class,
                    player.getBoundingBox().inflate(12.0),
                    b -> player.getUUID().equals(b.getOwnerUUID())
            );
            if (!bisons.isEmpty()) {
                unlockElement(player, BendingStyleIds.AIR);
            }
        }

        // 7. Lightning: Firebender holding 100% HP and 100% Chi in a thunderstorm under open sky for 5s
        if (data.hasBendingId(BendingStyleIds.FIRE) && !data.hasBendingId(BendingStyleIds.LIGHTNING)) {
            boolean fullHp = player.getHealth() >= player.getMaxHealth() - 0.1F;
            boolean fullChi = data.chi().getAvailableChi() >= data.chi().getMaxChi() * 0.98F;
            if (level.isThundering() && level.canSeeSky(pos) && fullHp && fullChi) {
                int sec = STORM_FOCUS_TICKS.merge(player.getUUID(), 1, Integer::sum);
                if (sec >= 5) {
                    STORM_FOCUS_TICKS.remove(player.getUUID());
                    unlockElement(player, BendingStyleIds.LIGHTNING);
                }
            } else {
                STORM_FOCUS_TICKS.remove(player.getUUID());
            }
        }

        // 9. Ice: Waterbender in freezing biome without armor and fire for 10s, or freezing mobs nearby
        if (data.hasBendingId(BendingStyleIds.WATER) && !data.hasBendingId(BendingStyleIds.ICE)) {
            if (temp <= 0.15F) {
                boolean hasFrozenMob = !level.getEntitiesOfClass(
                        LivingEntity.class,
                        player.getBoundingBox().inflate(10.0),
                        e -> e != player && e.getTicksFrozen() > 60
                ).isEmpty();
                if (hasFrozenMob) {
                    unlockElement(player, BendingStyleIds.ICE);
                } else if (player.getArmorValue() == 0 && !isNearHeatSource(level, pos, 5)) {
                    int sec = ICE_ENDURANCE_TICKS.merge(player.getUUID(), 1, Integer::sum);
                    if (sec >= 10) {
                        ICE_ENDURANCE_TICKS.remove(player.getUUID());
                        unlockElement(player, BendingStyleIds.ICE);
                    }
                } else {
                    ICE_ENDURANCE_TICKS.remove(player.getUUID());
                }
            } else {
                ICE_ENDURANCE_TICKS.remove(player.getUUID());
            }
        }

    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!ConfigSkills.isHardcoreCanonUnlock() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }
        DamageSource source = event.getSource();
        ServerLevel level = player.serverLevel();
        BlockPos belowPos = player.blockPosition().below();
        BlockState below = level.getBlockState(belowPos);

        // 2. Earth: taking a hit while standing still on stone or blocking with a shield
        if (!data.hasBendingId(BendingStyleIds.EARTH)) {
            boolean onStone = below.is(BlockTags.BASE_STONE_OVERWORLD) || below.is(Blocks.STONE)
                    || below.is(Blocks.COBBLESTONE) || below.is(Blocks.DEEPSLATE);
            boolean standingStill = player.getDeltaMovement().horizontalDistanceSqr() < 0.0025;
            if (onStone && (standingStill || player.isBlocking())) {
                unlockElement(player, BendingStyleIds.EARTH);
            }
        }

        // 5. Metal: Earthbender struck by a mob underground while holding an iron ingot
        if (data.hasBendingId(BendingStyleIds.EARTH) && !data.hasBendingId(BendingStyleIds.METAL)) {
            boolean underground = player.getY() < 48.0 && !level.canSeeSky(player.blockPosition());
            boolean holdingIron = player.getMainHandItem().is(Items.IRON_INGOT) || player.getOffhandItem().is(Items.IRON_INGOT);
            if (underground && holdingIron && source.getEntity() instanceof LivingEntity) {
                unlockElement(player, BendingStyleIds.METAL);
            }
        }
    }

    @SubscribeEvent
    public static void onPostDamage(LivingDamageEvent.Post event) {
        if (!ConfigSkills.isHardcoreCanonUnlock()) {
            return;
        }
        DamageSource source = event.getSource();

        // Victim survived damage
        if (event.getEntity() instanceof ServerPlayer player && player.isAlive()) {
            BendingData data = BendingData.get(player);
            if (data != null) {
                // 4. Air: survive a high fall
                if (!data.hasBendingId(BendingStyleIds.AIR) && source.is(DamageTypes.FALL) && event.getOriginalDamage() >= 8.0F) {
                    unlockElement(player, BendingStyleIds.AIR);
                }
                // 6. Lava: Earthbender survives lava contact
                if (data.hasBendingId(BendingStyleIds.EARTH) && !data.hasBendingId(BendingStyleIds.LAVA)
                        && (source.is(DamageTypes.LAVA) || source.is(DamageTypes.HOT_FLOOR))) {
                    unlockElement(player, BendingStyleIds.LAVA);
                }
                // 7. Lightning: Firebender survives a lightning bolt
                if (data.hasBendingId(BendingStyleIds.FIRE) && !data.hasBendingId(BendingStyleIds.LIGHTNING)
                        && source.is(DamageTypes.LIGHTNING_BOLT)) {
                    unlockElement(player, BendingStyleIds.LIGHTNING);
                }
                // 8. Combustion: Firebender survives a close explosion (creeper / TNT)
                if (data.hasBendingId(BendingStyleIds.FIRE) && !data.hasBendingId(BendingStyleIds.COMBUSTION)
                        && source.is(DamageTypeTags.IS_EXPLOSION) && event.getOriginalDamage() >= 4.0F) {
                    unlockElement(player, BendingStyleIds.COMBUSTION);
                }
            }
        }

        // Attacker triggers (Sand streak & Blood Puppet full-moon critical HP)
        if (source.getEntity() instanceof ServerPlayer attacker && event.getEntity() instanceof LivingEntity victim) {
            BendingData data = BendingData.get(attacker);
            if (data == null) {
                return;
            }
            ServerLevel level = attacker.serverLevel();
            // 10. Sand: streak of 3+ hits standing on sand in a desert/warm biome
            if (data.hasBendingId(BendingStyleIds.EARTH) && !data.hasBendingId(BendingStyleIds.SAND)) {
                BlockState below = level.getBlockState(attacker.blockPosition().below());
                if (below.is(BlockTags.SAND)) {
                    int streak = DESERT_STREAK.merge(attacker.getUUID(), 1, Integer::sum);
                    if (streak >= 3) {
                        DESERT_STREAK.remove(attacker.getUUID());
                        unlockElement(attacker, BendingStyleIds.SAND);
                    }
                }
            }
            // 11. Blood Puppet: Waterbender fighting during full moon at critical HP (attacker <= 30% or victim <= 25%)
            if (data.hasBendingId(BendingStyleIds.WATER) && data.getAbilityData("blood_puppet").isLocked()
                    && level.getMoonPhase() == 0) {
                boolean lowAttacker = attacker.getHealth() <= attacker.getMaxHealth() * 0.30F;
                boolean lowVictim = victim.getHealth() <= victim.getMaxHealth() * 0.25F;
                if (lowAttacker || lowVictim) {
                    unlockElement(attacker, BendingStyleIds.BLOOD);
                    unlockAbility(attacker, "blood_puppet");
                }
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!ConfigSkills.isHardcoreCanonUnlock()) {
            return;
        }
        if (event.getSource().getEntity() instanceof ServerPlayer killer) {
            BendingData data = BendingData.get(killer);
            if (data == null) {
                return;
            }
            // 1. Water: defeat an EntityWaterbender
            if (event.getEntity() instanceof EntityWaterbender && !data.hasBendingId(BendingStyleIds.WATER)) {
                unlockElement(killer, BendingStyleIds.WATER);
            }
            // 10. Sand: defeat an enemy while standing on sand
            if (data.hasBendingId(BendingStyleIds.EARTH) && !data.hasBendingId(BendingStyleIds.SAND)) {
                BlockState below = killer.level().getBlockState(killer.blockPosition().below());
                if (below.is(BlockTags.SAND)) {
                    unlockElement(killer, BendingStyleIds.SAND);
                }
            }
        }
    }

    private static boolean isNearHeatSource(ServerLevel level, BlockPos center, int radius) {
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-radius, -2, -radius), center.offset(radius, 2, radius))) {
            BlockState st = level.getBlockState(p);
            if (st.is(Blocks.LAVA) || st.is(Blocks.CAMPFIRE) || st.is(Blocks.SOUL_CAMPFIRE) || st.is(Blocks.FIRE)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isWearingGliderOrElytra(ServerPlayer player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return chest.is(Items.ELYTRA)
                || chest.is(AvatarItems.BASIC_GLIDER.get())
                || chest.is(AvatarItems.MASTER_GLIDER.get());
    }

    private static boolean hasMasteredAir(BendingData data) {
        BendingStyle air = BendingStyles.get(BendingStyleIds.AIR);
        if (air == null) {
            return false;
        }
        int mastered = 0;
        int required = 0;
        for (Ability ab : air.getAllAbilities()) {
            if ("flight".equals(ab.getName()) || "spirit_projection".equals(ab.getName())) {
                continue;
            }
            required++;
            AbilityData ad = data.getAbilityData(ab.getName());
            if (!ad.isLocked() && (ad.getLevel() >= 3 || ad.isMaxLevel())) {
                mastered++;
            }
        }
        return required > 0 && mastered >= required;
    }

    private static int findDistanceToGround(ServerLevel level, BlockPos start, int maxDepth) {
        for (int d = 1; d <= maxDepth; d++) {
            BlockPos p = start.below(d);
            if (!level.getBlockState(p).isAir()) {
                return d;
            }
        }
        return maxDepth + 1;
    }
}
