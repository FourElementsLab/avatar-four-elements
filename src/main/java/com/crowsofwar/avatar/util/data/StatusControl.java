package com.crowsofwar.avatar.util.data;

import com.crowsofwar.avatar.util.RaytraceResult;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public abstract class StatusControl {
    private final int texture;
    private final String subscribedControl;
    private final CrosshairPosition position;
    private final int id;
    private RaytraceResult.Info raytrace;

    protected StatusControl(int texture, String subscribedControl, CrosshairPosition position) {
        this.texture = texture;
        this.subscribedControl = subscribedControl;
        this.position = position;
        this.raytrace = RaytraceResult.Info.NONE;
        this.id = StatusControlController.register(this);
    }

    protected void requireRaytrace(int range, boolean raycastLiquids) {
        this.raytrace = new RaytraceResult.Info(range, raycastLiquids);
    }

    public abstract boolean execute(BendingContext ctx);

    public int id() {
        return this.id;
    }

    public String getSubscribedControl() {
        return this.subscribedControl;
    }

    public RaytraceResult.Info getRaytrace() {
        return this.raytrace;
    }

    public int getTextureU() {
        return this.texture * 16 % 256;
    }

    public int getTextureV() {
        return this.texture / 16 * 16;
    }

    public CrosshairPosition getPosition() {
        return this.position;
    }

    public enum CrosshairPosition {
        ABOVE_CROSSHAIR(4, 14),
        LEFT_OF_CROSSHAIR(14, 3),
        RIGHT_OF_CROSSHAIR(-6, 3),
        BELOW_CROSSHAIR(4, -8);

        private final int x;
        private final int y;

        CrosshairPosition(int x, int y) {
            this.x = x;
            this.y = y;
        }

        public int xOffset() {
            return this.x;
        }

        public int yOffset() {
            return this.y;
        }
    }
}
