package com.crowsofwar.avatar.bending.bending.plant;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Plantbending: Root Snare — erupts twisting roots around enemies on grass/dirt/swamp ground,
 * rooting and slowing them briefly.
 */
public class AbilityRootSnare extends Ability {
    private static final DustParticleOptions ROOT_BROWN = new DustParticleOptions(new Vector3f(0.36F, 0.24F, 0.12F), 1.4F);
    private static final DustParticleOptions ROOT_EMERALD = new DustParticleOptions(new Vector3f(0.20F, 0.82F, 0.38F), 1.25F);

    public AbilityRootSnare() {
        super(Plantbending.ID, "root_snare");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (!(level instanceof ServerLevel serverLevel) || entity == null || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }

        double range = this.getProperty(RANGE, ctx, 14.0F);
        double radius = this.getProperty(RADIUS, ctx, 5.0F);
        int durationTicks = Math.max(50, Math.round(this.getProperty(DURATION, ctx, 70.0F)));
        float damage = this.getProperty(DAMAGE, ctx, 3.5F);
        float xp = this.getProperty(XP_HIT, ctx, 3.0F);
        int perf = Math.round(this.getProperty(PERFORMANCE, ctx, 20.0F));

        Vec3 eye = entity.getEyePosition();
        Vec3 end = eye.add(entity.getLookAngle().scale(range));
        BlockHitResult hit = serverLevel.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, entity));
        Vec3 center = hit.getType() != HitResult.Type.MISS ? hit.getLocation() : entity.position().add(entity.getLookAngle().scale(5.0));

        AABB area = new AABB(center, center).inflate(radius, 3.0, radius);
        List<LivingEntity> targets = serverLevel.getEntitiesOfClass(
                LivingEntity.class,
                area,
                e -> e != entity && e.isAlive() && DamageUtils.isDamageable(entity, e)
        );

        int rootedCount = 0;
        for (LivingEntity target : targets) {
            BlockPos below = target.blockPosition().below();
            BlockState state = serverLevel.getBlockState(below);
            boolean naturalGround = isPlantGround(state);
            int effDuration = naturalGround ? durationTicks : (durationTicks * 2) / 3;
            int slowAmp = naturalGround ? 5 : 3;

            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, effDuration, slowAmp));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, effDuration, 0));
            target.setDeltaMovement(0.0, Math.min(0.0, target.getDeltaMovement().y), 0.0);
            target.hurtMarked = true;

            DamageSource src = AvatarDamageSource.causeWaterDamage(serverLevel, entity, entity);
            DamageUtils.attackEntity(entity, target, src, damage, perf, this.getName(), xp);
            spawnRootRing(serverLevel, target.position());
            rootedCount++;
        }

        if (rootedCount == 0) {
            spawnRootRing(serverLevel, center);
        }
        serverLevel.playSound(null, BlockPos.containing(center), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1.1F, 0.85F);
        serverLevel.playSound(null, BlockPos.containing(center), SoundEvents.MANGROVE_ROOTS_PLACE, SoundSource.PLAYERS, 1.0F, 0.9F);
    }

    private static boolean isPlantGround(BlockState state) {
        return state.is(BlockTags.DIRT)
                || state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.MOSS_BLOCK)
                || state.is(Blocks.MUD)
                || state.is(Blocks.MUDDY_MANGROVE_ROOTS)
                || state.is(Blocks.MANGROVE_ROOTS)
                || state.is(BlockTags.LEAVES);
    }

    private static void spawnRootRing(ServerLevel level, Vec3 pos) {
        for (int i = 0; i < 16; i++) {
            double ang = (Math.PI * 2.0 * i) / 16.0;
            double x = pos.x + Math.cos(ang) * 0.85;
            double z = pos.z + Math.sin(ang) * 0.85;
            level.sendParticles(ROOT_BROWN, x, pos.y + 0.35, z, 2, 0.1, 0.25, 0.1, 0.01);
            if (i % 2 == 0) {
                level.sendParticles(ROOT_EMERALD, x, pos.y + 0.65, z, 1, 0.12, 0.25, 0.12, 0.01);
            }
        }
        level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, pos.x, pos.y + 0.8, pos.z, 8, 0.6, 0.4, 0.6, 0.02);
    }
}
