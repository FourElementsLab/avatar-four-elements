package com.crowsofwar.avatar.client.uitools;

public class Frame {
    public static final Frame SCREEN = new Frame() {
        @Override
        public Measurement.Vec2 getCoordsMin() {
            return new Measurement.Vec2(0.0F, 0.0F);
        }

        @Override
        public Measurement.Vec2 getDimensions() {
            return new Measurement.Vec2(ScreenInfo.guiWidth(), ScreenInfo.guiHeight());
        }
    };

    private Measurement.Vec2 pos = new Measurement.Vec2(0.0F, 0.0F);
    private Measurement.Vec2 dimensions = new Measurement.Vec2(100.0F, 100.0F);

    public Frame() {
    }

    public Frame(float x, float y, float width, float height) {
        this.pos = new Measurement.Vec2(x, y);
        this.dimensions = new Measurement.Vec2(width, height);
    }

    public void setPosition(float x, float y) {
        this.pos = new Measurement.Vec2(x, y);
    }

    public void setDimensions(float width, float height) {
        this.dimensions = new Measurement.Vec2(width, height);
    }

    public Measurement.Vec2 getCoordsMin() {
        return this.pos;
    }

    public Measurement.Vec2 getCoordsMax() {
        Measurement.Vec2 min = getCoordsMin();
        Measurement.Vec2 dim = getDimensions();
        return new Measurement.Vec2(min.x() + dim.x(), min.y() + dim.y());
    }

    public Measurement.Vec2 getDimensions() {
        return this.dimensions;
    }
}
