package com.crowsofwar.avatar.entity.mob;

import com.crowsofwar.avatar.common.AvatarAdvancements;
import com.crowsofwar.avatar.common.BossArenaGenerator;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.WorldCelestialEvents;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityFireball;
import com.crowsofwar.avatar.entity.EntityLightningSpear;
import com.crowsofwar.avatar.entity.data.LightningSpearBehavior;
import com.crowsofwar.avatar.registry.AvatarDataComponents;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.registry.AvatarItems;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import java.util.List;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Canonical Avatar boss: Princess Azula.
 * - ~280 HP, high agility, blue BossBar.
 * - Uses exclusively Blue Fire (SOUL_FIRE flames & fireballs).
 * - Agile sideways dash to dodge incoming projectiles and kite players.
 * - Below 50% HP: charges a Lightning Spear with a 1.5s (30 ticks) visual & audio telegraph.
 * - Receives damage & attack-size bonus during Sozin's Comet.
 * - Drops Lightningbending or Firebending scroll + rare trophy & grants first_boss advancement.
 */
public class EntityAzula extends Monster {
    private static final int LIGHTNING_CHARGE_TICKS = 36; // 1.8s telegraph
    private static final DustParticleOptions AZULA_BLUE = new DustParticleOptions(new Vector3f(0.18F, 0.72F, 1.0F), 1.3F);
    private static final DustParticleOptions LIGHTNING_WHITE = new DustParticleOptions(new Vector3f(0.85F, 0.96F, 1.0F), 1.2F);

    private static final EntityDataAccessor<Boolean> SYNC_CHARGING_LIGHTNING =
            SynchedEntityData.defineId(EntityAzula.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.avatarmod.azula"),
            BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private int fireCooldown = 40;
    private int dashCooldown = 70;
    private int lightningCooldown = 120;
    private int lightningChargeTicks = 0;

    public EntityAzula(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 140;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 230.0)
                .add(Attributes.MOVEMENT_SPEED, 0.31)
                .add(Attributes.ATTACK_DAMAGE, 6.5)
                .add(Attributes.ARMOR, 5.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.45)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_CHARGING_LIGHTNING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    public boolean isChargingLightning() {
        return this.entityData.get(SYNC_CHARGING_LIGHTNING);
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
                    serverLevel, this, this.bossEvent, ParticleTypes.SOUL_FIRE_FLAME, SoundEvents.BLAZE_AMBIENT
            );
        }

        // Ambient blue fire aura particles
        if (this.tickCount % 6 == 0) {
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 1.0, this.getZ(), 2, 0.3, 0.5, 0.3, 0.01);
        }

        if (com.crowsofwar.avatar.bending.bending.blood.BloodDrainHandler.isBendingBlocked(this)) {
            this.getNavigation().stop();
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            this.lightningChargeTicks = 0;
            this.entityData.set(SYNC_CHARGING_LIGHTNING, false);
            return;
        }

        this.getLookControl().setLookAt(target, 35.0F, 35.0F);
        double dist = this.distanceTo(target);
        boolean cometActive = WorldCelestialEvents.isSozinsComet(serverLevel);

        if (this.fireCooldown > 0) this.fireCooldown--;
        if (this.dashCooldown > 0) this.dashCooldown--;
        if (this.lightningCooldown > 0) this.lightningCooldown--;

        // Phase 2 (< 50% HP): Lightning Spear charge & fire
        if (this.lightningChargeTicks > 0) {
            this.getNavigation().stop();
            this.lightningChargeTicks++;
            Vec3 hands = this.getEyePosition().add(this.getLookAngle().scale(0.9));
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, hands.x, hands.y - 0.15, hands.z, 8, 0.35, 0.35, 0.35, 0.08);
            serverLevel.sendParticles(LIGHTNING_WHITE, hands.x, hands.y - 0.1, hands.z, 4, 0.25, 0.25, 0.25, 0.02);
            if (this.lightningChargeTicks == 18) {
                serverLevel.playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 0.75F, 1.85F);
            }
            if (this.lightningChargeTicks == LIGHTNING_CHARGE_TICKS - 6) {
                serverLevel.sendParticles(ParticleTypes.FLASH, hands.x, hands.y, hands.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
            if (this.lightningChargeTicks >= LIGHTNING_CHARGE_TICKS) {
                this.lightningChargeTicks = 0;
                this.entityData.set(SYNC_CHARGING_LIGHTNING, false);
                this.lightningCooldown = cometActive ? 130 : 160;
                fireLightningSpear(serverLevel, target, cometActive);
            }
            return;
        }

        // Agile evasive dash when projectiles are nearby or periodically in combat
        if (this.dashCooldown <= 0 && (hasIncomingProjectile(serverLevel) || dist < 6.5)) {
            performSideDash(serverLevel, target);
            this.dashCooldown = 85;
        }

        // Movement: agile mid-range kiting
        if (dist > 14.0) {
            this.getNavigation().moveTo(target, 1.15);
        } else if (dist < 5.0) {
            Vec3 away = this.position().subtract(target.position()).normalize();
            this.getNavigation().moveTo(this.getX() + away.x * 6.0, this.getY(), this.getZ() + away.z * 6.0, 1.1);
        } else {
            this.getNavigation().stop();
        }

        // Trigger Phase 2 Lightning Spear telegraph
        if (this.getHealth() < this.getMaxHealth() * 0.5F && this.lightningCooldown <= 0 && dist <= 26.0 && this.hasLineOfSight(target)) {
            this.lightningChargeTicks = 1;
            this.entityData.set(SYNC_CHARGING_LIGHTNING, true);
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 0.65F, 1.6F);
            if (target instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("avatar.boss.azula.lightning_warn"), true);
            }
            return;
        }

        // Blue Fire attacks
        if (this.fireCooldown <= 0 && dist <= 28.0 && this.hasLineOfSight(target)) {
            if (dist <= 6.5) {
                performBlueFlameSweep(serverLevel, target, cometActive);
                this.fireCooldown = cometActive ? 50 : 60;
            } else {
                fireBlueFireball(serverLevel, target, cometActive);
                this.fireCooldown = cometActive ? 42 : 50;
            }
        }
    }

    private boolean hasIncomingProjectile(ServerLevel level) {
        List<Projectile> proj = level.getEntitiesOfClass(Projectile.class, this.getBoundingBox().inflate(6.0), p -> p.getOwner() != this);
        if (!proj.isEmpty()) return true;
        List<AvatarEntity> avatarProj = level.getEntitiesOfClass(AvatarEntity.class, this.getBoundingBox().inflate(6.5), e -> e.getOwner() != this);
        return !avatarProj.isEmpty();
    }

    private void performSideDash(ServerLevel level, LivingEntity target) {
        Vec3 toTarget = target.position().subtract(this.position());
        Vec3 perp = new Vec3(-toTarget.z, 0.0, toTarget.x);
        if (perp.lengthSqr() < 1.0E-4) {
            perp = new Vec3(1.0, 0.0, 0.0);
        } else {
            perp = perp.normalize();
        }
        double dir = this.random.nextBoolean() ? 1.0 : -1.0;
        this.setDeltaMovement(perp.x * dir * 1.05, 0.28, perp.z * dir * 1.05);
        this.hurtMarked = true;
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 0.6, this.getZ(), 18, 0.4, 0.5, 0.4, 0.08);
        level.playSound(null, this.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 0.9F, 1.4F);
    }

    private void fireBlueFireball(ServerLevel level, LivingEntity target, boolean cometActive) {
        Vec3 start = this.getEyePosition().add(0.0, -0.1, 0.0);
        Vec3 aim = target.getEyePosition().subtract(start).normalize();

        EntityFireball fireball = AvatarEntities.FIREBALL.get().create(level);
        if (fireball != null) {
            fireball.setPos(start.x + aim.x * 1.1, start.y + aim.y * 1.1, start.z + aim.z * 1.1);
            fireball.setOwner(this);
            fireball.setDamage(cometActive ? 7.8F : 6.5F); // Comet capped at 1.20x
            fireball.setSize(cometActive ? 1.35F : 1.15F);
            fireball.setFireTime(4);
            fireball.setVelocity(aim.scale(cometActive ? 1.42 : 1.28));
            level.addFreshEntity(fireball);
        }

        // Blue flame trail + soul fire ignition near target
        for (int i = 1; i <= 5; i++) {
            Vec3 p = start.add(aim.scale(i * 0.7));
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 3, 0.15, 0.15, 0.15, 0.02);
            level.sendParticles(AZULA_BLUE, p.x, p.y, p.z, 2, 0.12, 0.12, 0.12, 0.01);
        }
        FireKarmaHandler.placeSoulFire(level, target.blockPosition());
        level.playSound(null, this.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.0F, 1.25F);
    }

    private void performBlueFlameSweep(ServerLevel level, LivingEntity target, boolean cometActive) {
        double radius = cometActive ? 5.0 : 4.2;
        float dmg = cometActive ? 8.4F : 7.0F; // Comet capped at 1.20x
        for (int i = 0; i < 24; i++) {
            double ang = (Math.PI * 2.0 * i) / 24.0;
            double rx = this.getX() + Math.cos(ang) * (radius * 0.65);
            double rz = this.getZ() + Math.sin(ang) * (radius * 0.65);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, rx, this.getY() + 0.5, rz, 2, 0.15, 0.2, 0.15, 0.04);
            if (i % 4 == 0) {
                FireKarmaHandler.placeSoulFire(level, BlockPos.containing(rx, this.getY(), rz));
            }
        }
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius, 2.0, radius), e -> e != this && e.isAlive());
        for (LivingEntity hit : nearby) {
            hit.hurt(AvatarDamageSource.causeFireDamage(level, this, this), dmg);
            hit.igniteForSeconds(4);
            Vec3 push = hit.position().subtract(this.position()).normalize().scale(0.9);
            hit.push(push.x, 0.3, push.z);
            hit.hurtMarked = true;
        }
        level.playSound(null, this.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.1F, 1.2F);
    }

    private void fireLightningSpear(ServerLevel level, LivingEntity target, boolean cometActive) {
        Vec3 start = this.getEyePosition();
        Vec3 aim = target.getEyePosition().subtract(start).normalize();
        EntityLightningSpear spear = AvatarEntities.LIGHTNING_SPEAR.get().create(level);
        if (spear != null) {
            spear.setPos(start.x + aim.x * 1.4, start.y + aim.y * 1.4, start.z + aim.z * 1.4);
            spear.setOwner(this);
            spear.noPhysics = false;
            spear.setSpearBehavior(new LightningSpearBehavior.Thrown());
            spear.setDamage(cometActive ? 12.0F : 10.0F); // Comet capped at 1.20x
            spear.setElectrocute(true);
            spear.setVelocity(aim.scale(1.95));
            level.addFreshEntity(spear);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, start.x, start.y, start.z, 22, 0.4, 0.4, 0.4, 0.16);
        level.playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.1F, 1.25F);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        ItemStack scroll = new ItemStack(this.random.nextBoolean() ? AvatarItems.SCROLL_LIGHTNING.get() : AvatarItems.SCROLL_FIRE.get());
        scroll.set(AvatarDataComponents.SCROLL_TIER.get(), 4);
        this.spawnAtLocation(scroll);
        this.spawnAtLocation(new ItemStack(Items.BLAZE_ROD, 3 + this.random.nextInt(3)));
        this.spawnAtLocation(new ItemStack(Items.DIAMOND, 2 + this.random.nextInt(2)));
        this.spawnAtLocation(new ItemStack(Items.SOUL_LANTERN, 1));
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        this.bossEvent.removeAllPlayers();
        if (cause.getEntity() instanceof ServerPlayer killer) {
            AvatarAdvancements.grant(killer, "boss_azula");
        }
    }
    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData spawnData) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData);
        if (spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION) {
            BossArenaGenerator.tryGenerateArena(level.getLevel(), this, BossArenaGenerator.ArenaType.AZULA);
        }
        return result;
    }

    public static boolean checkAzulaSpawnRules(
            EntityType<EntityAzula> type,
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
