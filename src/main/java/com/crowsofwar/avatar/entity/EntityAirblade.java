package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class EntityAirblade extends EntityOffensive {
    private boolean chainAttack = false;
    private int armorPiercing = 0;

    public EntityAirblade(EntityType<? extends EntityAirblade> type, Level level) {
        super(type, level);
        this.setAbilityName("airblade");
        this.setElement(BendingStyleIds.AIR);
        this.setDamageTypeKey(AvatarDamageSource.AIRBLADE);
        this.setDamage(4.0F);
        this.putsOutFires = true;
    }

    @Override
    protected void spawnClientParticles() {
        for (int i = 0; i < 2; i++) {
            double ox = (this.random.nextDouble() - 0.5) * 0.5;
            double oy = (this.random.nextDouble() - 0.5) * 0.3;
            double oz = (this.random.nextDouble() - 0.5) * 0.5;
            this.level().addParticle(ParticleTypes.WHITE_SMOKE, this.getX() + ox, this.getY() + 0.2 + oy, this.getZ() + oz, 0.0, 0.0, 0.0);
        }
        if (this.tickCount % 3 == 0) {
            this.level().addParticle(ParticleTypes.SWEEP_ATTACK, this.getX(), this.getY() + 0.2, this.getZ(), 0.0, 0.0, 0.0);
        }
    }

    public boolean isChainAttack() {
        return this.chainAttack;
    }

    public void setChainAttack(boolean chainAttack) {
        this.chainAttack = chainAttack;
    }

    public int getArmorPiercing() {
        return this.armorPiercing;
    }

    public void setArmorPiercing(int armorPiercing) {
        this.armorPiercing = armorPiercing;
    }
}
