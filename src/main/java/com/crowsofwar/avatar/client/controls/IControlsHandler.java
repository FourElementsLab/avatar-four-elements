package com.crowsofwar.avatar.client.controls;

import java.util.List;
import org.jetbrains.annotations.Nullable;

public interface IControlsHandler {
    boolean isControlPressed(AvatarControl control);

    boolean isControlDown(AvatarControl control);

    int getKeyCode(AvatarControl control);

    @Nullable
    String getDisplayName(AvatarControl control);

    List<AvatarControl> getAllPressed();
}
