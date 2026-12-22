package com.crowsofwar.avatar.bending.bending.fire.statctrls;

import com.crowsofwar.avatar.entity.EntityFlames;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class StatCtrlFlameStrike extends StatusControl {
    private final InteractionHand hand;

    public StatCtrlFlameStrike(InteractionHand hand) {
        super(18, hand == InteractionHand.MAIN_HAND ? "CONTROL_LEFT_CLICK" : "CONTROL_RIGHT_CLICK",
                hand == InteractionHand.MAIN_HAND ? CrosshairPosition.LEFT_OF_CROSSHAIR : CrosshairPosition.RIGHT_OF_CROSSHAIR);
        this.hand = hand;
    }

    public InteractionHand getHand() {
        return this.hand;
    }

    @Override
    public boolean execute(BendingContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level != null && !level.isClientSide) {
            EntityFlames flame = AvatarEntities.FLAMES.get().create(level);
            if (flame != null) {
                Vec3 eye = entity.getEyePosition();
                Vec3 look = entity.getLookAngle();
                flame.setPos(eye.x + look.x, eye.y + look.y, eye.z + look.z);
                flame.setOwner(entity);
                flame.setAbilityName("flame_strike");
                flame.setVelocity(look.scale(1.2));
                level.addFreshEntity(flame);
            }
        }
        return true;
    }
}
