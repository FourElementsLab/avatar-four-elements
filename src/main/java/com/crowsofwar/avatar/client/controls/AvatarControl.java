package com.crowsofwar.avatar.client.controls;

import com.crowsofwar.avatar.client.ClientInput;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

public final class AvatarControl {
    private static final List<AvatarControl> CONTROLS = new ArrayList<>();
    private static final Map<String, AvatarControl> BY_NAME = new HashMap<>();

    public static List<AvatarControl> ALL_CONTROLS = Collections.emptyList();
    public static AvatarControl KEY_USE_BENDING;
    public static AvatarControl KEY_BENDING_CYCLE_LEFT;
    public static AvatarControl KEY_BENDING_CYCLE_RIGHT;
    public static AvatarControl KEY_SKILLS;
    public static AvatarControl KEY_SWITCH;
    public static AvatarControl KEY_TRANSFER_BISON;
    public static AvatarControl KEY_AVATAR_STATE;

    public static AvatarControl CONTROL_LEFT_CLICK;
    public static AvatarControl CONTROL_RIGHT_CLICK;
    public static AvatarControl CONTROL_MIDDLE_CLICK;
    public static AvatarControl CONTROL_LEFT_CLICK_DOWN;
    public static AvatarControl CONTROL_RIGHT_CLICK_DOWN;
    public static AvatarControl CONTROL_MIDDLE_CLICK_DOWN;
    public static AvatarControl CONTROL_JUMP;
    public static AvatarControl CONTROL_LEFT_CLICK_UP;
    public static AvatarControl CONTROL_RIGHT_CLICK_UP;
    public static AvatarControl CONTROL_MIDDLE_CLICK_UP;
    public static AvatarControl CONTROL_SHIFT;

    private final String name;
    private final boolean needsKeybinding;
    @Nullable
    private KeybindingWrapper kb;

    private AvatarControl(String name, boolean keybinding, String... aliases) {
        this.name = name;
        this.needsKeybinding = keybinding;
        CONTROLS.add(this);
        BY_NAME.put(name, this);
        for (String alias : aliases) {
            BY_NAME.put(alias, this);
        }
    }

    public static void initControls() {
        if (!CONTROLS.isEmpty()) {
            return;
        }
        KEY_USE_BENDING = new AvatarControl("avatar.Bend", true, "KEY_USE_BENDING");
        KEY_BENDING_CYCLE_LEFT = new AvatarControl("avatar.BendingCycleLeft", true, "KEY_BENDING_CYCLE_LEFT");
        KEY_BENDING_CYCLE_RIGHT = new AvatarControl("avatar.BendingCycleRight", true, "KEY_BENDING_CYCLE_RIGHT");
        KEY_SKILLS = new AvatarControl("avatar.Skills", true, "KEY_SKILLS");
        KEY_SWITCH = new AvatarControl("avatar.Switch", true, "KEY_SWITCH");
        KEY_TRANSFER_BISON = new AvatarControl("avatar.TransferBison", true, "KEY_TRANSFER_BISON");
        KEY_AVATAR_STATE = new AvatarControl("avatar.AvatarState", true, "KEY_AVATAR_STATE");

        CONTROL_LEFT_CLICK = new AvatarControl("CONTROL_LEFT_CLICK", false, "key.attack", "LeftClick");
        CONTROL_RIGHT_CLICK = new AvatarControl("CONTROL_RIGHT_CLICK", false, "key.use", "RightClick");
        CONTROL_MIDDLE_CLICK = new AvatarControl("CONTROL_MIDDLE_CLICK", false, "MiddleClick");
        CONTROL_LEFT_CLICK_DOWN = new AvatarControl("CONTROL_LEFT_CLICK_DOWN", false, "LeftClickDown");
        CONTROL_RIGHT_CLICK_DOWN = new AvatarControl("CONTROL_RIGHT_CLICK_DOWN", false, "RightClickDown");
        CONTROL_MIDDLE_CLICK_DOWN = new AvatarControl("CONTROL_MIDDLE_CLICK_DOWN", false, "MiddleClickDown");
        CONTROL_JUMP = new AvatarControl("CONTROL_JUMP", false, "CONTROL_SPACE", "key.jump", "Jump");
        CONTROL_LEFT_CLICK_UP = new AvatarControl("CONTROL_LEFT_CLICK_UP", false, "LeftClickUp");
        CONTROL_RIGHT_CLICK_UP = new AvatarControl("CONTROL_RIGHT_CLICK_UP", false, "RightClickUp");
        CONTROL_MIDDLE_CLICK_UP = new AvatarControl("CONTROL_MIDDLE_CLICK_UP", false, "MiddleClickUp");
        CONTROL_SHIFT = new AvatarControl("CONTROL_SHIFT", false, "key.sneak", "Shift");

        ALL_CONTROLS = Collections.unmodifiableList(CONTROLS);
    }

    @Nullable
    public static AvatarControl fromName(@Nullable String name) {
        if (name == null) {
            return null;
        }
        if (CONTROLS.isEmpty()) {
            initControls();
        }
        return BY_NAME.get(name);
    }

    public String getName() {
        return this.name;
    }

    @Nullable
    public KeybindingWrapper getKeybinding() {
        if (this.needsKeybinding && this.kb == null) {
            this.kb = ClientInput.getInstance().createKeybindWrapper(this.name);
        }
        return this.kb;
    }

    public boolean isKeybinding() {
        return this.needsKeybinding && this.getKeybinding() != null;
    }

    public boolean isPressed() {
        if (this.isKeybinding()) {
            KeybindingWrapper wrapper = this.getKeybinding();
            return wrapper != null && wrapper.isPressed();
        }
        return ClientInput.getInstance().isControlPressed(this);
    }

    public boolean isDown() {
        if (this.isKeybinding()) {
            KeybindingWrapper wrapper = this.getKeybinding();
            return wrapper != null && wrapper.isDown();
        }
        return ClientInput.getInstance().isControlDown(this);
    }
}
