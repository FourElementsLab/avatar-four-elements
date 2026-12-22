package com.crowsofwar.avatar.common;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityAirGust;
import com.crowsofwar.avatar.entity.EntityAirblade;
import com.crowsofwar.avatar.entity.EntityAvatarLightning;
import com.crowsofwar.avatar.entity.EntityFireball;
import com.crowsofwar.avatar.entity.EntityFlames;
import com.crowsofwar.avatar.entity.EntityEarthspike;
import com.crowsofwar.avatar.entity.EntityFloatingBlock;
import com.crowsofwar.avatar.entity.EntityRavine;
import com.crowsofwar.avatar.entity.EntityWallSegment;
import com.crowsofwar.avatar.entity.EntityIcePrison;
import com.crowsofwar.avatar.entity.EntityIceShard;
import com.crowsofwar.avatar.entity.EntityIceShield;
import com.crowsofwar.avatar.entity.EntityLightningArc;
import com.crowsofwar.avatar.entity.EntityLightningSpear;
import com.crowsofwar.avatar.entity.EntityMetalCable;
import com.crowsofwar.avatar.entity.EntityTornado;
import com.crowsofwar.avatar.entity.EntityWaterArc;
import com.crowsofwar.avatar.entity.EntityWaterBubble;
import com.crowsofwar.avatar.entity.EntityWaterCannon;
import com.crowsofwar.avatar.entity.EntityWave;
import com.crowsofwar.avatar.entity.data.IFireEntity;
import com.crowsofwar.avatar.entity.data.IWaterEntity;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Cross-element combo interaction system (6 canonical elemental reactions):
 * 1. Water + Fire -> Steam Cloud (extinguishes fire, white steam cloud, Blindness & Slowness in 5-block radius)
 * 2. Water + Lightning -> Chain Shock (+30% damage, arcs to 2-3 nearby wet enemies within 6 blocks)
 * 3. Fire + Air -> Fire Tornado (ignites/spawns fiery vortex respecting FireKarmaHandler color)
 * 4. Earth + Air -> Earth Shrapnel (shatters floating block into a fast cone of rock/dust shrapnel + Blindness)
 * 5. Metal + Lightning -> Metal Overload (+50% damage + 1s stun + sparks on metal armor / MetalCable targets)
 * 6. Ice/Water + Air -> Ice Shrapnel (shatters ice/water projectile into sharp ice shards cone + Slowness)
 *
 * Also preserves the Hardcore Lavabending unlock hook when Earth hits lava/magma.
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class ElementInteractionHandler {
    private static final long PAIR_COOLDOWN_TICKS = 25L; // 1.25s cooldown per object pair
    private static final long WET_MARK_TICKS = 100L;     // 5s wet status after water attack
    private static final long METAL_MARK_TICKS = 80L;    // 4s metal-bound status after MetalCable hit
    private static final long EARTH_MARK_TICKS = 80L;    // 4s earth-struck status for Water+Earth Mud Trap

    private static final DustParticleOptions SAND_DUST = new DustParticleOptions(new Vector3f(0.82F, 0.74F, 0.52F), 1.4F);
    private static final DustParticleOptions SHOCK_BLUE_WHITE = new DustParticleOptions(new Vector3f(0.68F, 0.92F, 1.0F), 1.15F);
    private static final DustParticleOptions STEAM_FOG = new DustParticleOptions(new Vector3f(0.95F, 0.97F, 1.0F), 2.35F);
    private static final DustParticleOptions MUD_BROWN = new DustParticleOptions(new Vector3f(0.32F, 0.24F, 0.18F), 1.45F);

    /** Per-pair cooldown tracker: key -> expiry gameTime tick. */
    private static final Map<String, Long> PAIR_COOLDOWNS = new ConcurrentHashMap<>();
    /** Entities recently soaked by a waterbending attack: entity UUID -> expiry gameTime tick. */
    private static final Map<UUID, Long> RECENTLY_WET = new ConcurrentHashMap<>();
    /** Entities recently hit/bound by EntityMetalCable: entity UUID -> expiry gameTime tick. */
    private static final Map<UUID, Long> RECENTLY_METAL_BOUND = new ConcurrentHashMap<>();
    /** Entities recently hit by an earthbending attack: entity UUID -> expiry gameTime tick. */
    private static final Map<UUID, Long> RECENTLY_EARTH_HIT = new ConcurrentHashMap<>();
    /** Active ignited Fire Tornadoes: tornado UUID -> FireColor. */
    private static final Map<UUID, FireColor> IGNITED_TORNADOES = new ConcurrentHashMap<>();
    /** Ice shards spawned by Ice Shrapnel combo (prevents re-triggering the same AirGust). */
    private static final Set<UUID> COMBO_SHARDS = ConcurrentHashMap.newKeySet();
    /** Re-entrancy guard for Chain Shock secondary lightning damage. */
    private static final ThreadLocal<Boolean> IN_CHAIN_SHOCK = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private static final class SteamCloudZone {
        final Vec3 pos;
        @Nullable final UUID ownerId;
        int ticksRemaining;
        int age = 0;

        SteamCloudZone(Vec3 pos, @Nullable UUID ownerId, int durationTicks) {
            this.pos = pos;
            this.ownerId = ownerId;
            this.ticksRemaining = durationTicks;
        }
    }

    /** Active lingering Steam Clouds per dimension. */
    private static final Map<ResourceKey<Level>, List<SteamCloudZone>> ACTIVE_STEAM_CLOUDS = new ConcurrentHashMap<>();

    private ElementInteractionHandler() {
    }

    private static boolean canTriggerPair(ServerLevel level, String comboKey, Entity a, Entity b) {
        long now = level.getGameTime();
        int idA = a.getId();
        int idB = b.getId();
        int lo = Math.min(idA, idB);
        int hi = Math.max(idA, idB);
        String key = comboKey + ":" + lo + ":" + hi;

        Long expiry = PAIR_COOLDOWNS.get(key);
        if (expiry != null && now < expiry) {
            return false;
        }
        PAIR_COOLDOWNS.put(key, now + PAIR_COOLDOWN_TICKS);
        if (PAIR_COOLDOWNS.size() > 256) {
            PAIR_COOLDOWNS.entrySet().removeIf(e -> e.getValue() <= now);
        }
        return true;
    }

    private static boolean isWet(ServerLevel level, LivingEntity entity) {
        if (entity.isInWaterOrRain()) {
            return true;
        }
        Long expiry = RECENTLY_WET.get(entity.getUUID());
        if (expiry != null) {
            if (level.getGameTime() <= expiry) {
                return true;
            }
            RECENTLY_WET.remove(entity.getUUID());
        }
        return !level.getEntitiesOfClass(AvatarEntity.class, entity.getBoundingBox().inflate(2.5), ElementInteractionHandler::isWaterProjectile).isEmpty();
    }

    private static void markWet(ServerLevel level, LivingEntity entity) {
        long now = level.getGameTime();
        RECENTLY_WET.put(entity.getUUID(), now + WET_MARK_TICKS);
        if (RECENTLY_WET.size() > 256) {
            RECENTLY_WET.entrySet().removeIf(e -> e.getValue() <= now);
        }
    }

    private static boolean isMetalBound(ServerLevel level, LivingEntity entity) {
        Long expiry = RECENTLY_METAL_BOUND.get(entity.getUUID());
        if (expiry != null) {
            if (level.getGameTime() <= expiry) {
                return true;
            }
            RECENTLY_METAL_BOUND.remove(entity.getUUID());
        }
        return !level.getEntitiesOfClass(EntityMetalCable.class, entity.getBoundingBox().inflate(3.0)).isEmpty();
    }

    private static void markMetalBound(ServerLevel level, LivingEntity entity) {
        long now = level.getGameTime();
        RECENTLY_METAL_BOUND.put(entity.getUUID(), now + METAL_MARK_TICKS);
        if (RECENTLY_METAL_BOUND.size() > 256) {
            RECENTLY_METAL_BOUND.entrySet().removeIf(e -> e.getValue() <= now);
        }
    }

    private static boolean isWaterProjectile(Entity entity) {
        return entity instanceof IWaterEntity
                || entity instanceof EntityWaterArc
                || entity instanceof EntityWave
                || entity instanceof EntityWaterBubble
                || entity instanceof EntityWaterCannon;
    }

    private static boolean isEarthHitRecently(ServerLevel level, LivingEntity entity) {
        Long expiry = RECENTLY_EARTH_HIT.get(entity.getUUID());
        if (expiry != null) {
            if (level.getGameTime() <= expiry) {
                return true;
            }
            RECENTLY_EARTH_HIT.remove(entity.getUUID());
        }
        return false;
    }

    private static void markEarthHit(ServerLevel level, LivingEntity entity) {
        long now = level.getGameTime();
        RECENTLY_EARTH_HIT.put(entity.getUUID(), now + EARTH_MARK_TICKS);
        if (RECENTLY_EARTH_HIT.size() > 256) {
            RECENTLY_EARTH_HIT.entrySet().removeIf(e -> e.getValue() <= now);
        }
    }

    private static boolean isEarthProjectile(Entity entity) {
        return entity instanceof EntityFloatingBlock
                || entity instanceof EntityEarthspike
                || entity instanceof EntityRavine
                || entity instanceof EntityWallSegment;
    }

    private static boolean isLightningProjectile(Entity entity) {
        return entity instanceof EntityLightningArc
                || entity instanceof EntityLightningSpear
                || entity instanceof EntityAvatarLightning;
    }

    private static boolean isFireProjectile(Entity entity) {
        return entity instanceof IFireEntity
                || entity instanceof EntityFireball
                || entity instanceof EntityFlames;
    }

    private static boolean isIceOrWaterProjectile(Entity entity) {
        return entity instanceof EntityIceShard
                || entity instanceof EntityIcePrison
                || entity instanceof EntityIceShield
                || isWaterProjectile(entity);
    }

    private static boolean isLightningAttack(@Nullable Entity direct, DamageSource source) {
        return direct instanceof EntityLightningArc
                || direct instanceof EntityLightningSpear
                || direct instanceof EntityAvatarLightning
                || AvatarDamageSource.isLightningDamage(source);
    }

    private static void notifyCombo(@Nullable LivingEntity actor, @Nullable LivingEntity otherActor, String langKey, ChatFormatting color) {
        Component msg = Component.translatable(langKey).withStyle(color, ChatFormatting.BOLD);
        if (actor instanceof ServerPlayer sp) {
            sp.displayClientMessage(msg, true);
        }
        if (otherActor instanceof ServerPlayer sp && otherActor != actor) {
            sp.displayClientMessage(msg, true);
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof AvatarEntity entity) || entity.level().isClientSide || !entity.isAlive()) {
            return;
        }
        if (!(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        // Sustain active ignited Fire Tornadoes with karma-colored spiral flames and burning aura
        if (entity instanceof EntityTornado tornado) {
            FireColor fireColor = IGNITED_TORNADOES.get(tornado.getUUID());
            if (fireColor != null) {
                tickFireTornado(serverLevel, tornado, fireColor);
            }
        }

        if (entity.tickCount % 2 != 0) {
            return;
        }

        // 7. Lightning into Water Surface -> Electrified Water (chain shock across all mobs in water)
        if (isLightningProjectile(entity) && !Boolean.TRUE.equals(IN_CHAIN_SHOCK.get())) {
            boolean inWater = serverLevel.getFluidState(entity.blockPosition()).is(FluidTags.WATER)
                    || serverLevel.getFluidState(entity.blockPosition().below()).is(FluidTags.WATER);
            if (inWater && canTriggerPair(serverLevel, "electrified_water", entity, entity)) {
                triggerElectrifiedWater(serverLevel, entity.position(), entity.getOwner(), entity);
                return;
            }
        }

        // Hook for Hardcore Lavabending unlock: Earth attack hits lava/magma
        if (entity instanceof EntityFloatingBlock && entity.getOwner() != null) {
            if (serverLevel.getBlockState(entity.blockPosition()).is(Blocks.LAVA)
                    || serverLevel.getBlockState(entity.blockPosition().below()).is(Blocks.LAVA)
                    || serverLevel.getBlockState(entity.blockPosition().below()).is(Blocks.MAGMA_BLOCK)) {
                HardcoreUnlockHandler.onEarthHitLava(entity.getOwner());
            }
        }

        // Clean up expired combo shard markers once shard ages out
        if (entity instanceof EntityIceShard && COMBO_SHARDS.contains(entity.getUUID())) {
            if (entity.tickCount > 40) {
                COMBO_SHARDS.remove(entity.getUUID());
            }
            return;
        }

        List<AvatarEntity> nearby = serverLevel.getEntitiesOfClass(
                AvatarEntity.class,
                entity.getBoundingBox().inflate(1.35),
                other -> other != entity && other.isAlive()
        );
        if (nearby.isEmpty()) {
            return;
        }

        for (AvatarEntity other : nearby) {
            // 1. Water + Fire -> Steam Cloud
            if (isWaterProjectile(entity) && isFireProjectile(other)) {
                if (canTriggerPair(serverLevel, "steam", entity, other)) {
                    triggerSteamCloud(serverLevel, entity.position().lerp(other.position(), 0.5), entity.getOwner(), other.getOwner());
                    entity.discard();
                    other.discard();
                    return;
                }
            }

            // 3. Fire + Air -> Fire Tornado (Fireball/Flames + Tornado OR AirGust)
            if (isFireProjectile(entity) && (other instanceof EntityTornado || other instanceof EntityAirGust)) {
                if (canTriggerPair(serverLevel, "fire_tornado", entity, other)) {
                    LivingEntity owner = entity.getOwner() != null ? entity.getOwner() : other.getOwner();
                    if (other instanceof EntityTornado tornado) {
                        triggerFireTornado(serverLevel, tornado, owner, other.getOwner());
                    } else {
                        triggerFireTornadoFromGust(serverLevel, (EntityAirGust) other, owner);
                        other.discard();
                    }
                    entity.discard();
                    return;
                }
            }

            // 4. Earth + Air -> Earth Shrapnel (AirGust hits FloatingBlock)
            if (entity instanceof EntityAirGust && other instanceof EntityFloatingBlock fb) {
                if (canTriggerPair(serverLevel, "earth_shrapnel", entity, fb)) {
                    LivingEntity owner = entity.getOwner() != null ? entity.getOwner() : fb.getOwner();
                    triggerEarthShrapnel(serverLevel, fb.position(), fb.getBlockState(), owner, fb.getOwner(), entity.velocity());
                    fb.discard();
                    entity.discard();
                    return;
                }
            }

            // 8. Water + Earth -> Mud Trap (4.5-block mud zone + heavy Slowness IV)
            if (isWaterProjectile(entity) && isEarthProjectile(other)) {
                if (canTriggerPair(serverLevel, "mud_trap", entity, other)) {
                    LivingEntity owner = entity.getOwner() != null ? entity.getOwner() : other.getOwner();
                    triggerMudTrap(serverLevel, entity.position().lerp(other.position(), 0.5), owner, other.getOwner());
                    entity.discard();
                    return;
                }
            }

            // 6. Ice/Water + Air -> Ice Shrapnel (AirGust/Airblade + Ice/Water projectile)
            if ((entity instanceof EntityAirGust || entity instanceof EntityAirblade)
                    && isIceOrWaterProjectile(other)
                    && !COMBO_SHARDS.contains(other.getUUID())) {
                if (canTriggerPair(serverLevel, "ice_shrapnel", entity, other)) {
                    LivingEntity owner = entity.getOwner() != null ? entity.getOwner() : other.getOwner();
                    triggerIceShrapnel(serverLevel, other.position(), owner, other.getOwner(), entity.velocity());
                    other.discard();
                    entity.discard();
                    return;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel serverLevel)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        Entity direct = source.getDirectEntity();
        LivingEntity attacker = source.getEntity() instanceof LivingEntity l ? l : null;

        // Track wet status after any waterbending hit (for Water + Lightning combo)
        if (isWaterProjectile(direct) || AvatarDamageSource.isWaterDamage(source)) {
            markWet(serverLevel, victim);
        }

        // Track earthbending hit status & trigger Water + Earth -> Mud Trap on sequential hits
        boolean isEarthHit = isEarthProjectile(direct) || AvatarDamageSource.isEarthDamage(source);
        boolean isWaterHit = isWaterProjectile(direct) || AvatarDamageSource.isWaterDamage(source);
        if (isEarthHit) {
            if (isWet(serverLevel, victim) && canTriggerPair(serverLevel, "mud_trap_hit", victim, direct != null ? direct : victim)) {
                triggerMudTrap(serverLevel, victim.position(), attacker, victim);
            }
            markEarthHit(serverLevel, victim);
        } else if (isWaterHit && isEarthHitRecently(serverLevel, victim)) {
            if (canTriggerPair(serverLevel, "mud_trap_hit", victim, direct != null ? direct : victim)) {
                triggerMudTrap(serverLevel, victim.position(), attacker, victim);
            }
        }

        // Track MetalCable hit status (for Metal + Lightning combo)
        if (direct instanceof EntityMetalCable) {
            markMetalBound(serverLevel, victim);
        }

        // 1b. Water hitting burning target OR Fire hitting wet target -> Steam Cloud
        boolean waterOnBurning = (isWaterProjectile(direct) || AvatarDamageSource.isWaterDamage(source)) && victim.isOnFire();
        boolean fireOnWet = (isFireProjectile(direct) || AvatarDamageSource.isFireDamage(source)) && victim.isInWaterOrRain();
        if (waterOnBurning || fireOnWet) {
            Entity pairRef = direct != null ? direct : (attacker != null ? attacker : victim);
            if (canTriggerPair(serverLevel, "steam_hit", victim, pairRef)) {
                victim.clearFire();
                triggerSteamCloud(serverLevel, victim.position().add(0.0, 1.0, 0.0), attacker, victim);
            }
        }

        // 2 & 5. Lightning combos: Chain Shock on wet targets & Metal Overload (+50% dmg + 1s stun)
        if (isLightningAttack(direct, source) && !Boolean.TRUE.equals(IN_CHAIN_SHOCK.get())) {
            Entity pairRef = direct != null ? direct : (attacker != null ? attacker : victim);

            // 2. Water + Lightning -> Chain Shock (+30% dmg + jump to 2-3 nearby wet enemies within 6 blocks)
            if (isWet(serverLevel, victim) && canTriggerPair(serverLevel, "chain_shock", victim, pairRef)) {
                float boosted = event.getAmount() * 1.30F;
                event.setAmount(boosted);
                if (victim.isInWaterOrBubble()) {
                    triggerElectrifiedWater(serverLevel, victim.position(), attacker, victim);
                } else {
                    triggerChainShock(serverLevel, victim, attacker, boosted * 0.70F);
                    notifyCombo(attacker, victim, "avatar.combo.chain_shock", ChatFormatting.AQUA);
                }
            }

            // 5. Metal + Lightning -> Metal Overload (+50% dmg + 1s stun + sparks)
            boolean hasMetalArmor = isWearingMetalArmor(victim);
            boolean hasCable = isMetalBound(serverLevel, victim);
            if ((hasMetalArmor || hasCable) && canTriggerPair(serverLevel, "metal_overload", victim, pairRef)) {
                event.setAmount(event.getAmount() * 1.50F);
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 6)); // 1s stun
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 1));
                victim.setDeltaMovement(Vec3.ZERO);
                victim.hurtMarked = true;
                Vec3 mp = victim.position().add(0.0, 1.0, 0.0);
                serverLevel.sendParticles(ParticleTypes.FLASH, mp.x, mp.y, mp.z, 1, 0.0, 0.0, 0.0, 0.0);
                serverLevel.sendParticles(AvatarParticles.ELECTRICITY.get(), mp.x, mp.y, mp.z, 26, 0.55, 0.7, 0.55, 0.1);
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, mp.x, mp.y, mp.z, 32, 0.65, 0.75, 0.65, 0.18);
                serverLevel.sendParticles(ParticleTypes.END_ROD, mp.x, mp.y, mp.z, 14, 0.4, 0.5, 0.4, 0.12);
                spawnShockwaveRing(serverLevel, ParticleTypes.ELECTRIC_SPARK, mp, 1.5, 22, 0.08);
                serverLevel.playSound(null, victim.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.85F, 1.55F);
                serverLevel.playSound(null, victim.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.80F, 1.45F);
                notifyCombo(attacker, victim, "avatar.combo.metal_overload", ChatFormatting.YELLOW);
            }
        }
    }

    // ==================== 1. STEAM CLOUD (Water + Fire) ====================
    private static void triggerSteamCloud(ServerLevel level, Vec3 pos, @Nullable LivingEntity owner, @Nullable LivingEntity secondary) {
        // Initial dense thermal steam blast VFX
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y + 0.6, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.FLASH, pos.x, pos.y + 0.45, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(STEAM_FOG, pos.x, pos.y + 0.8, pos.z, 55, 2.8, 1.6, 2.8, 0.04);
        level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 0.5, pos.z, 115, 2.9, 1.6, 2.9, 0.11);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.x, pos.y + 0.9, pos.z, 55, 2.5, 1.4, 2.5, 0.045);
        level.sendParticles(ParticleTypes.POOF, pos.x, pos.y + 0.6, pos.z, 45, 2.3, 1.3, 2.3, 0.16);
        spawnShockwaveRing(level, ParticleTypes.CLOUD, pos.add(0.0, 0.3, 0.0), 2.4, 28, 0.09);
        spawnShockwaveRing(level, ParticleTypes.CLOUD, pos.add(0.0, 1.1, 0.0), 3.8, 36, 0.07);
        spawnShockwaveRing(level, ParticleTypes.POOF, pos.add(0.0, 1.8, 0.0), 4.6, 32, 0.06);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 1.35F, 0.78F);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.55F, 1.45F);

        DamageSource scaldSource = owner != null
                ? level.damageSources().indirectMagic(owner, owner)
                : level.damageSources().magic();

        List<LivingEntity> affected = level.getEntitiesOfClass(
                LivingEntity.class,
                new AABB(pos, pos).inflate(5.5),
                LivingEntity::isAlive
        );
        for (LivingEntity target : affected) {
            target.clearFire();
            if (owner == null || (target != owner && DamageUtils.isDamageable(owner, target))) {
                // Thermal pushback away from blast center
                Vec3 away = target.position().subtract(pos);
                Vec3 horiz = new Vec3(away.x, 0.0, away.z);
                if (horiz.lengthSqr() > 0.001) {
                    horiz = horiz.normalize();
                } else {
                    horiz = new Vec3(1.0, 0.0, 0.0);
                }
                target.setDeltaMovement(target.getDeltaMovement().add(horiz.x * 0.75, 0.28, horiz.z * 0.75));
                target.hurtMarked = true;

                // Scalding thermal blast damage (3.5) + Blindness, Slowness II & Weakness
                target.hurt(scaldSource, 3.5F);
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));         // 5.0s
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1)); // 5.0s
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));          // 5.0s
            }
        }

        // Spawn persistent 4.5s (90-tick) billowing Steam Cloud zone
        List<SteamCloudZone> zones = ACTIVE_STEAM_CLOUDS.computeIfAbsent(level.dimension(), k -> new CopyOnWriteArrayList<>());
        if (zones.size() >= 24) {
            zones.remove(0);
        }
        zones.add(new SteamCloudZone(pos, owner != null ? owner.getUUID() : null, 100));
        notifyCombo(owner, secondary, "avatar.combo.steam_cloud", ChatFormatting.WHITE);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        List<SteamCloudZone> zones = ACTIVE_STEAM_CLOUDS.get(level.dimension());
        if (zones == null || zones.isEmpty()) {
            return;
        }
        for (SteamCloudZone zone : zones) {
            zone.age++;
            zone.ticksRemaining--;
            if (zone.ticksRemaining <= 0) {
                zones.remove(zone);
                continue;
            }

            // Dense billowing boiling steam screen every 2 ticks (tapers smoothly in final second)
            if (zone.age % 2 == 0) {
                float fade = zone.ticksRemaining < 20 ? zone.ticksRemaining / 20.0F : 1.0F;
                int fogCount = Math.max(4, (int) (26 * fade));
                int cloudCount = Math.max(6, (int) (28 * fade));
                int smokeCount = Math.max(4, (int) (16 * fade));
                int poofCount = Math.max(3, (int) (12 * fade));
                level.sendParticles(STEAM_FOG, zone.pos.x, zone.pos.y + 1.0, zone.pos.z, fogCount, 3.1, 1.5, 3.1, 0.02);
                level.sendParticles(ParticleTypes.CLOUD, zone.pos.x, zone.pos.y + 0.8, zone.pos.z, cloudCount, 3.0, 1.5, 3.0, 0.04);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, zone.pos.x, zone.pos.y + 1.1, zone.pos.z, smokeCount, 2.8, 1.3, 2.8, 0.03);
                level.sendParticles(ParticleTypes.POOF, zone.pos.x, zone.pos.y + 0.5, zone.pos.z, poofCount, 2.5, 1.1, 2.5, 0.05);
            }

            // Soft sizzling steam ambience
            if (zone.age % 18 == 0) {
                level.playSound(null, zone.pos.x, zone.pos.y, zone.pos.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 0.42F, 1.15F);
            }

            // Every 1s (20 ticks): refresh Blindness/Slowness & deal light scalding steam damage (1.0)
            if (zone.age % 20 == 0) {
                LivingEntity owner = null;
                if (zone.ownerId != null) {
                    Entity e = level.getEntity(zone.ownerId);
                    if (e instanceof LivingEntity le) {
                        owner = le;
                    }
                }
                DamageSource scald = owner != null
                        ? level.damageSources().indirectMagic(owner, owner)
                        : level.damageSources().magic();

                List<LivingEntity> inside = level.getEntitiesOfClass(
                        LivingEntity.class,
                        new AABB(zone.pos, zone.pos).inflate(5.2),
                        LivingEntity::isAlive
                );
                for (LivingEntity target : inside) {
                    target.clearFire();
                    if (owner == null || (target != owner && DamageUtils.isDamageable(owner, target))) {
                        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0));
                        target.hurt(scald, 1.5F);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE_STEAM_CLOUDS.clear();
    }

    // ==================== 2. CHAIN SHOCK (Water + Lightning) ====================
    private static void triggerChainShock(ServerLevel level, LivingEntity origin, @Nullable LivingEntity attacker, float chainDamage) {
        Vec3 op = origin.position().add(0.0, 1.0, 0.0);
        level.sendParticles(ParticleTypes.FLASH, op.x, op.y, op.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(SHOCK_BLUE_WHITE, op.x, op.y, op.z, 26, 0.5, 0.6, 0.5, 0.08);
        level.sendParticles(AvatarParticles.ELECTRICITY.get(), op.x, op.y, op.z, 22, 0.45, 0.55, 0.45, 0.08);
        spawnShockwaveRing(level, ParticleTypes.ELECTRIC_SPARK, op, 1.6, 20, 0.09);
        level.playSound(null, origin.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.05F, 1.45F);
        level.playSound(null, origin.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.45F, 1.65F);

        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                origin.getBoundingBox().inflate(6.0),
                e -> e != origin && e != attacker && e.isAlive() && isWet(level, e)
        );
        int jumps = 0;
        IN_CHAIN_SHOCK.set(Boolean.TRUE);
        try {
            for (LivingEntity target : candidates) {
                if (jumps >= 3) {
                    break;
                }
                if (attacker == null || DamageUtils.isDamageable(attacker, target)) {
                    jumps++;
                    target.hurt(AvatarDamageSource.causeLightningDamage(level, origin, attacker), Math.max(2.5F, chainDamage));
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
                    spawnLightningArcParticles(level, origin.position().add(0.0, 1.0, 0.0), target.position().add(0.0, 1.0, 0.0));
                    level.sendParticles(AvatarParticles.ELECTRICITY.get(), target.getX(), target.getY() + 1.0, target.getZ(), 14, 0.35, 0.5, 0.35, 0.06);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.3, 0.4, 0.3, 0.08);
                }
            }
        } finally {
            IN_CHAIN_SHOCK.set(Boolean.FALSE);
        }
    }

    private static void spawnLightningArcParticles(ServerLevel level, Vec3 from, Vec3 to) {
        int steps = 16;
        for (int i = 1; i < steps; i++) {
            double t = i / (double) steps;
            Vec3 pt = from.lerp(to, t);
            double amp = 0.35 * Math.sin(t * Math.PI);
            double jx = (level.random.nextDouble() - 0.5) * amp;
            double jy = (level.random.nextDouble() - 0.5) * amp;
            double jz = (level.random.nextDouble() - 0.5) * amp;
            level.sendParticles(SHOCK_BLUE_WHITE, pt.x + jx, pt.y + jy, pt.z + jz, 2, 0.03, 0.03, 0.03, 0.0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pt.x + jx, pt.y + jy, pt.z + jz, 1, 0.02, 0.02, 0.02, 0.04);
            if (i % 3 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, pt.x + jx, pt.y + jy, pt.z + jz, 1, 0.01, 0.01, 0.01, 0.01);
            }
        }
    }

    private static void spawnShockwaveRing(ServerLevel level, ParticleOptions particle, Vec3 center, double radius, int points, double speed) {
        for (int i = 0; i < points; i++) {
            double ang = (i / (double) points) * Math.PI * 2.0;
            double px = center.x + Math.cos(ang) * radius;
            double pz = center.z + Math.sin(ang) * radius;
            level.sendParticles(particle, px, center.y, pz, 1, 0.05, 0.05, 0.05, speed);
        }
    }

    // ==================== 3. FIRE TORNADO (Fire + Air) ====================
    private static void triggerFireTornado(ServerLevel level, EntityTornado tornado, @Nullable LivingEntity owner, @Nullable LivingEntity secondary) {
        FireColor fireColor = FireKarmaHandler.getFireColor(owner);
        IGNITED_TORNADOES.put(tornado.getUUID(), fireColor);
        tornado.setPullStrength(Math.max(tornado.getPullStrength(), 0.8F));

        spawnFireTornadoBurst(level, tornado.position(), fireColor);
        level.playSound(null, tornado.getX(), tornado.getY(), tornado.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.2F, 0.75F);
        level.playSound(null, tornado.getX(), tornado.getY(), tornado.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.9F, 0.85F);

        igniteTornadoEnemies(level, tornado, owner, 6.0F);
        notifyCombo(owner, secondary, "avatar.combo.fire_tornado", fireColor == FireColor.BLUE ? ChatFormatting.AQUA : (fireColor == FireColor.GOLDEN ? ChatFormatting.GOLD : ChatFormatting.RED));
    }

    private static void triggerFireTornadoFromGust(ServerLevel level, EntityAirGust gust, @Nullable LivingEntity owner) {
        EntityTornado tornado = AvatarEntities.TORNADO.get().create(level);
        if (tornado != null) {
            tornado.setPos(gust.getX(), gust.getY(), gust.getZ());
            if (owner != null) {
                tornado.setOwner(owner);
            }
            tornado.setLifeTime(100);
            tornado.setDamage(4.0F);
            tornado.setPullStrength(0.75F);
            Vec3 vel = gust.velocity();
            if (vel.lengthSqr() > 1.0E-4) {
                tornado.setVelocity(vel.normalize().scale(0.28));
            }
            level.addFreshEntity(tornado);
            triggerFireTornado(level, tornado, owner, gust.getOwner());
        }
    }

    private static void tickFireTornado(ServerLevel level, EntityTornado tornado, FireColor fireColor) {
        if (!tornado.isAlive() || tornado.tickCount > 240) {
            IGNITED_TORNADOES.remove(tornado.getUUID());
            return;
        }
        if (tornado.tickCount % 3 == 0) {
            DustParticleOptions outer = new DustParticleOptions(FireKarmaHandler.getFireRgb(fireColor), 1.45F);
            DustParticleOptions core = new DustParticleOptions(FireKarmaHandler.getCoreRgb(fireColor), 1.15F);
            double baseAngle = tornado.tickCount * 0.55;
            for (int i = 0; i < 8; i++) {
                double h = (i / 8.0) * 5.2;
                double radius = 0.55 + h * 0.36;
                double angle1 = baseAngle + i * 0.95;
                double angle2 = angle1 + Math.PI; // Twin counter-rotating helix strand
                double px1 = tornado.getX() + Math.cos(angle1) * radius;
                double pz1 = tornado.getZ() + Math.sin(angle1) * radius;
                double px2 = tornado.getX() + Math.cos(angle2) * radius;
                double pz2 = tornado.getZ() + Math.sin(angle2) * radius;
                double py = tornado.getY() + h;
                level.sendParticles(outer, px1, py, pz1, 1, 0.06, 0.06, 0.06, 0.01);
                level.sendParticles(core, px2, py + 0.1, pz2, 1, 0.05, 0.05, 0.05, 0.01);
            }
            if (tornado.tickCount % 6 == 0) {
                spawnShockwaveRing(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, tornado.position().add(0.0, 0.25, 0.0), 1.35, 10, 0.02);
            }
            if (fireColor == FireColor.BLUE) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, tornado.getX(), tornado.getY() + 1.5, tornado.getZ(), 4, 1.1, 1.5, 1.1, 0.03);
            } else if (fireColor == FireColor.GOLDEN) {
                level.sendParticles(ParticleTypes.END_ROD, tornado.getX(), tornado.getY() + 1.5, tornado.getZ(), 3, 1.0, 1.4, 1.0, 0.03);
                level.sendParticles(ParticleTypes.FLAME, tornado.getX(), tornado.getY() + 1.3, tornado.getZ(), 4, 1.1, 1.4, 1.1, 0.03);
            } else {
                level.sendParticles(AvatarParticles.FIRE.get(), tornado.getX(), tornado.getY() + 1.4, tornado.getZ(), 5, 1.1, 1.5, 1.1, 0.04);
            }
        }
        if (tornado.tickCount % 12 == 0) {
            igniteTornadoEnemies(level, tornado, tornado.getOwner(), 2.5F);
        }
    }

    private static void spawnFireTornadoBurst(ServerLevel level, Vec3 pos, FireColor fireColor) {
        level.sendParticles(ParticleTypes.FLASH, pos.x, pos.y + 1.2, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        spawnShockwaveRing(level, fireColor == FireColor.BLUE ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, pos.add(0.0, 0.4, 0.0), 2.2, 24, 0.08);
        DustParticleOptions outer = new DustParticleOptions(FireKarmaHandler.getFireRgb(fireColor), 1.6F);
        DustParticleOptions core = new DustParticleOptions(FireKarmaHandler.getCoreRgb(fireColor), 1.3F);
        level.sendParticles(outer, pos.x, pos.y + 1.4, pos.z, 34, 1.6, 1.8, 1.6, 0.08);
        level.sendParticles(core, pos.x, pos.y + 1.2, pos.z, 18, 1.1, 1.4, 1.1, 0.05);
        if (fireColor == FireColor.BLUE) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y + 1.2, pos.z, 24, 1.4, 1.6, 1.4, 0.06);
        } else if (fireColor == FireColor.GOLDEN) {
            level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + 1.4, pos.z, 16, 1.2, 1.5, 1.2, 0.06);
            level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 1.2, pos.z, 22, 1.4, 1.6, 1.4, 0.06);
        } else {
            level.sendParticles(AvatarParticles.FIRE.get(), pos.x, pos.y + 1.2, pos.z, 30, 1.5, 1.7, 1.5, 0.08);
            level.sendParticles(AvatarParticles.BIG_FLAME.get(), pos.x, pos.y + 1.0, pos.z, 14, 1.2, 1.4, 1.2, 0.05);
        }
    }

    private static void igniteTornadoEnemies(ServerLevel level, EntityTornado tornado, @Nullable LivingEntity owner, float damage) {
        List<LivingEntity> victims = level.getEntitiesOfClass(
                LivingEntity.class,
                tornado.getBoundingBox().inflate(5.5, 2.5, 5.5),
                e -> e.isAlive() && (owner == null || (e != owner && DamageUtils.isDamageable(owner, e)))
        );
        for (LivingEntity victim : victims) {
            victim.igniteForSeconds(5);
            victim.hurt(AvatarDamageSource.causeFireDamage(level, tornado, owner), damage);
            victim.setDeltaMovement(victim.getDeltaMovement().x, Math.max(victim.getDeltaMovement().y, 0.55), victim.getDeltaMovement().z);
            victim.hurtMarked = true;
        }
    }

    // ==================== 4. EARTH SHRAPNEL (Earth + Air) ====================
    private static void triggerEarthShrapnel(
            ServerLevel level,
            Vec3 pos,
            BlockState blockState,
            @Nullable LivingEntity owner,
            @Nullable LivingEntity secondary,
            Vec3 dirVel
    ) {
        Vec3 forward = dirVel.lengthSqr() > 1.0E-4
                ? dirVel.normalize()
                : (owner != null ? owner.getLookAngle().normalize() : new Vec3(0.0, 0.0, 1.0));

        BlockParticleOption rockParticle = new BlockParticleOption(
                ParticleTypes.BLOCK,
                blockState != null && !blockState.isAir() ? blockState : Blocks.STONE.defaultBlockState()
        );
        for (int step = 1; step <= 6; step++) {
            double dist = step * 1.15;
            double spread = 0.25 + step * 0.28;
            Vec3 pt = pos.add(forward.scale(dist));
            level.sendParticles(rockParticle, pt.x, pt.y + 0.5, pt.z, 10, spread, spread * 0.6, spread, 0.18);
            level.sendParticles(SAND_DUST, pt.x, pt.y + 0.5, pt.z, 7, spread, spread * 0.5, spread, 0.08);
        }
        level.sendParticles(ParticleTypes.FLASH, pos.x, pos.y + 0.6, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(AvatarParticles.AIR.get(), pos.x, pos.y + 0.4, pos.z, 26, 1.4, 0.8, 1.4, 0.12);
        level.sendParticles(ParticleTypes.CRIT, pos.x, pos.y + 0.6, pos.z, 24, 1.2, 0.7, 1.2, 0.25);
        spawnShockwaveRing(level, rockParticle, pos.add(0.0, 0.35, 0.0), 2.0, 24, 0.12);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.3F, 1.05F);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.60F, 1.45F);

        Vec3 coneCenter = pos.add(forward.scale(4.0));
        List<LivingEntity> victims = level.getEntitiesOfClass(
                LivingEntity.class,
                new AABB(coneCenter, coneCenter).inflate(5.5),
                e -> e.isAlive() && (owner == null || (e != owner && DamageUtils.isDamageable(owner, e)))
        );
        for (LivingEntity victim : victims) {
            Vec3 toVictim = victim.position().add(0.0, 0.8, 0.0).subtract(pos);
            double dist = toVictim.length();
            if (dist <= 8.5 && (dist < 1.8 || forward.dot(toVictim.normalize()) > 0.35)) {
                victim.hurt(AvatarDamageSource.causeEarthDamage(level, owner, owner), 6.5F);
                victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                victim.setDeltaMovement(victim.getDeltaMovement().add(forward.scale(0.75).add(0.0, 0.22, 0.0)));
                victim.hurtMarked = true;
            }
        }
        notifyCombo(owner, secondary, "avatar.combo.earth_shrapnel", ChatFormatting.GOLD);
    }

    // ==================== 6. ICE SHRAPNEL (Ice/Water + Air) ====================
    private static void triggerIceShrapnel(
            ServerLevel level,
            Vec3 pos,
            @Nullable LivingEntity owner,
            @Nullable LivingEntity secondary,
            Vec3 baseVel
    ) {
        Vec3 dir = baseVel.lengthSqr() > 1.0E-4
                ? baseVel.normalize()
                : (owner != null ? owner.getLookAngle().normalize() : new Vec3(0.0, 0.0, 1.0));

        // Spawn 6 sharp ice shards in a forward cone
        for (int i = 0; i < 6; i++) {
            EntityIceShard shard = AvatarEntities.ICE_SHARD.get().create(level);
            if (shard != null) {
                float angle = (i - 2.5F) * 0.16F;
                Vec3 rotated = dir.yRot(angle).add(0.0, (level.random.nextDouble() - 0.35) * 0.08, 0.0).normalize();
                shard.setPos(pos.x, pos.y + 0.35, pos.z);
                if (owner != null) {
                    shard.setOwner(owner);
                }
                shard.setDamage(4.5F);
                shard.setVelocity(rotated.scale(1.75));
                COMBO_SHARDS.add(shard.getUUID());
                level.addFreshEntity(shard);
            }
        }

        // Apply immediate cone frost splash + Slowness to enemies ahead
        Vec3 coneCenter = pos.add(dir.scale(3.5));
        List<LivingEntity> victims = level.getEntitiesOfClass(
                LivingEntity.class,
                new AABB(coneCenter, coneCenter).inflate(4.5),
                e -> e.isAlive() && (owner == null || (e != owner && DamageUtils.isDamageable(owner, e)))
        );
        for (LivingEntity victim : victims) {
            Vec3 toVictim = victim.position().add(0.0, 0.8, 0.0).subtract(pos);
            double dist = toVictim.length();
            if (dist <= 7.5 && (dist < 1.8 || dir.dot(toVictim.normalize()) > 0.35)) {
                victim.hurt(AvatarDamageSource.causeIceShardDamage(level, owner, owner), 3.5F);
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2)); // 3s Slowness III
            }
        }

        BlockParticleOption iceParticle = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());
        level.sendParticles(ParticleTypes.FLASH, pos.x, pos.y + 0.5, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.SNOWFLAKE, pos.x, pos.y + 0.4, pos.z, 40, 1.2, 0.7, 1.2, 0.12);
        level.sendParticles(iceParticle, pos.x, pos.y + 0.4, pos.z, 30, 1.0, 0.6, 1.0, 0.18);
        level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + 0.5, pos.z, 16, 0.8, 0.5, 0.8, 0.10);
        spawnShockwaveRing(level, ParticleTypes.SNOWFLAKE, pos.add(0.0, 0.4, 0.0), 2.1, 24, 0.08);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2F, 1.35F);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.5F);
        notifyCombo(owner, secondary, "avatar.combo.ice_shrapnel", ChatFormatting.AQUA);
    }

    // ==================== 7. ELECTRIFIED WATER (Lightning into Water) ====================
    private static void triggerElectrifiedWater(ServerLevel level, Vec3 pos, @Nullable LivingEntity attacker, @Nullable Entity sourceEntity) {
        level.sendParticles(ParticleTypes.FLASH, pos.x, pos.y + 0.3, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        spawnShockwaveRing(level, ParticleTypes.ELECTRIC_SPARK, pos.add(0.0, 0.2, 0.0), 3.0, 28, 0.08);
        spawnShockwaveRing(level, SHOCK_BLUE_WHITE, pos.add(0.0, 0.15, 0.0), 5.2, 36, 0.04);
        level.sendParticles(ParticleTypes.BUBBLE_POP, pos.x, pos.y + 0.15, pos.z, 35, 3.2, 0.25, 3.2, 0.05);
        level.sendParticles(AvatarParticles.ELECTRICITY.get(), pos.x, pos.y + 0.35, pos.z, 30, 2.8, 0.35, 2.8, 0.09);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.15F, 1.35F);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.55F, 1.55F);

        List<LivingEntity> waterTargets = level.getEntitiesOfClass(
                LivingEntity.class,
                new AABB(pos, pos).inflate(8.0, 3.0, 8.0),
                e -> e.isAlive()
                        && e != attacker
                        && (e.isInWaterOrBubble()
                        || level.getFluidState(e.blockPosition()).is(FluidTags.WATER)
                        || level.getFluidState(e.blockPosition().below()).is(FluidTags.WATER))
        );

        int shocked = 0;
        Vec3 prevPt = pos.add(0.0, 0.35, 0.0);
        IN_CHAIN_SHOCK.set(Boolean.TRUE);
        try {
            for (LivingEntity target : waterTargets) {
                if (shocked >= 8) {
                    break;
                }
                if (attacker == null || DamageUtils.isDamageable(attacker, target)) {
                    shocked++;
                    target.hurt(AvatarDamageSource.causeLightningDamage(level, sourceEntity, attacker), 5.5F);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 2)); // 1.75s shock
                    Vec3 tp = target.position().add(0.0, 0.85, 0.0);
                    spawnLightningArcParticles(level, prevPt, tp);
                    level.sendParticles(AvatarParticles.ELECTRICITY.get(), tp.x, tp.y, tp.z, 14, 0.35, 0.45, 0.35, 0.07);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, tp.x, tp.y, tp.z, 12, 0.35, 0.4, 0.35, 0.1);
                    prevPt = tp;
                }
            }
        } finally {
            IN_CHAIN_SHOCK.set(Boolean.FALSE);
        }
        notifyCombo(attacker, null, "avatar.combo.electrified_water", ChatFormatting.AQUA);
    }

    // ==================== 8. MUD TRAP (Water + Earth) ====================
    private static void triggerMudTrap(ServerLevel level, Vec3 pos, @Nullable LivingEntity owner, @Nullable LivingEntity secondary) {
        // Transform natural ground into temporary auto-restoring Mud (7 seconds)
        BattleScarHandler.applyMudTrapPatch(level, pos, 4.5, 140);

        BlockParticleOption mudParticle = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState());
        level.sendParticles(mudParticle, pos.x, pos.y + 0.45, pos.z, 55, 2.4, 0.45, 2.4, 0.16);
        level.sendParticles(MUD_BROWN, pos.x, pos.y + 0.35, pos.z, 36, 2.6, 0.35, 2.6, 0.05);
        level.sendParticles(ParticleTypes.SPLASH, pos.x, pos.y + 0.4, pos.z, 32, 2.3, 0.4, 2.3, 0.12);
        spawnShockwaveRing(level, mudParticle, pos.add(0.0, 0.25, 0.0), 3.6, 30, 0.08);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.MUD_PLACE, SoundSource.PLAYERS, 1.35F, 0.75F);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.95F, 0.65F);

        List<LivingEntity> victims = level.getEntitiesOfClass(
                LivingEntity.class,
                new AABB(pos, pos).inflate(4.6, 2.0, 4.6),
                e -> e.isAlive() && (owner == null || (e != owner && DamageUtils.isDamageable(owner, e)))
        );
        for (LivingEntity victim : victims) {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 3)); // 4.5s Slowness IV
            victim.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 90, 1));
            // Heavy mud suction suppresses jump escape
            Vec3 vel = victim.getDeltaMovement();
            victim.setDeltaMovement(vel.x * 0.25, Math.min(vel.y, -0.25), vel.z * 0.25);
            victim.hurtMarked = true;
        }
        notifyCombo(owner, secondary, "avatar.combo.mud_trap", ChatFormatting.GOLD);
    }

    private static boolean isWearingMetalArmor(LivingEntity entity) {
        for (ItemStack armor : entity.getArmorSlots()) {
            if (armor.getItem() instanceof ArmorItem ai) {
                if (ai.getMaterial().is(ArmorMaterials.IRON)
                        || ai.getMaterial().is(ArmorMaterials.CHAIN)
                        || ai.getMaterial().is(ArmorMaterials.NETHERITE)
                        || ai.getMaterial().is(ArmorMaterials.GOLD)) {
                    return true;
                }
            }
        }
        return false;
    }
}
