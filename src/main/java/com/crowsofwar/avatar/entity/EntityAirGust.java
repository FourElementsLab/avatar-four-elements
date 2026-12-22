package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EntityAirGust extends EntityOffensive {
    private boolean destroyProjectiles = false;
    private boolean slowProjectiles = false;

    public EntityAirGust(EntityType<? extends EntityAirGust> type, Level level) {
        super(type, level);
        this.setAbilityName("air_gust");
        this.setElement(BendingStyleIds.AIR);
        this.setDamageTypeKey(AvatarDamageSource.AIR);
        this.setDamage(0.0F);
        this.putsOutFires = true;
    }

    @Override
    protected void spawnClientParticles() {
        for (int i = 0; i < 3; i++) {
            double ox = (this.random.nextDouble() - 0.5) * 0.7;
            double oy = (this.random.nextDouble() - 0.5) * 0.7;
            double oz = (this.random.nextDouble() - 0.5) * 0.7;
            this.level().addParticle(ParticleTypes.WHITE_SMOKE, this.getX() + ox, this.getY() + 0.3 + oy, this.getZ() + oz, 0.0, 0.01, 0.0);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && (this.destroyProjectiles || this.slowProjectiles)) {
            List<Projectile> projectiles = this.level().getEntitiesOfClass(
                    Projectile.class,
                    this.getBoundingBox().inflate(1.2),
                    p -> p.getOwner() != this.getOwner()
            );
            for (Projectile proj : projectiles) {
                if (this.destroyProjectiles) {
                    proj.discard();
                } else if (this.slowProjectiles) {
                    Vec3 slowed = proj.getDeltaMovement().scale(0.35);
                    proj.setDeltaMovement(slowed);
                    proj.hurtMarked = true;
                }
            }
        }
    }

    public boolean doesDestroyProjectiles() {
        return this.destroyProjectiles;
    }

    public void setDestroyProjectiles(boolean destroyProjectiles) {
        this.destroyProjectiles = destroyProjectiles;
    }

    public boolean doesSlowProjectiles() {
        return this.slowProjectiles;
    }

    public void setSlowProjectiles(boolean slowProjectiles) {
        this.slowProjectiles = slowProjectiles;
    }
}
