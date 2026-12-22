package com.crowsofwar.avatar.entity.mob;

import com.crowsofwar.avatar.common.AvatarAdvancements;
import com.crowsofwar.avatar.common.BossArenaGenerator;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.SpawnGroupData;
import com.crowsofwar.avatar.common.WorldCelestialEvents;
import com.crowsofwar.avatar.entity.EntityFloatingBlock;
import com.crowsofwar.avatar.entity.EntityLightningArc;
import com.crowsofwar.avatar.entity.EntityLightningSpear;
import com.crowsofwar.avatar.entity.EntityWaterArc;
import com.crowsofwar.avatar.registry.AvatarDataComponents;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.registry.AvatarItems;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Canonical Avatar boss: Hama the Bloodbender.
 * - ~220 HP, purple BossBar.
 * - Daytime: Water & Ice attacks.
 * - Nighttime (boosted during Full Moon): Bloodbending grip & throw with crimson particles.
 * - Vulnerability: striking her during the 1s bloodbending windup (melee, EarthControl, Lightning, or Spirit Seal)
 *   interrupts the grip and stuns her.
 * - Guaranteed drop: Bloodbending scroll + grants first_boss advancement.
 */
public class EntityHama extends Monster {
    private static final int BLOOD_WINDUP_TICKS = 34; // 1.7s clear telegraph & vulnerability window
    private static final int BLOOD_HOLD_TICKS = 20;   // 1.0s puppet hold before hurling

    private static final DustParticleOptions BLOOD_CRIMSON = new DustParticleOptions(new Vector3f(0.75F, 0.05F, 0.14F), 1.4F);
    private static final DustParticleOptions ICE_CYAN = new DustParticleOptions(new Vector3f(0.55F, 0.88F, 1.0F), 1.25F);

    private static final EntityDataAccessor<Boolean> SYNC_CHANNELING_BLOOD =
            SynchedEntityData.defineId(EntityHama.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.avatarmod.hama"),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private int waterCooldown = 45;
    private int bloodCooldown = 95;
    private int bloodWindupTicks = 0;
    private int bloodHoldTicks = 0;
    private int stunTicks = 0;

    public EntityHama(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 130;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.FOLLOW_RANGE, 36.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_CHANNELING_BLOOD, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean isChannelingBlood() {
        return this.entityData.get(SYNC_CHANNELING_BLOOD);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        if (name != null) {
            this.bossEvent.setName(this.getDisplayName());
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        // BossBar visibility is managed by proximity (~40 blocks) in customServerAiStep
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    private boolean isLowHpBloodPhase() {
        return this.getHealth() <= this.getMaxHealth() * 0.30F;
    }

    private boolean isBloodbendingTime(ServerLevel level) {
        return level.isNight() || WorldCelestialEvents.isFullMoon(level) || isLowHpBloodPhase();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        this.bossEvent.setColor(isLowHpBloodPhase() ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE);

        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (this.tickCount % 5 == 0) {
            BossArenaGenerator.updateBossBarProximity(
                    serverLevel, this, this.bossEvent, ParticleTypes.SPLASH, SoundEvents.WITCH_AMBIENT
            );
        }

        if (this.stunTicks > 0) {
            this.stunTicks--;
            this.getNavigation().stop();
            this.bloodWindupTicks = 0;
            this.bloodHoldTicks = 0;
            this.entityData.set(SYNC_CHANNELING_BLOOD, false);
            if (this.stunTicks % 4 == 0) {
                serverLevel.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + 1.8, this.getZ(), 4, 0.35, 0.2, 0.35, 0.02);
            }
            return;
        }

        if (com.crowsofwar.avatar.bending.bending.blood.BloodDrainHandler.isBendingBlocked(this)) {
            this.getNavigation().stop();
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            this.bloodWindupTicks = 0;
            this.bloodHoldTicks = 0;
            this.entityData.set(SYNC_CHANNELING_BLOOD, false);
            return;
        }

        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        double dist = this.distanceTo(target);
        boolean night = isBloodbendingTime(serverLevel);
        boolean fullMoon = WorldCelestialEvents.isFullMoon(serverLevel);

        if (this.waterCooldown > 0) this.waterCooldown--;
        if (this.bloodCooldown > 0) this.bloodCooldown--;

        // Phase A: 1.1s Bloodbending windup (VULNERABILITY WINDOW)
        if (this.bloodWindupTicks > 0) {
            this.getNavigation().stop();
            this.bloodWindupTicks++;
            serverLevel.sendParticles(BLOOD_CRIMSON, this.getX(), this.getY() + 1.2, this.getZ(), 6, 0.5, 0.5, 0.5, 0.02);
            serverLevel.sendParticles(BLOOD_CRIMSON, target.getX(), target.getY() + 1.0, target.getZ(), 5, 0.45, 0.6, 0.45, 0.02);
            if (this.bloodWindupTicks == 18) {
                serverLevel.playSound(null, target.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 0.85F, 1.0F);
            }
            if (this.bloodWindupTicks == BLOOD_WINDUP_TICKS - 5) {
                serverLevel.sendParticles(ParticleTypes.FLASH, this.getX(), this.getEyeY(), this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            }
            if (this.bloodWindupTicks >= BLOOD_WINDUP_TICKS) {
                this.bloodWindupTicks = 0;
                this.bloodHoldTicks = 1;
                serverLevel.playSound(null, target.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.1F, 0.85F);
            }
            return;
        }

        // Phase B: Bloodbending hold & violent throw
        if (this.bloodHoldTicks > 0) {
            this.getNavigation().stop();
            this.bloodHoldTicks++;
            if (dist <= 20.0) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 4, false, false));
                Vec3 lift = new Vec3(0.0, 0.14, 0.0);
                target.setDeltaMovement(target.getDeltaMovement().scale(0.25).add(lift));
                target.hurtMarked = true;
                serverLevel.sendParticles(BLOOD_CRIMSON, target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.4, 0.6, 0.4, 0.03);
            }
            if (this.bloodHoldTicks >= BLOOD_HOLD_TICKS) {
                this.bloodHoldTicks = 0;
                this.entityData.set(SYNC_CHANNELING_BLOOD, false);
                this.bloodCooldown = (fullMoon || isLowHpBloodPhase()) ? 95 : 140;
                Vec3 throwDir = target.position().subtract(this.position()).normalize();
                double strength = fullMoon ? 1.40 : 1.20;
                target.setDeltaMovement(throwDir.x * strength, 0.52, throwDir.z * strength);
                target.hurtMarked = true;
                target.hurt(AvatarDamageSource.causeWaterDamage(serverLevel, this, this), fullMoon ? 8.4F : 7.0F); // Full Moon capped at 1.20x
                serverLevel.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 1.0F, 0.8F);
            }
            return;
        }

        // Keep medium range
        if (dist > 13.0) {
            this.getNavigation().moveTo(target, 1.05);
        } else if (dist < 5.5) {
            Vec3 away = this.position().subtract(target.position()).normalize();
            this.getNavigation().moveTo(this.getX() + away.x * 5.0, this.getY(), this.getZ() + away.z * 5.0, 1.0);
        } else {
            this.getNavigation().stop();
        }

        // Night / Full Moon Bloodbending grip
        if (night && this.bloodCooldown <= 0 && dist <= 16.0 && this.hasLineOfSight(target)) {
            this.bloodWindupTicks = 1;
            this.entityData.set(SYNC_CHANNELING_BLOOD, true);
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 1.0F, 0.75F);
            if (target instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("avatar.boss.hama.blood_warn"), true);
            }
            return;
        }

        // Daytime & filler Water/Ice attack
        if (this.waterCooldown <= 0 && dist <= 24.0 && this.hasLineOfSight(target)) {
            fireWaterOrIceAttack(serverLevel, target, fullMoon);
            this.waterCooldown = fullMoon ? 48 : 58;
        }
    }

    private void fireWaterOrIceAttack(ServerLevel level, LivingEntity target, boolean fullMoon) {
        Vec3 start = this.getEyePosition().add(0.0, -0.1, 0.0);
        Vec3 aim = target.getEyePosition().subtract(start).normalize();

        EntityWaterArc arc = AvatarEntities.WATER_ARC.get().create(level);
        if (arc != null) {
            arc.setPos(start.x + aim.x * 1.1, start.y + aim.y * 1.1, start.z + aim.z * 1.1);
            arc.setOwner(this);
            arc.setDamage(fullMoon ? 6.6F : 5.5F); // Full Moon capped at 1.20x
            arc.setVelocity(aim.scale(1.45));
            level.addFreshEntity(arc);
        }
        // Ice shard chill effect when close/mid range
        for (int i = 1; i <= 5; i++) {
            Vec3 p = start.add(aim.scale(i * 0.7));
            level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 2, 0.15, 0.15, 0.15, 0.02);
            level.sendParticles(ICE_CYAN, p.x, p.y, p.z, 2, 0.12, 0.12, 0.12, 0.01);
        }
        if (this.distanceTo(target) <= 8.0) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
        }
        level.playSound(null, this.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 0.9F, 1.25F);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Canonical vulnerability: interrupting her during Bloodbending windup stuns her!
        if (!this.level().isClientSide && (this.bloodWindupTicks > 0 || this.bloodHoldTicks > 0) && amount >= 2.0F) {
            Entity direct = source.getDirectEntity();
            boolean heavyCounter = direct instanceof EntityFloatingBlock
                    || direct instanceof EntityLightningArc
                    || direct instanceof EntityLightningSpear
                    || AvatarDamageSource.isLightningDamage(source)
                    || AvatarDamageSource.isEarthDamage(source)
                    || source.getEntity() instanceof Player;
            if (heavyCounter) {
                this.bloodWindupTicks = 0;
                this.bloodHoldTicks = 0;
                this.entityData.set(SYNC_CHANNELING_BLOOD, false);
                this.stunTicks = 45;
                this.bloodCooldown = 130;
                this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 3));
                this.addEffect(new MobEffectInstance(MobEffects.GLOWING, 45, 0));
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.ENCHANTED_HIT, this.getX(), this.getY() + 1.2, this.getZ(), 18, 0.5, 0.5, 0.5, 0.1);
                }
                this.level().playSound(null, this.blockPosition(), SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 1.0F, 1.1F);
                if (source.getEntity() instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("avatar.boss.hama.interrupted"), true);
                }
                return super.hurt(source, amount * 1.35F);
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        ItemStack bloodScroll = new ItemStack(AvatarItems.SCROLL_BLOOD.get());
        bloodScroll.set(AvatarDataComponents.SCROLL_TIER.get(), 4);
        this.spawnAtLocation(bloodScroll);
        this.spawnAtLocation(new ItemStack(Items.PRISMARINE_CRYSTALS, 4 + this.random.nextInt(3)));
        this.spawnAtLocation(new ItemStack(Items.REDSTONE, 6 + this.random.nextInt(5)));
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        this.bossEvent.removeAllPlayers();
        if (cause.getEntity() instanceof ServerPlayer killer) {
            AvatarAdvancements.grant(killer, "boss_hama");
        }
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData spawnData) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData);
        if (spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION) {
            BossArenaGenerator.tryGenerateArena(level.getLevel(), this, BossArenaGenerator.ArenaType.HAMA);
        }
        return result;
    }

    public static boolean checkHamaSpawnRules(
            EntityType<EntityHama> type,
            ServerLevelAccessor level,
            MobSpawnType spawnType,
            BlockPos pos,
            RandomSource random
    ) {
        if (spawnType == MobSpawnType.SPAWNER || spawnType == MobSpawnType.COMMAND || spawnType == MobSpawnType.SPAWN_EGG) {
            return true;
        }
        if (!level.canSeeSky(pos)) {
            return false;
        }
        if (BossArenaGenerator.hasNearbyBoss(level, pos, BossArenaGenerator.DUPLICATE_BOSS_RADIUS)) {
            return false;
        }
        long dayTime = level.getLevel().getDayTime() % 24000L;
        boolean isNight = dayTime >= 13000L && dayTime <= 23000L;
        if (!isNight) {
            return false;
        }
        // Rare normally, slightly higher spawn probability during a Full Moon
        boolean fullMoon = level.getLevel().getMoonPhase() == 0;
        if (fullMoon ? random.nextInt(4) != 0 : random.nextInt(10) != 0) {
            return false;
        }
        return Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random);
    }
}
