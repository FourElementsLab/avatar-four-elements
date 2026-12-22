package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class EntityLightningSpawner extends EntityOffensive {
    private int boltsRemaining = 5;
    private int frequency = 6;

    public EntityLightningSpawner(EntityType<? extends EntityLightningSpawner> type, Level level) {
        super(type, level);
        this.setAbilityName("lightning_raze");
        this.setElement(BendingStyleIds.LIGHTNING);
        this.setDamageTypeKey(AvatarDamageSource.LIGHTNING);
        this.setPierces(true);
        this.setLifeTime(60);
        this.noPhysics = true;
    }

    @Override
    protected boolean shouldDiscardOnBlockCollision() {
        return false;
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return false;
    }

    @Override
    protected void spawnClientParticles() {
        for (int i = 0; i < 4; i++) {
            double ox = (this.random.nextDouble() - 0.5) * 1.4;
            double oz = (this.random.nextDouble() - 0.5) * 1.4;
            this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, this.getX() + ox, this.getY() + 0.35, this.getZ() + oz, 0.0, 0.15, 0.0);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isAlive() || this.level().isClientSide) {
            return;
        }
        if (this.tickCount >= 3 && this.tickCount % this.frequency == 0) {
            this.spawnLightningBolt();
            this.boltsRemaining--;
            if (this.boltsRemaining <= 0) {
                this.discard();
            }
        }
    }

    private void spawnLightningBolt() {
        Level level = this.level();
        EntityAvatarLightning bolt = AvatarEntities.AVATAR_LIGHTNING.get().create(level);
        if (bolt == null) {
            return;
        }
        double jitterX = (this.random.nextDouble() - 0.5) * 2.2;
        double jitterZ = (this.random.nextDouble() - 0.5) * 2.2;
        double strikeX = this.getX() + jitterX;
        double strikeZ = this.getZ() + jitterZ;
        BlockPos groundPos = BlockPos.containing(strikeX, this.getY(), strikeZ);
        int upSteps = 0;
        while (upSteps < 8 && !level.getBlockState(groundPos).isAir() && groundPos.getY() < level.getMaxBuildHeight() - 1) {
            groundPos = groundPos.above();
            upSteps++;
        }
        int downSteps = 0;
        while (downSteps < 14 && groundPos.getY() > level.getMinBuildHeight() && level.getBlockState(groundPos.below()).isAir()) {
            groundPos = groundPos.below();
            downSteps++;
        }
        bolt.setPos(strikeX, groundPos.getY(), strikeZ);
        bolt.setOwner(this.getOwner());
        bolt.setDamage(this.getDamage());
        bolt.setAbilityName(this.getAbilityName());
        bolt.setPerformanceAmount(this.getPerformanceAmount());
        bolt.setXp(this.getXp());
        level.addFreshEntity(bolt);
        level.playSound(null, groundPos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.2F, 1.0F + this.random.nextFloat() * 0.2F);
    }

    public int getBoltsRemaining() {
        return this.boltsRemaining;
    }

    public void setBoltsRemaining(int boltsRemaining) {
        this.boltsRemaining = Math.max(1, boltsRemaining);
    }

    public int getFrequency() {
        return this.frequency;
    }

    public void setFrequency(int frequency) {
        this.frequency = Math.max(2, frequency);
    }
}
