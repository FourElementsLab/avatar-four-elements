package com.crowsofwar.avatar.client.uitools;

public final class Measurement {
    private final float pixels;
    private final float percent;
    private final boolean isWidth;

    private Measurement(float pixels, float percent, boolean isWidth) {
        this.pixels = pixels;
        this.percent = percent;
        this.isWidth = isWidth;
    }

    public static Measurement fromPixels(float pixels) {
        return new Measurement(pixels, 0.0F, true);
    }

    public static Measurement fromPercent(float percent, boolean isWidth) {
        return new Measurement(0.0F, percent, isWidth);
    }

    public static Measurement fromPercent(Frame frame, float percent, boolean isWidth) {
        float base = isWidth ? frame.getDimensions().x() : frame.getDimensions().y();
        return fromPixels(base * (percent / 100.0F));
    }

    public float pixels() {
        if (this.percent != 0.0F) {
            float dim = this.isWidth ? ScreenInfo.guiWidth() : ScreenInfo.guiHeight();
            return dim * (this.percent / 100.0F);
        }
        return this.pixels;
    }

    public float xInPixels() {
        return this.pixels();
    }

    public float yInPixels() {
        return this.pixels();
    }

    public Measurement plus(Measurement other) {
        return fromPixels(this.pixels() + other.pixels());
    }

    public Measurement minus(Measurement other) {
        return fromPixels(this.pixels() - other.pixels());
    }

    public Measurement times(float factor) {
        return fromPixels(this.pixels() * factor);
    }

    public static final class Vec2 {
        private final float x;
        private final float y;

        public Vec2(float x, float y) {
            this.x = x;
            this.y = y;
        }

        public float x() {
            return this.x;
        }

        public float y() {
            return this.y;
        }

        public Vec2 plus(Vec2 other) {
            return new Vec2(this.x + other.x, this.y + other.y);
        }

        public Vec2 minus(Vec2 other) {
            return new Vec2(this.x - other.x, this.y - other.y);
        }
    }
}
