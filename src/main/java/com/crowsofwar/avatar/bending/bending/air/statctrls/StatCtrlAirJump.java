package com.crowsofwar.avatar.bending.bending.air.statctrls;

import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class StatCtrlAirJump extends StatusControl {
    private static final class JumpState {
        boolean initialJumpDone;
        int remainingAirJumps;
        int remainingWallJumps;
        boolean groundPoundEnabled;
        float effectRadius;
        float knockback;
        float fallAbsorption;
        float jumpHeight;
        long armedAtTick;
        long lastJumpTick;
    }

    private static final Map<UUID, JumpState> STATES = new ConcurrentHashMap<>();

    public StatCtrlAirJump() {
        super(0, "CONTROL_JUMP", CrosshairPosition.BELOW_CROSSHAIR);
    }

    public static void armFreshJump(@Nullable LivingEntity entity) {
        armFreshJump(entity, null);
    }

    public static void armFreshJump(@Nullable LivingEntity entity, @Nullable AbilityData ad) {
        if (entity == null) {
            return;
        }
        Ability airJump = Abilities.get("air_jump");
        JumpState st = new JumpState();
        st.initialJumpDone = false;
        int level = ad != null ? ad.getLevel() : 0;
        st.remainingAirJumps = (airJump != null && ad != null)
                ? Math.max(1, airJump.getIntProperty("numberOfJumps", ad, 1))
                : 1;
        st.remainingWallJumps = level >= 1 ? (2 + level) : 0;
        st.groundPoundEnabled = airJump != null && ad != null && airJump.getBooleanProperty("groundPound", ad, false);
        st.effectRadius = (airJump != null && ad != null)
                ? Math.max(1.8F, airJump.getProperty("effectRadius", ad, 0.75F) * 2.2F)
                : 2.2F;
        st.knockback = (airJump != null && ad != null)
                ? airJump.getProperty("knockback", ad, 1.0F)
                : 1.0F;
        st.fallAbsorption = (airJump != null && ad != null)
                ? Math.max(6.0F, airJump.getProperty("fallAbsorption", ad, 6.0F))
                : 6.0F + level * 4.0F;
        st.jumpHeight = (airJump != null && ad != null)
                ? airJump.getProperty("jumpHeight", ad, 4.0F)
                : 3.5F + level * 1.2F;
        st.armedAtTick = entity.level().getGameTime();
        st.lastJumpTick = -100L;
        STATES.put(entity.getUUID(), st);
    }

    public static void onLand(@Nullable LivingEntity entity, @Nullable BendingData data) {
        if (entity == null) {
            return;
        }
        JumpState st = STATES.get(entity.getUUID());
        if (st != null && st.initialJumpDone) {
            // Avoid canceling immediately on the same tick as takeoff
            if (entity.level().getGameTime() - st.lastJumpTick < 5L) {
                return;
            }
            STATES.remove(entity.getUUID());
            if (data != null && data.hasStatusControl(StatusControlController.AIR_JUMP)) {
                data.removeStatusControl(StatusControlController.AIR_JUMP);
            }
            if (entity.level() instanceof ServerLevel sl) {
                if (st.groundPoundEnabled || entity.isShiftKeyDown()) {
                    // Air Slam shockwave on landing!
                    spawnAirRing(sl, entity.position().add(0.0, 0.2, 0.0), st.effectRadius + 1.4, 28);
                    sl.sendParticles(ParticleTypes.CLOUD, entity.getX(), entity.getY() + 0.3, entity.getZ(), 24, 1.4, 0.25, 1.4, 0.14);
                    sl.playSound(null, entity.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.15F, 0.85F);
                    applyAirShockwave(sl, entity, st.effectRadius + 1.6, st.knockback * 0.75, st.groundPoundEnabled ? 4.5F : 0.0F);
                } else {
                    // Soft cushioned air landing puff
                    spawnAirRing(sl, entity.position().add(0.0, 0.12, 0.0), 1.35, 14);
                }
            }
        }
    }

    @Override
    public boolean execute(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        AbilityData ad = ctx.getData().getAbilityData("air_jump");
        int level = ad != null ? ad.getLevel() : 0;
        boolean wallJumpUnlocked = level >= 1;

        JumpState st = STATES.get(entity.getUUID());
        if (st == null) {
            armFreshJump(entity, ad);
            st = STATES.get(entity.getUUID());
        }

        long now = entity.level().getGameTime();
        if (st.initialJumpDone && entity.onGround() && now - st.lastJumpTick >= 5L) {
            STATES.remove(entity.getUUID());
            return true;
        }

        // Prevent accidental double-trigger in 3 ticks
        if (now - st.lastJumpTick < 4L) {
            return false;
        }

        Vec3 wallPush = wallJumpUnlocked && !entity.onGround() ? findWallPushNormal(entity) : null;

        // 1. Wall-jump kick when airborne next to a wall (Lv.2+)
        if (wallJumpUnlocked && wallPush != null && st.remainingWallJumps > 0) {
            if (!st.initialJumpDone) {
                st.initialJumpDone = true;
            }
            performWallJump(entity, ctx, wallPush, st.fallAbsorption);
            st.remainingWallJumps--;
            st.lastJumpTick = now;
            if (st.remainingWallJumps <= 0 && st.remainingAirJumps <= 0) {
                STATES.remove(entity.getUUID());
                return true;
            }
            return false;
        }

        // 2. Standard Air Jump & Multi-Jump (uses jumpHeight, numberOfJumps, knockback, fallAbsorption)
        if (st.remainingAirJumps > 0) {
            performAirJump(entity, ctx, st, level);
            st.initialJumpDone = true;
            st.remainingAirJumps--;
            st.lastJumpTick = now;
            st.armedAtTick = now;
            if (st.remainingAirJumps > 0 || (wallJumpUnlocked && st.remainingWallJumps > 0)) {
                return false; // Stay armed for chained multi-jumps or wall-jumps
            }
            STATES.remove(entity.getUUID());
            return true;
        }

        // Already used all air jumps; wait for wall jump or timeout
        if (now - st.armedAtTick > 160L) {
            STATES.remove(entity.getUUID());
            return true;
        }
        return false;
    }

    private static void performAirJump(LivingEntity entity, BendingContext ctx, JumpState st, int level) {
        Vec3 look = entity.getLookAngle();
        double horizSpeed = 0.85 + Math.min(0.65, st.jumpHeight * 0.08);
        // Convert target jumpHeight smoothly into vertical launch velocity (~0.78 to ~1.28)
        double baseLift = Math.max(0.76, Math.min(1.28, 0.52 + Math.sqrt(Math.max(1.0, st.jumpHeight)) * 0.26));
        double vertical = Math.max(baseLift, look.y * (horizSpeed + 0.18));

        entity.setDeltaMovement(look.x * horizSpeed, vertical, look.z * horizSpeed);
        entity.fallDistance = 0.0F;
        entity.hurtMarked = true;

        ctx.getData().getMiscData().addFallAbsorption(st.fallAbsorption);
        ctx.getData().addTickHandler(TickHandlerController.AIR_PARTICLE_SPAWNER, ctx);

        Level levelObj = entity.level();
        if (levelObj instanceof ServerLevel sl) {
            Vec3 feet = entity.position().add(0.0, 0.15, 0.0);
            spawnAirRing(sl, feet, 1.55 + level * 0.25, 22);
            sl.sendParticles(AvatarParticles.AIR.get(), feet.x, feet.y + 0.2, feet.z, 18, 0.55, 0.25, 0.55, 0.16);
            sl.sendParticles(ParticleTypes.CLOUD, feet.x, feet.y + 0.15, feet.z, 10, 0.45, 0.15, 0.45, 0.08);
            applyAirShockwave(sl, entity, st.effectRadius, st.knockback * 0.45, 0.0F);
        }
        float pitch = st.initialJumpDone ? 1.22F : 1.0F;
        levelObj.playSound(null, entity.blockPosition(), SoundEvents.WIND_CHARGE_THROW, SoundSource.PLAYERS, 1.05F, pitch);
    }

    private static void performWallJump(LivingEntity entity, BendingContext ctx, Vec3 wallPush, float fallAbsorption) {
        Vec3 look = entity.getLookAngle();
        Vec3 lookHoriz = new Vec3(look.x, 0.0, look.z);
        if (lookHoriz.lengthSqr() > 1.0E-4) {
            lookHoriz = lookHoriz.normalize();
        } else {
            lookHoriz = wallPush;
        }

        // Climb predominantly UPWARD with gentle separation off the wall (never flinging backwards!)
        Vec3 lateral = lookHoriz.subtract(wallPush.scale(lookHoriz.dot(wallPush)));
        Vec3 horizVel = wallPush.scale(0.42).add(lateral.scale(0.30));
        double lift = Math.max(0.98, Math.min(1.16, 1.02 + Math.max(0.0, look.y) * 0.22));
        entity.setDeltaMovement(horizVel.x, lift, horizVel.z);
        entity.fallDistance = 0.0F;
        entity.hurtMarked = true;

        ctx.getData().getMiscData().addFallAbsorption(Math.max(8.0F, fallAbsorption));
        ctx.getData().addTickHandler(TickHandlerController.AIR_PARTICLE_SPAWNER, ctx);

        Level level = entity.level();
        if (level instanceof ServerLevel sl) {
            Vec3 contact = entity.position().add(0.0, 0.9, 0.0).subtract(wallPush.scale(0.35));
            sl.sendParticles(AvatarParticles.AIR.get(), contact.x, contact.y, contact.z, 16, 0.3, 0.35, 0.3, 0.16);
            sl.sendParticles(ParticleTypes.CLOUD, contact.x, contact.y, contact.z, 8, 0.25, 0.25, 0.25, 0.08);
        }
        level.playSound(null, entity.blockPosition(), SoundEvents.WIND_CHARGE_THROW, SoundSource.PLAYERS, 1.05F, 1.28F);
    }

    private static void spawnAirRing(ServerLevel level, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double ang = (i / (double) points) * Math.PI * 2.0;
            double x = center.x + Math.cos(ang) * radius;
            double z = center.z + Math.sin(ang) * radius;
            level.sendParticles(AvatarParticles.AIR.get(), x, center.y, z, 1, 0.05, 0.04, 0.05, 0.05);
            if (i % 2 == 0) {
                level.sendParticles(ParticleTypes.CLOUD, x, center.y, z, 1, 0.04, 0.03, 0.04, 0.03);
            }
        }
    }

    private static void applyAirShockwave(ServerLevel level, LivingEntity caster, double radius, double knockback, float damage) {
        if (radius <= 0.5 || (knockback <= 0.05 && damage <= 0.0F)) {
            return;
        }
        List<LivingEntity> nearby = level.getEntitiesOfClass(
                LivingEntity.class,
                caster.getBoundingBox().inflate(radius, 1.8, radius),
                e -> e != caster && e.isAlive() && DamageUtils.isDamageable(caster, e)
        );
        for (LivingEntity target : nearby) {
            Vec3 push = target.position().subtract(caster.position());
            Vec3 horiz = new Vec3(push.x, 0.0, push.z);
            if (horiz.lengthSqr() > 1.0E-4) {
                horiz = horiz.normalize();
            } else {
                horiz = new Vec3(1.0, 0.0, 0.0);
            }
            target.setDeltaMovement(target.getDeltaMovement().add(horiz.x * knockback, Math.min(0.45, 0.22 + knockback * 0.15), horiz.z * knockback));
            target.hurtMarked = true;
            if (damage > 0.0F) {
                target.hurt(AvatarDamageSource.causeAirDamage(level, caster, caster), damage);
            }
        }
    }

    @Nullable
    private static Vec3 findWallPushNormal(LivingEntity entity) {
        Level level = entity.level();
        double halfW = entity.getBbWidth() * 0.5;
        double probeDist = halfW + 0.42;
        double pushX = 0.0;
        double pushZ = 0.0;

        for (Direction dir : Direction.Plane.HORIZONTAL) {
            double px = entity.getX() + dir.getStepX() * probeDist;
            double pz = entity.getZ() + dir.getStepZ() * probeDist;
            BlockPos low = BlockPos.containing(px, entity.getY() + 0.35, pz);
            BlockPos high = BlockPos.containing(px, entity.getY() + 1.25, pz);
            boolean solidLow = !level.isEmptyBlock(low) && !level.getBlockState(low).getCollisionShape(level, low).isEmpty();
            boolean solidHigh = !level.isEmptyBlock(high) && !level.getBlockState(high).getCollisionShape(level, high).isEmpty();
            if (solidLow || solidHigh) {
                pushX -= dir.getStepX();
                pushZ -= dir.getStepZ();
            }
        }

        Vec3 push = new Vec3(pushX, 0.0, pushZ);
        return push.lengthSqr() > 1.0E-4 ? push.normalize() : null;
    }
}
