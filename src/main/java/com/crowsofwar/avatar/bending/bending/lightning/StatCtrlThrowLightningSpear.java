package com.crowsofwar.avatar.bending.bending.lightning;

import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityLightningSpear;
import com.crowsofwar.avatar.entity.data.LightningSpearBehavior;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class StatCtrlThrowLightningSpear extends StatusControl {
    public StatCtrlThrowLightningSpear() {
        super(14, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        if (entity == null || ctx.getWorld() == null) {
            return true;
        }
        EntityLightningSpear spear = AvatarEntity.lookupControlledEntity(ctx.getWorld(), EntityLightningSpear.class, entity);
        if (spear == null) {
            spear = AvatarEntity.lookupOwnedEntity(ctx.getWorld(), EntityLightningSpear.class, entity);
        }
        if (spear != null) {
            double throwSpeed = 2.0;
            Ability ability = Abilities.get("lightning_spear");
            AbilityData data = ctx.getData().getAbilityData("lightning_spear");
            if (ability != null && data != null) {
                float speedProp = ability.getProperty(Ability.SPEED, data, 7.0F);
                throwSpeed = Math.min(2.7, Math.max(1.85, 1.55 + speedProp * 0.09));
            }
            Vec3 look = entity.getLookAngle().normalize();
            Vec3 launchPos = entity.getEyePosition().add(look.scale(1.5));
            spear.setPos(launchPos.x, launchPos.y, launchPos.z);
            spear.noPhysics = false;
            spear.setSpearBehavior(new LightningSpearBehavior.Thrown());
            spear.setYRot(entity.getYRot());
            spear.setXRot(entity.getXRot());
            spear.setVelocity(look.scale(throwSpeed));
            entity.level().playSound(null, entity.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.85F, 1.35F);
        }
        return true;
    }
}
