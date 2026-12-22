package com.crowsofwar.avatar.bending.bending.combustion;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityExplosionSpawner;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityExplosivePillar extends Ability {
    public AbilityExplosivePillar() {
        super(Combustionbending.ID, "explosive_pillar");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }

        entity.swing(InteractionHand.MAIN_HAND, true);
        Vec3 look = new Vec3(entity.getLookAngle().x, 0.0, entity.getLookAngle().z).normalize();

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.FLAME, entity.getX() + look.x * 1.4, entity.getY() + 0.4, entity.getZ() + look.z * 1.4, 12, 0.25, 0.15, 0.25, 0.08);
            serverLevel.sendParticles(ParticleTypes.LAVA, entity.getX() + look.x * 1.4, entity.getY() + 0.3, entity.getZ() + look.z * 1.4, 10, 0.35, 0.15, 0.35, 0.12);
            serverLevel.playSound(null, entity.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.15F, 1.35F);
            serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.95F, 0.9F);
        }

        EntityExplosionSpawner spawner = AvatarEntities.EXPLOSION_SPAWNER.get().create(level);
        if (spawner != null) {
            spawner.setPos(entity.getX() + look.x * 2.0, entity.getY(), entity.getZ() + look.z * 2.0);
            spawner.setOwner(entity);
            spawner.setVelocity(look.scale(0.6));
            spawner.setDamage(this.getProperty(DAMAGE, ctx, 5.0F));
            level.addFreshEntity(spawner);
        }
    }
}
