package com.crowsofwar.avatar.bending.bending.air.statctrls;

import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityAirBubble;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public class StatCtrlBubbleExpand extends StatusControl {
    public StatCtrlBubbleExpand() {
        super(11, "CONTROL_LEFT_CLICK", CrosshairPosition.LEFT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        EntityAirBubble bubble = AvatarEntity.lookupControlledEntity(ctx.getWorld(), EntityAirBubble.class, ctx.getBenderEntity());
        if (bubble == null || bubble.isRemoved()) {
            ctx.getData().removeStatusControl(StatusControlController.BUBBLE_CONTRACT);
            return true;
        }
        float nextSize = bubble.getShieldSize() >= 4.0F ? 1.8F : Math.min(4.0F, bubble.getShieldSize() + 0.5F);
        bubble.setShieldSize(nextSize);
        if (ctx.getWorld() != null && ctx.getBenderEntity() != null) {
            ctx.getWorld().playSound(null, ctx.getBenderEntity().blockPosition(), SoundEvents.BREEZE_IDLE_AIR, SoundSource.PLAYERS, 0.5F, 1.2F);
        }
        return false;
    }
}
