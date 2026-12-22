package com.crowsofwar.avatar.bending.bending.energy;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Pure cosmic Energy Beam (cyan-white core with golden-amber outer spiral) that pierces enemies
 * along the bender's line of sight.
 */
public class AbilityEnergyBeam extends Ability {
    private static final DustParticleOptions CYAN_CORE = new DustParticleOptions(new Vector3f(0.45F, 0.92F, 1.0F), 1.65F);
    private static final DustParticleOptions GOLD_SPIRAL = new DustParticleOptions(new Vector3f(1.0F, 0.84F, 0.30F), 1.35F);

    public AbilityEnergyBeam() {
        super(Energybending.ID, "energy_beam");
        this.setBaseTier(4);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity caster = ctx.getBenderEntity();
        if (!(level instanceof ServerLevel serverLevel) || caster == null) {
            return;
        }
        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }

        float scale = AvatarStateHandler.getRadiusMultiplier(caster);
        double range = this.getProperty(RANGE, ctx, 24.0F) * scale;
        float damage = this.getProperty(DAMAGE, ctx, 10.0F);
        double hitRadius = 1.15 * scale;

        Vec3 start = caster.getEyePosition().add(0.0, -0.15, 0.0);
        Vec3 dir = caster.getLookAngle().normalize();
        // Orthogonal basis for twin cosmic spiral
        Vec3 up = Math.abs(dir.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        Vec3 right = dir.cross(up).normalize();
        Vec3 orthoUp = right.cross(dir).normalize();

        Set<UUID> hitIds = new HashSet<>();
        int steps = (int) (range * 2.5);
        for (int i = 1; i <= steps; i++) {
            double d = i * 0.4;
            Vec3 pos = start.add(dir.scale(d));
            if (serverLevel.getBlockState(net.minecraft.core.BlockPos.containing(pos)).isSolidRender(serverLevel, net.minecraft.core.BlockPos.containing(pos))) {
                serverLevel.sendParticles(ParticleTypes.FLASH, pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
                serverLevel.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 14, 0.35, 0.35, 0.35, 0.12);
                break;
            }

            // Core beam + twin cyan/gold spiral
            serverLevel.sendParticles(CYAN_CORE, pos.x, pos.y, pos.z, 2, 0.05, 0.05, 0.05, 0.0);
            double angle = d * 1.15;
            double rad = 0.32;
            Vec3 spiralA = pos.add(right.scale(Math.cos(angle) * rad)).add(orthoUp.scale(Math.sin(angle) * rad));
            Vec3 spiralB = pos.add(right.scale(-Math.cos(angle) * rad)).add(orthoUp.scale(-Math.sin(angle) * rad));
            serverLevel.sendParticles(GOLD_SPIRAL, spiralA.x, spiralA.y, spiralA.z, 1, 0.0, 0.0, 0.0, 0.0);
            if (i % 2 == 0) {
                serverLevel.sendParticles(ParticleTypes.END_ROD, spiralB.x, spiralB.y, spiralB.z, 1, 0.02, 0.02, 0.02, 0.01);
            }

            AABB box = new AABB(pos.x - hitRadius, pos.y - hitRadius, pos.z - hitRadius,
                    pos.x + hitRadius, pos.y + hitRadius, pos.z + hitRadius);
            List<LivingEntity> targets = serverLevel.getEntitiesOfClass(
                    LivingEntity.class, box, e -> e.isAlive() && e != caster && !hitIds.contains(e.getUUID())
            );
            for (LivingEntity target : targets) {
                hitIds.add(target.getUUID());
                if (caster instanceof Player player) {
                    target.hurt(serverLevel.damageSources().indirectMagic(player, player), damage);
                } else {
                    target.hurt(serverLevel.damageSources().magic(), damage);
                }
                target.setDeltaMovement(dir.x * 1.15, 0.38, dir.z * 1.15);
                target.hurtMarked = true;
                serverLevel.sendParticles(ParticleTypes.FLASH, target.getX(), target.getY() + 1.0, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            }
        }

        serverLevel.playSound(null, caster.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2F, 1.35F);
        serverLevel.playSound(null, caster.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.7F, 1.4F);
    }
}
