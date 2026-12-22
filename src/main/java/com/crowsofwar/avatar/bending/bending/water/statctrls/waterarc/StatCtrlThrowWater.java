package com.crowsofwar.avatar.bending.bending.water.statctrls.waterarc;

import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityWaterArc;
import com.crowsofwar.avatar.entity.data.WaterArcBehavior;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.joml.Vector3f;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class StatCtrlThrowWater extends StatusControl {
    private static final Map<UUID, Integer> WHIP_USES = new ConcurrentHashMap<>();
    private static final int MAX_WHIP_CRACKS = 3;

    public StatCtrlThrowWater() {
        super(3, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        Level level = ctx.getWorld();
        EntityWaterArc arc = AvatarEntity.lookupOwnedEntity(level, EntityWaterArc.class, entity);
        if (arc == null) {
            return true;
        }

        // Shift + LMB -> Water Whip crack (curving foaming lash that pulls/lashes targets up to 3 times)
        if (entity.isShiftKeyDown() || entity.isCrouching()) {
            performWaterWhip(level, entity, arc);
            int used = WHIP_USES.merge(arc.getUUID(), 1, Integer::sum);
            if (used >= MAX_WHIP_CRACKS) {
                WHIP_USES.remove(arc.getUUID());
                arc.discard();
                return true;
            }
            return false; // Keep Water Arc active for remaining whip cracks or throw
        }

        // Normal LMB -> Launch Water Arc as projectile
        WHIP_USES.remove(arc.getUUID());
        arc.setBehavior(new WaterArcBehavior.Thrown());
        arc.setVelocity(entity.getLookAngle().scale(1.45));
        return true;
    }

    private static void performWaterWhip(Level level, LivingEntity owner, EntityWaterArc arc) {
        Vec3 start = owner.getEyePosition().add(0.0, -0.2, 0.0);
        Vec3 look = owner.getLookAngle().normalize();
        Vec3 side = look.cross(new Vec3(0.0, 1.0, 0.0));
        if (side.lengthSqr() < 1.0E-4) {
            side = new Vec3(1.0, 0.0, 0.0);
        } else {
            side = side.normalize();
        }

        AbilityData data = AbilityData.get(owner, "water_arc");
        int lvl = data != null ? Math.max(1, data.getLevel() + 1) : 1;
        double range = 7.5 + (lvl - 1) * 0.6;
        float damage = 5.0F + (lvl - 1) * 0.85F;

        Set<LivingEntity> hitTargets = new HashSet<>();
        int steps = 16;
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            double dist = t * range;
            // Expressive S-curve whip arc
            double curve = Math.sin(t * Math.PI * 1.5) * 0.55;
            double arch = Math.sin(t * Math.PI) * 0.32;
            Vec3 p = start.add(look.scale(dist)).add(side.scale(curve)).add(0.0, arch, 0.0);

            if (level instanceof ServerLevel sl) {
                DustParticleOptions deepBlue = new DustParticleOptions(new Vector3f(0.10F, 0.45F, 0.92F), 1.35F);
                DustParticleOptions aquaFoam = new DustParticleOptions(new Vector3f(0.55F, 0.88F, 1.00F), 1.05F);
                sl.sendParticles(deepBlue, p.x, p.y, p.z, 3, 0.08, 0.08, 0.08, 0.0);
                sl.sendParticles(aquaFoam, p.x, p.y + 0.04, p.z, 2, 0.06, 0.06, 0.06, 0.0);
                sl.sendParticles(ParticleTypes.SPLASH, p.x, p.y, p.z, 5, 0.14, 0.14, 0.14, 0.07);
                if (i % 2 == 0) {
                    sl.sendParticles(ParticleTypes.CLOUD, p.x, p.y + 0.05, p.z, 1, 0.05, 0.05, 0.05, 0.01);
                }
                if (i == steps) {
                    sl.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                    sl.sendParticles(ParticleTypes.BUBBLE_POP, p.x, p.y, p.z, 10, 0.25, 0.25, 0.25, 0.08);
                }
            }

            BlockPos bp = BlockPos.containing(p);
            if (level.getBlockState(bp).is(Blocks.FIRE)) {
                level.setBlockAndUpdate(bp, Blocks.AIR.defaultBlockState());
            }

            AABB box = new AABB(p.x - 0.85, p.y - 0.85, p.z - 0.85, p.x + 0.85, p.y + 0.85, p.z + 0.85);
            List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != owner && e.isAlive() && !hitTargets.contains(e));
            for (LivingEntity target : found) {
                hitTargets.add(target);
                DamageUtils.attackEntity(
                        owner,
                        target,
                        AvatarDamageSource.create(level, AvatarDamageSource.WATER_ARC, arc, owner),
                        damage,
                        15,
                        "water_arc",
                        1.5F
                );
                target.clearFire();
                // Whip yank: pull distant targets closer, knock close targets back
                Vec3 toOwner = owner.position().subtract(target.position());
                double horizDist = Math.hypot(toOwner.x, toOwner.z);
                Vec3 pushDir = horizDist > 3.2
                        ? new Vec3(toOwner.x, 0.0, toOwner.z).normalize().scale(0.55)
                        : look.scale(0.65);
                target.setDeltaMovement(pushDir.x, 0.34, pushDir.z);
                target.hurtMarked = true;
            }
        }

        // Snap arc visually toward the whip midpoint briefly
        Vec3 midPos = start.add(look.scale(3.0));
        arc.setPos(midPos.x, midPos.y, midPos.z);

        level.playSound(null, owner.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.9F, 1.35F);
        level.playSound(null, owner.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.85F, 1.55F);
    }
}
