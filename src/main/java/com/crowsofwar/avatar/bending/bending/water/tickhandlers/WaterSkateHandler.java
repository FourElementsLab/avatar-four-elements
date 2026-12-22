package com.crowsofwar.avatar.bending.bending.water.tickhandlers;

import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

public class WaterSkateHandler extends TickHandler {
    private static final int SHORE_ARM_TICKS = 80;      // 4.0s window to run from shore into water
    private static final int AIRBORNE_GRACE_TICKS = 18; // brief grace while jumping over waves

    private static final Map<UUID, Integer> OFF_WATER_TICKS_CLIENT = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> OFF_WATER_TICKS_SERVER = new ConcurrentHashMap<>();
    private static final Set<UUID> TOUCHED_WATER_CLIENT = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> TOUCHED_WATER_SERVER = ConcurrentHashMap.newKeySet();

    public WaterSkateHandler(int id) {
        super(id);
    }

    private static void clearState(UUID id, boolean isClient) {
        if (isClient) {
            OFF_WATER_TICKS_CLIENT.remove(id);
            TOUCHED_WATER_CLIENT.remove(id);
        } else {
            OFF_WATER_TICKS_SERVER.remove(id);
            TOUCHED_WATER_SERVER.remove(id);
        }
    }

    @Override
    public boolean tick(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        Level level = ctx.getWorld();
        if (entity == null || !entity.isAlive()) {
            return true;
        }

        UUID uuid = entity.getUUID();
        boolean isClient = level.isClientSide;
        Map<UUID, Integer> offMap = isClient ? OFF_WATER_TICKS_CLIENT : OFF_WATER_TICKS_SERVER;
        Set<UUID> touchedSet = isClient ? TOUCHED_WATER_CLIENT : TOUCHED_WATER_SERVER;

        // Reset state cleanly on fresh activation
        if (ctx.getData().getTickHandlerDuration(this) <= 1) {
            clearState(uuid, isClient);
        }

        Ability skateAbility = Abilities.get("water_skate");
        AbilityData abilityData = AbilityData.get(entity, "water_skate");
        float travelSpeedProp = (skateAbility != null && abilityData != null)
                ? skateAbility.getProperty("travelSpeed", abilityData, 0.8F)
                : 0.8F;
        boolean pushAway = (skateAbility != null && abilityData != null)
                && skateAbility.getBooleanProperty("pushAway", abilityData, false);

        // Locate water surface right at or directly below feet (ignoring deep underwater immersion)
        BlockPos feetPos = entity.blockPosition();
        FluidState feetFluid = level.getFluidState(feetPos);
        FluidState belowFluid = level.getFluidState(feetPos.below());
        FluidState aboveFluid = level.getFluidState(feetPos.above());
        boolean inWaterBlock = feetFluid.is(FluidTags.WATER);
        boolean aboveWaterBlock = belowFluid.is(FluidTags.WATER);
        boolean deepUnderwater = aboveFluid.is(FluidTags.WATER);
        boolean onWaterSurface = (inWaterBlock || aboveWaterBlock) && !deepUnderwater;
        boolean onDryLand = !onWaterSurface && !deepUnderwater && (entity.onGround() || level.getBlockState(feetPos.below()).isSolid());

        // Sneaking underwater cancels Water Skate cleanly so you never get stuck floating
        if (deepUnderwater && entity.isShiftKeyDown()) {
            clearState(uuid, isClient);
            ctx.getData().removeStatusControl(StatusControlController.SKATING_START);
            ctx.getData().removeStatusControl(StatusControlController.SKATING_JUMP);
            return true;
        }

        if (onWaterSurface) {
            touchedSet.add(uuid);
            offMap.remove(uuid);
        } else if (!touchedSet.contains(uuid)) {
            // Armed on dry land: allow up to 4 seconds to sprint into the water before cancelling
            int armTicks = offMap.merge(uuid, 1, Integer::sum);
            if (armTicks > SHORE_ARM_TICKS) {
                clearState(uuid, isClient);
                ctx.getData().removeStatusControl(StatusControlController.SKATING_START);
                ctx.getData().removeStatusControl(StatusControlController.SKATING_JUMP);
                return true;
            }
        } else if (onDryLand) {
            // Already skated on water and now stepped back onto dry land -> instant cancel!
            clearState(uuid, isClient);
            ctx.getData().removeStatusControl(StatusControlController.SKATING_START);
            ctx.getData().removeStatusControl(StatusControlController.SKATING_JUMP);
            return true;
        } else {
            // Airborne over waves -> brief grace window
            int offTicks = offMap.merge(uuid, 1, Integer::sum);
            if (offTicks > AIRBORNE_GRACE_TICKS) {
                clearState(uuid, isClient);
                ctx.getData().removeStatusControl(StatusControlController.SKATING_START);
                ctx.getData().removeStatusControl(StatusControlController.SKATING_JUMP);
                return true;
            }
        }

        // Gentle Chi upkeep on server ONLY while actually skating on water (not while running in from shore)
        if (!isClient && onWaterSurface && !(entity instanceof Player p && p.isCreative())) {
            if (!ctx.getData().chi().consumeChi(0.02F)) {
                clearState(uuid, false);
                ctx.getData().removeStatusControl(StatusControlController.SKATING_START);
                ctx.getData().removeStatusControl(StatusControlController.SKATING_JUMP);
                return true;
            }
        }

        if (onWaterSurface) {
            entity.fallDistance = 0.0F;
        }

        // Smooth client-driven WASD steering & exact water-surface glide (never floats or hangs above water!)
        if (isClient && onWaterSurface && !entity.isShiftKeyDown()) {
            double maxSpeed = Mth.clamp(0.36 + (travelSpeedProp - 0.6) * 0.36, 0.36, 0.68);
            Vec3 vel = entity.getDeltaMovement();

            float forwardIn = entity.zza;
            float strafeIn = entity.xxa;
            double vx = vel.x;
            double vz = vel.z;

            if (Math.abs(forwardIn) > 0.01F || Math.abs(strafeIn) > 0.01F) {
                float yawRad = entity.getYRot() * ((float) Math.PI / 180.0F);
                double sin = Math.sin(yawRad);
                double cos = Math.cos(yawRad);
                double moveX = strafeIn * cos - forwardIn * sin;
                double moveZ = forwardIn * cos + strafeIn * sin;
                double len = Math.sqrt(moveX * moveX + moveZ * moveZ);
                if (len > 1.0E-4) {
                    moveX /= len;
                    moveZ /= len;
                }
                vx = Mth.lerp(0.28, vx, moveX * maxSpeed);
                vz = Mth.lerp(0.28, vz, moveZ * maxSpeed);
            } else {
                vx *= 0.84;
                vz *= 0.84;
                if (Math.abs(vx) < 0.01) vx = 0.0;
                if (Math.abs(vz) < 0.01) vz = 0.0;
            }

            // Compute exact fluid surface Y (no artificial +0.94 float!) and never lift if blocked overhead
            BlockPos waterPos = inWaterBlock ? feetPos : feetPos.below();
            FluidState surfaceFluid = inWaterBlock ? feetFluid : belowFluid;
            double fluidHeight = Math.min(0.88, surfaceFluid.getHeight(level, waterPos));
            double waterSurfaceY = waterPos.getY() + fluidHeight;
            double diff = waterSurfaceY - entity.getY();

            double vy = vel.y;
            if (vy <= 0.08 && !entity.verticalCollision) {
                if (diff > 0.06 && diff < 0.65) {
                    vy = Math.min(0.18, diff * 0.32);
                } else if (diff >= -0.14 && diff <= 0.06) {
                    vy = 0.0;
                    entity.setOnGround(true);
                }
            }

            entity.setDeltaMovement(vx, vy, vz);
        }

        // Server-side wake VFX, skimming audio, and Lv.4_2 pushAway hydro-jet wake
        if (level instanceof ServerLevel serverLevel && onWaterSurface) {
            int duration = ctx.getData().getTickHandlerDuration(this);
            Vec3 vel = entity.getDeltaMovement();
            double horizSpeedSq = vel.x * vel.x + vel.z * vel.z;

            if (duration % 2 == 0) {
                int splashCount = horizSpeedSq > 0.04 ? 8 : 3;
                serverLevel.sendParticles(ParticleTypes.SPLASH, entity.getX(), entity.getY() + 0.06, entity.getZ(), splashCount, 0.32, 0.05, 0.32, 0.06);
                serverLevel.sendParticles(ParticleTypes.BUBBLE_POP, entity.getX(), entity.getY() + 0.04, entity.getZ(), horizSpeedSq > 0.04 ? 4 : 2, 0.28, 0.04, 0.28, 0.03);
                if (horizSpeedSq > 0.04) {
                    serverLevel.sendParticles(ParticleTypes.CLOUD, entity.getX(), entity.getY() + 0.05, entity.getZ(), 2, 0.22, 0.03, 0.22, 0.015);
                }
            }

            if (horizSpeedSq > 0.04 && duration % 10 == 0) {
                serverLevel.playSound(null, entity.blockPosition(), SoundEvents.PLAYER_SWIM, SoundSource.PLAYERS, 0.35F, 1.35F);
            }

            if (pushAway && horizSpeedSq > 0.06 && duration % 4 == 0) {
                List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(
                        LivingEntity.class,
                        entity.getBoundingBox().inflate(1.85),
                        e -> e != entity && e.isAlive() && DamageUtils.isDamageable(entity, e)
                );
                for (LivingEntity target : nearby) {
                    Vec3 away = target.position().subtract(entity.position());
                    Vec3 horiz = new Vec3(away.x, 0.0, away.z);
                    horiz = horiz.lengthSqr() > 0.001 ? horiz.normalize() : new Vec3(1.0, 0.0, 0.0);
                    target.setDeltaMovement(target.getDeltaMovement().add(horiz.x * 0.65, 0.26, horiz.z * 0.65));
                    target.hurtMarked = true;
                    target.hurt(serverLevel.damageSources().mobAttack(entity), 2.0F);
                    serverLevel.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY() + 0.8, target.getZ(), 10, 0.35, 0.35, 0.35, 0.12);
                }
            }
        }

        return false;
    }
}
