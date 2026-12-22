package com.crowsofwar.avatar.bending.bending.earth;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityShockwave;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class AbilityTectonicBlitz extends Ability {
    public AbilityTectonicBlitz() {
        super(Earthbending.ID, "tectonic_blitz");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityShockwave wave = AvatarEntities.SHOCKWAVE.get().create(level);
        if (wave != null) {
            wave.setPos(entity.getX(), entity.getY(), entity.getZ());
            wave.setOwner(entity);
            wave.setAbilityName("tectonic_blitz");
            wave.setRange(6.0F);
            wave.setDamage(6.0F);
            level.addFreshEntity(wave);
        }
    }
}
