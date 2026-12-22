package com.crowsofwar.avatar.bending.bending.spirit;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.mob.EntityBender;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Spirit Sense: highlights nearby benders, bosses, and structures within a 40-block radius.
 */
public class AbilitySpiritSense extends Ability {
    private static final double SENSE_RADIUS = 40.0;
    private static final DustParticleOptions SPIRIT_RING = new DustParticleOptions(new Vector3f(0.35F, 0.92F, 1.0F), 1.6F);

    public AbilitySpiritSense() {
        super(Spiritbending.ID, "spirit_sense");
        this.setBaseTier(2);
        this.setBuff(true);
    }

    @Override
    public void execute(AbilityContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        if (entity == null || entity.level().isClientSide || !(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }

        int glowTicks = this.getIntProperty(DURATION, ctx, 180); // 9 seconds
        int bendersFound = 0;
        int bossesFound = 0;

        List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(
                LivingEntity.class,
                entity.getBoundingBox().inflate(SENSE_RADIUS),
                e -> e != entity && e.isAlive()
        );

        for (LivingEntity target : nearby) {
            boolean isBoss = isBossEntity(target);
            boolean isBender = isBenderEntity(target);
            if (isBoss || isBender) {
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, glowTicks, 0, false, false));
                serverLevel.sendParticles(SPIRIT_RING, target.getX(), target.getY() + target.getBbHeight() + 0.4, target.getZ(), 10, 0.35, 0.35, 0.35, 0.02);
                if (isBoss) {
                    bossesFound++;
                } else {
                    bendersFound++;
                }
            }
        }

        // Scan nearest structure within ~40 blocks (3 chunks)
        BlockPos nearestStruct = findNearestStructure(serverLevel, entity.blockPosition());
        String structInfo = "";
        if (nearestStruct != null) {
            double dist = Math.sqrt(entity.blockPosition().distSqr(nearestStruct));
            if (dist <= SENSE_RADIUS) {
                structInfo = String.format(" | %s (%dm)", nearestStruct.toShortString(), (int) Math.round(dist));
                // Spawn spirit particle beam pointing toward the structure
                Vec3 start = entity.getEyePosition();
                Vec3 dir = Vec3.atCenterOf(nearestStruct).subtract(start).normalize();
                for (int i = 2; i <= 14; i++) {
                    Vec3 p = start.add(dir.scale(i * 1.2));
                    serverLevel.sendParticles(SPIRIT_RING, p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0.01);
                }
            }
        }

        // Expanding astral pulse ring around the player
        for (int i = 0; i < 24; i++) {
            double angle = (Math.PI * 2.0 * i) / 24.0;
            serverLevel.sendParticles(SPIRIT_RING, entity.getX() + Math.cos(angle) * 2.5, entity.getY() + 1.0, entity.getZ() + Math.sin(angle) * 2.5, 1, 0.05, 0.05, 0.05, 0.01);
        }
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9F, 1.5F);

        if (entity instanceof ServerPlayer player) {
            player.displayClientMessage(
                    Component.translatable("avatar.ability.spirit_sense.result", bendersFound, bossesFound, structInfo),
                    true
            );
        }
    }

    private static boolean isBossEntity(LivingEntity entity) {
        return entity instanceof WitherBoss
                || entity instanceof EnderDragon
                || entity instanceof Warden
                || entity instanceof ElderGuardian
                || entity.getMaxHealth() >= 100.0F;
    }

    private static boolean isBenderEntity(LivingEntity entity) {
        if (entity instanceof EntityBender) {
            return true;
        }
        if (entity instanceof Player p) {
            BendingData data = BendingData.get(p);
            return data != null && !data.getAllBendingIds().isEmpty();
        }
        return false;
    }

    private static BlockPos findNearestStructure(ServerLevel level, BlockPos origin) {
        List<TagKey<Structure>> tags = List.of(
                StructureTags.VILLAGE,
                StructureTags.MINESHAFT,
                StructureTags.RUINED_PORTAL,
                StructureTags.EYE_OF_ENDER_LOCATED
        );
        BlockPos closest = null;
        double bestDistSq = SENSE_RADIUS * SENSE_RADIUS;
        for (TagKey<Structure> tag : tags) {
            BlockPos found = level.findNearestMapStructure(tag, origin, 3, false);
            if (found != null) {
                double dSq = origin.distSqr(found);
                if (dSq <= bestDistSq) {
                    bestDistSq = dSq;
                    closest = found;
                }
            }
        }
        return closest;
    }
}
