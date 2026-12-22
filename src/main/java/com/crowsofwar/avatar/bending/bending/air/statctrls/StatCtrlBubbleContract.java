package com.crowsofwar.avatar.bending.bending.air.statctrls;

import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityAirBubble;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public class StatCtrlBubbleContract extends StatusControl {
    public StatCtrlBubbleContract() {
        super(12, "CONTROL_RIGHT_CLICK", CrosshairPosition.RIGHT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        EntityAirBubble bubble = AvatarEntity.lookupControlledEntity(ctx.getWorld(), EntityAirBubble.class, ctx.getBenderEntity());
        if (bubble != null) {
            bubble.discard();
            if (ctx.getWorld() != null && ctx.getBenderEntity() != null) {
                ctx.getWorld().playSound(null, ctx.getBenderEntity().blockPosition(), SoundEvents.BREEZE_IDLE_AIR, SoundSource.PLAYERS, 0.7F, 0.9F);
            }
        }
        ctx.getData().removeStatusControl(StatusControlController.BUBBLE_EXPAND);
        return true;
    }
}
