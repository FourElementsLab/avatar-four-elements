package com.crowsofwar.avatar.client.uitools;

public interface UiTransform {
    void update(float partialTicks);

    Measurement.Vec2 coordinates();

    float scale();
}
