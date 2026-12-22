package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3f;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.entity.data.IFireEntity;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class EntityFlames extends EntityOffensive implements IFireEntity {
    public EntityFlames(EntityType<? extends EntityFlames> type, Level level) {
        super(type, level);
        this.setAbilityName("flamethrower");
        this.setElement(BendingStyleIds.FIRE);
        this.setDamageTypeKey(AvatarDamageSource.FLAMES);
        this.setsFires = true;
        this.lightTnt = true;
        this.setFireTime(3);
        this.setLifeTime(25);
    }

    @Override
    protected void spawnClientParticles() {
        FireColor fc = FireKarmaHandler.getFireColor(this.getOwner());
        for (int i = 0; i < 3; i++) {
            double ox = (this.random.nextDouble() - 0.5) * 0.45;
            double oy = (this.random.nextDouble() - 0.5) * 0.45;
            double oz = (this.random.nextDouble() - 0.5) * 0.45;
            if (fc == FireColor.BLUE) {
                this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, this.getX() + ox, this.getY() + 0.25 + oy, this.getZ() + oz, 0.0, 0.02, 0.0);
            } else if (fc == FireColor.GOLDEN) {
                this.level().addParticle(AvatarParticles.FIRE.get(), this.getX() + ox, this.getY() + 0.25 + oy, this.getZ() + oz, 0.0, 0.02, 0.0);
            } else {
                this.level().addParticle(ParticleTypes.FLAME, this.getX() + ox, this.getY() + 0.25 + oy, this.getZ() + oz, 0.0, 0.02, 0.0);
            }
        }
    }

    @Override
    public void tick() {
        if (this.level() instanceof ServerLevel sl && this.tickCount % 2 == 0) {
            FireColor fc = FireKarmaHandler.getFireColor(this.getOwner());
            if (fc == FireColor.BLUE) {
                sl.sendParticles(new DustParticleOptions(new Vector3f(0.18F, 0.82F, 1.0F), 1.25F), this.getX(), this.getY() + 0.15, this.getZ(), 2, 0.15, 0.15, 0.15, 0.02);
            } else if (fc == FireColor.GOLDEN) {
                sl.sendParticles(new DustParticleOptions(FireKarmaHandler.getFireRgb(FireColor.GOLDEN), 1.25F), this.getX(), this.getY() + 0.15, this.getZ(), 2, 0.15, 0.15, 0.15, 0.02);
                sl.sendParticles(new DustParticleOptions(FireKarmaHandler.getCoreRgb(FireColor.GOLDEN), 0.95F), this.getX(), this.getY() + 0.18, this.getZ(), 1, 0.12, 0.12, 0.12, 0.02);
            }
        }
        if (!this.level().isClientSide && this.isInWater()) {
            this.discard();
            return;
        }
        super.tick();
    }
}
