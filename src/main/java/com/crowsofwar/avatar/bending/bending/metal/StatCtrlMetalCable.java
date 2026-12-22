package com.crowsofwar.avatar.bending.bending.metal;

import com.crowsofwar.avatar.entity.EntityMetalCable;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class StatCtrlMetalCable extends StatusControl {
    private final boolean bindMode;

    public StatCtrlMetalCable(boolean bindMode) {
        super(
                bindMode ? 25 : 14,
                bindMode ? "CONTROL_RIGHT_CLICK" : "CONTROL_LEFT_CLICK",
                bindMode ? CrosshairPosition.RIGHT_OF_CROSSHAIR : CrosshairPosition.LEFT_OF_CROSSHAIR
        );
        this.bindMode = bindMode;
    }

    @Override
    public boolean execute(BendingContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level != null && !level.isClientSide && entity != null) {
            EntityMetalCable cable = AvatarEntities.METAL_CABLE.get().create(level);
            if (cable != null) {
                Vec3 eye = entity.getEyePosition();
                Vec3 look = entity.getLookAngle();
                cable.setPos(eye.x + look.x * 0.9, eye.y - 0.1 + look.y * 0.9, eye.z + look.z * 0.9);
                cable.setOwner(entity);
                cable.setBindMode(this.bindMode);
                cable.setVelocity(look.scale(1.8));
                level.addFreshEntity(cable);
                level.playSound(null, entity.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 0.9F, this.bindMode ? 0.85F : 1.3F);
            }
            ctx.getData().removeStatusControl(StatusControlController.METAL_CABLE_GRAPPLE);
            ctx.getData().removeStatusControl(StatusControlController.METAL_CABLE_BIND);
        }
        return true;
    }
}
