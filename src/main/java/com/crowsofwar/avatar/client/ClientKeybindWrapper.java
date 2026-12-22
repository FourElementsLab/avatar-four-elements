package com.crowsofwar.avatar.client;

import com.crowsofwar.avatar.client.controls.KeybindingWrapper;
import net.minecraft.client.KeyMapping;
import org.jetbrains.annotations.Nullable;

public class ClientKeybindWrapper implements KeybindingWrapper {
    @Nullable
    private final KeyMapping keyMapping;

    public ClientKeybindWrapper(@Nullable KeyMapping keyMapping) {
        this.keyMapping = keyMapping;
    }

    @Override
    public boolean isPressed() {
        return this.keyMapping != null && this.keyMapping.consumeClick();
    }

    @Override
    public boolean isDown() {
        return this.keyMapping != null && this.keyMapping.isDown();
    }

    @Override
    public String getDisplayName() {
        return this.keyMapping != null ? this.keyMapping.getTranslatedKeyMessage().getString() : "";
    }

    @Nullable
    public KeyMapping getKeyMapping() {
        return this.keyMapping;
    }
}
