package com.crowsofwar.avatar.entity.mob;

import com.crowsofwar.avatar.common.AvatarAdvancements;
import com.crowsofwar.avatar.common.BossArenaGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import com.crowsofwar.avatar.common.WorldCelestialEvents;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.registry.AvatarDataComponents;
import com.crowsofwar.avatar.registry.AvatarItems;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * First canonical Avatar boss: Combustion Man ("Sparky Sparky Boom Man").
 * - 280 HP, ServerBossEvent red boss bar.
 * - Keeps medium/long range, retreats when players close in.
 * - Main attack: 1.75s (35 ticks) forehead third-eye charge with glowing orange-white sparks & audio cue,
 *   then fires a fast explosive combustion beam.
 * - Canonical weakness: hitting him during the charge phase with ANY projectile (EarthControl stone, arrow,
 *   ice shard, etc.) or striking his head triggers a misfire & self-explosion (heavy critical damage + 2s stun
 *   + cancels the shot).
 * - Guaranteed drops: Combustionbending scroll + useful resources + grants first_boss advancement.
 */
public class EntityCombustionMan extends Monster {
    private static final int CHARGE_DURATION_TICKS = 44; // 2.20 seconds telegraph
    private static final int ATTACK_COOLDOWN_TICKS = 120; // 6.0s between beams
    private static final double PREFERRED_MIN_RANGE = 10.0;
    private static final double MAX_ATTACK_RANGE = 32.0;

    private static final DustParticleOptions THIRD_EYE_ORANGE = new DustParticleOptions(new Vector3f(1.0F, 0.55F, 0.12F), 1.35F);
    private static final DustParticleOptions THIRD_EYE_WHITE = new DustParticleOptions(new Vector3f(1.0F, 0.96F, 0.82F), 1.15F);

    private static final EntityDataAccessor<Boolean> SYNC_CHARGING =
            SynchedEntityData.defineId(EntityCombustionMan.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SYNC_CHARGE_TICKS =
            SynchedEntityData.defineId(EntityCombustionMan.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.avatarmod.combustion_man"),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private int attackCooldown = 50;
    private int stunTicks = 0;
    @Nullable
    private Vec3 lockedAimPoint = null;

    public EntityCombustionMan(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 120;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 180.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.ARMOR, 3.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.65)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_CHARGING, false);
        builder.define(SYNC_CHARGE_TICKS, 0);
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

    public boolean isCharging() {
        return this.entityData.get(SYNC_CHARGING);
    }

    private void setCharging(boolean charging) {
        this.entityData.set(SYNC_CHARGING, charging);
    }

    public int getChargeTicks() {
        return this.entityData.get(SYNC_CHARGE_TICKS);
    }

    private void setChargeTicks(int ticks) {
        this.entityData.set(SYNC_CHARGE_TICKS, ticks);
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

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (this.tickCount % 5 == 0) {
            BossArenaGenerator.updateBossBarProximity(
                    serverLevel, this, this.bossEvent, ParticleTypes.FLAME, SoundEvents.GENERIC_EXPLODE.value()
            );
        }

        if (this.stunTicks > 0) {
            this.stunTicks--;
            this.getNavigation().stop();
            if (this.stunTicks % 5 == 0) {
                serverLevel.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getEyeY() + 0.25, this.getZ(), 4, 0.25, 0.15, 0.25, 0.02);
            }
            return;
        }

        if (this.attackCooldown > 0) {
            this.attackCooldown--;
        }

        if (com.crowsofwar.avatar.bending.bending.blood.BloodDrainHandler.isBendingBlocked(this)) {
            this.getNavigation().stop();
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            if (this.isCharging()) {
                this.setCharging(false);
                this.setChargeTicks(0);
            }
            return;
        }

        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        double distSq = this.distanceToSqr(target);
        boolean canSee = this.getSensing().hasLineOfSight(target);

        if (this.isCharging()) {
            this.getNavigation().stop();
            int ticks = this.getChargeTicks() + 1;
            this.setChargeTicks(ticks);

            // Prominent forehead third-eye charging visuals & audio cue
            Vec3 forehead = getForeheadPos();
            if (ticks % 2 == 0) {
                serverLevel.sendParticles(THIRD_EYE_ORANGE, forehead.x, forehead.y, forehead.z, 4, 0.12, 0.12, 0.12, 0.02);
                serverLevel.sendParticles(THIRD_EYE_WHITE, forehead.x, forehead.y, forehead.z, 2, 0.06, 0.06, 0.06, 0.01);
            }
            if (ticks == 1 || ticks == 14 || ticks == 26) {
                float pitch = 0.85F + (ticks / (float) CHARGE_DURATION_TICKS) * 0.9F;
                serverLevel.playSound(null, this.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.1F, pitch);
            }
            if (ticks == CHARGE_DURATION_TICKS - 10) {
                serverLevel.playSound(null, this.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 0.9F, 1.45F);
            }
            if (ticks == CHARGE_DURATION_TICKS - 9) {
                this.lockedAimPoint = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
            }
            if (ticks == CHARGE_DURATION_TICKS - 6) {
                serverLevel.sendParticles(ParticleTypes.FLASH, forehead.x, forehead.y, forehead.z, 1, 0.0, 0.0, 0.0, 0.0);
            }

            if (ticks >= CHARGE_DURATION_TICKS) {
                fireCombustionBeam(serverLevel, target);
                this.lockedAimPoint = null;
                this.setCharging(false);
                this.setChargeTicks(0);
                this.attackCooldown = ATTACK_COOLDOWN_TICKS;
            }
            return;
        }

        // Maintain medium/long range: retreat if target gets too close, advance if too far
        if (distSq < PREFERRED_MIN_RANGE * PREFERRED_MIN_RANGE) {
            Vec3 away = this.position().subtract(target.position());
            Vec3 horiz = new Vec3(away.x, 0.0, away.z);
            if (horiz.lengthSqr() > 1.0E-4) {
                Vec3 retreatTarget = this.position().add(horiz.normalize().scale(7.0));
                this.getNavigation().moveTo(retreatTarget.x, retreatTarget.y, retreatTarget.z, 1.15);
            }
        } else if (distSq > 26.0 * 26.0 || !canSee) {
            this.getNavigation().moveTo(target, 1.05);
        } else {
            this.getNavigation().stop();
        }

        // Start charging combustion beam when ready and within range
        if (this.attackCooldown <= 0 && canSee && distSq <= MAX_ATTACK_RANGE * MAX_ATTACK_RANGE) {
            this.setCharging(true);
            this.setChargeTicks(0);
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 1.2F, 0.7F);
        }
    }

    private Vec3 getForeheadPos() {
        Vec3 look = this.getLookAngle().normalize();
        return new Vec3(this.getX(), this.getEyeY() + 0.14, this.getZ()).add(look.scale(0.32));
    }

    private void fireCombustionBeam(ServerLevel level, LivingEntity target) {
        Vec3 start = getForeheadPos();
        Vec3 aimPoint = this.lockedAimPoint != null ? this.lockedAimPoint : target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
        Vec3 dir = aimPoint.subtract(start).normalize();
        double maxDist = 34.0;
        Vec3 end = start.add(dir.scale(maxDist));

        // Raycast blocks first
        BlockHitResult blockHit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 impact = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : end;
        double beamDist = start.distanceTo(impact);

        // Check entity hits along the beam
        AABB beamBox = new AABB(start, impact).inflate(1.25);
        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                beamBox,
                e -> e != this && e.isAlive()
        );
        LivingEntity directHit = null;
        double closest = beamDist;
        for (LivingEntity cand : candidates) {
            Vec3 toCand = cand.position().add(0.0, cand.getBbHeight() * 0.5, 0.0).subtract(start);
            double proj = toCand.dot(dir);
            if (proj > 0.5 && proj < closest) {
                Vec3 perp = toCand.subtract(dir.scale(proj));
                if (perp.lengthSqr() <= 0.95 * 0.95) {
                    closest = proj;
                    directHit = cand;
                    impact = start.add(dir.scale(proj));
                }
            }
        }

        // Draw supersonic beam trail + shockwave rings
        int steps = Math.max(8, (int) (closest * 2.2));
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3 pt = start.lerp(impact, t);
            level.sendParticles(THIRD_EYE_WHITE, pt.x, pt.y, pt.z, 1, 0.04, 0.04, 0.04, 0.0);
            if (i % 2 == 0) {
                level.sendParticles(THIRD_EYE_ORANGE, pt.x, pt.y, pt.z, 2, 0.1, 0.1, 0.1, 0.01);
            }
            if (i % 6 == 0) {
                level.sendParticles(ParticleTypes.POOF, pt.x, pt.y, pt.z, 2, 0.22, 0.22, 0.22, 0.02);
            }
        }

        // Detonate at impact point
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, impact.x, impact.y, impact.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y, impact.z, 26, 1.2, 1.0, 1.2, 0.12);
        level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.4F, 0.9F);

        // Controlled combustion blast (no duplicate vanilla explode damage; Sozin's Comet capped at 1.20x)
        float cometMult = WorldCelestialEvents.isSozinsComet(level) ? 1.20F : 1.0F;
        List<LivingEntity> blastVictims = level.getEntitiesOfClass(
                LivingEntity.class,
                new AABB(impact, impact).inflate(2.8),
                e -> e != this && e.isAlive()
        );
        for (LivingEntity victim : blastVictims) {
            double d = Math.max(0.5, victim.position().distanceTo(impact));
            float baseDmg = (victim == directHit) ? 7.5F : (float) Math.max(2.0, 4.5 * (1.0 - d / 3.2));
            victim.hurt(AvatarDamageSource.causeCombustionDamage(level, this, this), baseDmg * cometMult);
            victim.igniteForSeconds(2);
            Vec3 push = victim.position().subtract(impact).normalize().scale(0.72);
            victim.setDeltaMovement(victim.getDeltaMovement().add(push.x, 0.32, push.z));
            victim.hurtMarked = true;
        }
    }

    /**
     * Canonical weakness: hitting Combustion Man during his charge phase with ANY projectile
     * (EarthControl stone, arrow, ice shard, etc.) or striking his head triggers a misfire & self-explosion!
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && this.isCharging() && amount > 0.0F) {
            Entity direct = source.getDirectEntity();
            Entity attacker = source.getEntity();
            boolean isProjectileHit = direct instanceof Projectile || direct instanceof AvatarEntity;
            boolean isHeadStrike = attacker instanceof LivingEntity living
                    && living.getEyeY() >= this.getY() + 1.1;

            if (isProjectileHit || isHeadStrike) {
                triggerMisfire((ServerLevel) this.level(), attacker);
                return super.hurt(source, amount + 24.0F);
            }
        }
        return super.hurt(source, amount);
    }

    private void triggerMisfire(ServerLevel level, @Nullable Entity attacker) {
        this.setCharging(false);
        this.setChargeTicks(0);
        this.lockedAimPoint = null;
        this.stunTicks = 50; // 2.5 seconds stun
        this.attackCooldown = 110;
        this.getNavigation().stop();
        this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 6));
        this.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1));
        this.igniteForSeconds(4);

        Vec3 forehead = getForeheadPos();
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, forehead.x, forehead.y, forehead.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.FLAME, forehead.x, forehead.y, forehead.z, 30, 0.8, 0.6, 0.8, 0.14);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, forehead.x, forehead.y, forehead.z, 16, 0.6, 0.5, 0.6, 0.06);
        level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.4F, 1.15F);
        level.playSound(null, this.blockPosition(), SoundEvents.ANVIL_BREAK, SoundSource.HOSTILE, 0.9F, 0.8F);

        Component msg = Component.translatable("avatar.boss.combustion_man.misfire")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        if (attacker instanceof ServerPlayer sp) {
            sp.displayClientMessage(msg, true);
        }
        for (ServerPlayer nearby : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(24.0))) {
            if (nearby != attacker) {
                nearby.displayClientMessage(msg, true);
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide) {
            if (source.getEntity() instanceof ServerPlayer killer) {
                AvatarAdvancements.grant(killer, "boss_combustion");
            }
            if (this.level() instanceof ServerLevel serverLevel) {
                for (ServerPlayer nearby : serverLevel.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(24.0))) {
                    AvatarAdvancements.grant(nearby, "boss_combustion");
                }
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        // Guaranteed Combustionbending scroll
        ItemStack scroll = new ItemStack(AvatarItems.SCROLL_COMBUSTION.get());
        scroll.set(AvatarDataComponents.SCROLL_TIER.get(), 1 + this.random.nextInt(3));
        this.spawnAtLocation(scroll);

        // Useful boss resources
        this.spawnAtLocation(new ItemStack(Items.BLAZE_ROD, 2 + this.random.nextInt(3)));
        this.spawnAtLocation(new ItemStack(Items.DIAMOND, 2 + this.random.nextInt(3)));
        this.spawnAtLocation(new ItemStack(Items.GUNPOWDER, 4 + this.random.nextInt(5)));
        this.spawnAtLocation(new ItemStack(Items.FIRE_CHARGE, 2 + this.random.nextInt(3)));
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }
    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData spawnData) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData);
        if (spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION) {
            BossArenaGenerator.tryGenerateArena(level.getLevel(), this, BossArenaGenerator.ArenaType.COMBUSTION_MAN);
        }
        return result;
    }

    public static boolean checkCombustionManSpawnRules(
            EntityType<EntityCombustionMan> type,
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
        if (random.nextInt(12) != 0) {
            return false;
        }
        return Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random);
    }
}
