package com.crowsofwar.avatar.bending.bending.fire.statctrls;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.world.InteractionHand;

public class StatCtrlChargeFlameStrike extends StatusControl {
    private final InteractionHand hand;
    private final boolean start;

    public StatCtrlChargeFlameStrike(InteractionHand hand, boolean start) {
        super(start ? 4 : 5, hand == InteractionHand.MAIN_HAND ? (start ? "CONTROL_RIGHT_CLICK_DOWN" : "CONTROL_RIGHT_CLICK_UP") : (start ? "CONTROL_LEFT_CLICK_DOWN" : "CONTROL_LEFT_CLICK_UP"), hand == InteractionHand.MAIN_HAND ? CrosshairPosition.RIGHT_OF_CROSSHAIR : CrosshairPosition.LEFT_OF_CROSSHAIR);
        this.hand = hand;
        this.start = start;
    }

    public InteractionHand getHand() {
        return this.hand;
    }

    public boolean isStart() {
        return this.start;
    }

    @Override
    public boolean execute(BendingContext ctx) {
        return true;
    }
}
