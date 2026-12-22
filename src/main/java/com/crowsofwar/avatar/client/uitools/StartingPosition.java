package com.crowsofwar.avatar.client.uitools;

public enum StartingPosition {
    TOP_LEFT(0.0F, 0.0F),
    TOP_CENTER(0.5F, 0.0F),
    TOP_RIGHT(1.0F, 0.0F),
    MIDDLE_LEFT(0.0F, 0.5F),
    MIDDLE_CENTER(0.5F, 0.5F),
    MIDDLE_RIGHT(1.0F, 0.5F),
    BOTTOM_LEFT(0.0F, 1.0F),
    BOTTOM_CENTER(0.5F, 1.0F),
    BOTTOM_RIGHT(1.0F, 1.0F);

    private final float x;
    private final float y;

    StartingPosition(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public float getX() {
        return this.x;
    }

    public float getY() {
        return this.y;
    }

    public StartingPosition minus(StartingPosition other) {
        return this;
    }
}
