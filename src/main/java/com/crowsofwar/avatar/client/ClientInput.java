package com.crowsofwar.avatar.client;

import com.crowsofwar.avatar.AvatarLog;
import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.client.controls.AvatarControl;
import com.crowsofwar.avatar.client.controls.IControlsHandler;
import com.crowsofwar.avatar.client.controls.KeybindingWrapper;
import com.crowsofwar.avatar.client.event.BendingAnimationHandler;
import com.crowsofwar.avatar.client.gui.AvatarUiRenderer;
import com.crowsofwar.avatar.config.ConfigClient;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketSConfirmTransfer;
import com.crowsofwar.avatar.network.packets.PacketSCycleBending;
import com.crowsofwar.avatar.network.packets.PacketSSetActiveBending;
import com.crowsofwar.avatar.network.packets.PacketSOpenUnlockGui;
import com.crowsofwar.avatar.network.packets.PacketSSkillsMenu;
import com.crowsofwar.avatar.network.packets.PacketSUseAbility;
import com.crowsofwar.avatar.network.packets.PacketSUseBending;
import com.crowsofwar.avatar.network.packets.PacketSUseStatusControl;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.network.packets.PacketSToggleAvatarState;
import com.crowsofwar.avatar.network.packets.PacketSWallJump;
import com.crowsofwar.avatar.util.Raytrace;
import com.crowsofwar.avatar.util.RaytraceResult;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.WallJumpManager;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public class ClientInput implements IControlsHandler {
    private static final ClientInput INSTANCE = new ClientInput();

    private final Map<String, KeyMapping> keybindings = new HashMap<>();
    private final Map<String, Integer> abilityKeybinds = new HashMap<>();
    private final Map<String, Boolean> wasAbilityDown = new HashMap<>();

    private boolean mouseLeft;
    private boolean mouseRight;
    private boolean mouseMiddle;
    private boolean wasLeft;
    private boolean wasRight;
    private boolean wasMiddle;
    private boolean queuedLeftPress;
    private boolean queuedRightPress;
    private boolean queuedMiddlePress;
    private boolean queuedLeftRelease;
    private boolean queuedRightRelease;
    private boolean queuedMiddleRelease;
    private boolean leftPressedThisTick;
    private boolean rightPressedThisTick;
    private boolean middlePressedThisTick;
    private boolean leftReleasedThisTick;
    private boolean rightReleasedThisTick;
    private boolean middleReleasedThisTick;
    private boolean wasJump;
    private static final long CYCLE_DEBOUNCE_MS = 150L;

    private boolean wasShift;
    private boolean registered;
    private long lastCycleTimeMs;
    private final boolean[] wasCtrlDigitDown = new boolean[6];

    private ClientInput() {
        createKeyMapping("Bend", GLFW.GLFW_KEY_LEFT_ALT, "main");
        createKeyMapping("BendingCycleLeft", GLFW.GLFW_KEY_Z, "main");
        createKeyMapping("BendingCycleRight", GLFW.GLFW_KEY_V, "main");
        createKeyMapping("Skills", GLFW.GLFW_KEY_K, "main");
        createKeyMapping("Switch", GLFW.GLFW_KEY_R, "main");
        createKeyMapping("TransferBison", GLFW.GLFW_KEY_O, "main");
        createKeyMapping("AvatarState", GLFW.GLFW_KEY_X, "main");
        createKeyMapping("QuickSlot1", GLFW.GLFW_KEY_UNKNOWN, "main");
        createKeyMapping("QuickSlot2", GLFW.GLFW_KEY_UNKNOWN, "main");
        createKeyMapping("QuickSlot3", GLFW.GLFW_KEY_UNKNOWN, "main");
        createKeyMapping("QuickSlot4", GLFW.GLFW_KEY_UNKNOWN, "main");
        createKeyMapping("QuickSlot5", GLFW.GLFW_KEY_UNKNOWN, "main");
        createKeyMapping("QuickSlot6", GLFW.GLFW_KEY_UNKNOWN, "main");
    }

    public static ClientInput getInstance() {
        return INSTANCE;
    }

    private KeyMapping createKeyMapping(String name, int glfwKey, String category) {
        KeyMapping mapping = new KeyMapping(
                "avatar." + name,
                InputConstants.Type.KEYSYM,
                glfwKey,
                "avatar.category." + category
        );
        this.keybindings.put(name, mapping);
        return mapping;
    }

    public void registerKeyMappings(RegisterKeyMappingsEvent event) {
        if (this.registered) {
            return;
        }
        this.registered = true;
        AvatarControl.initControls();
        for (KeyMapping mapping : this.keybindings.values()) {
            event.register(mapping);
        }
    }

    @Nullable
    public KeybindingWrapper createKeybindWrapper(String fullControlName) {
        String keyName = fullControlName.startsWith("avatar.")
                ? fullControlName.substring("avatar.".length())
                : fullControlName;
        KeyMapping mapping = this.keybindings.get(keyName);
        return mapping != null ? new ClientKeybindWrapper(mapping) : null;
    }

    public void setAbilityKeybind(Ability ability, int keyCode) {
        if (keyCode == InputConstants.UNKNOWN.getValue() || keyCode == 0) {
            this.abilityKeybinds.remove(ability.getName());
        } else {
            this.abilityKeybinds.put(ability.getName(), keyCode);
        }
    }

    public int getAbilityKeybind(Ability ability) {
        return this.abilityKeybinds.getOrDefault(ability.getName(), -1);
    }

    public String getAbilityKeybindDisplayName(Ability ability) {
        int key = getAbilityKeybind(ability);
        if (key < 0) {
            return "";
        }
        return InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
    }

    private boolean isAbilityKeyDown(Minecraft mc, Ability ability) {
        Integer key = this.abilityKeybinds.get(ability.getName());
        if (key == null || key < 0) {
            return false;
        }
        long window = mc.getWindow().getWindow();
        return InputConstants.isKeyDown(window, key);
    }

    @Override
    public boolean isControlPressed(AvatarControl control) {
        Minecraft mc = Minecraft.getInstance();
        if (control == AvatarControl.CONTROL_LEFT_CLICK || control == AvatarControl.CONTROL_LEFT_CLICK_DOWN) {
            return this.leftPressedThisTick;
        }
        if (control == AvatarControl.CONTROL_RIGHT_CLICK || control == AvatarControl.CONTROL_RIGHT_CLICK_DOWN) {
            return this.rightPressedThisTick;
        }
        if (control == AvatarControl.CONTROL_MIDDLE_CLICK || control == AvatarControl.CONTROL_MIDDLE_CLICK_DOWN) {
            return this.middlePressedThisTick;
        }
        if (control == AvatarControl.CONTROL_LEFT_CLICK_UP) return this.leftReleasedThisTick;
        if (control == AvatarControl.CONTROL_RIGHT_CLICK_UP) return this.rightReleasedThisTick;
        if (control == AvatarControl.CONTROL_MIDDLE_CLICK_UP) return this.middleReleasedThisTick;
        if (control == AvatarControl.CONTROL_SHIFT) return mc.options.keyShift.isDown() && !this.wasShift;
        if (control == AvatarControl.CONTROL_JUMP) return mc.options.keyJump.isDown() && !this.wasJump;
        AvatarLog.warn("ClientInput - Unknown control: " + control);
        return false;
    }

    @Override
    public boolean isControlDown(AvatarControl control) {
        Minecraft mc = Minecraft.getInstance();
        if (control == AvatarControl.CONTROL_LEFT_CLICK || control == AvatarControl.CONTROL_LEFT_CLICK_DOWN) return this.mouseLeft;
        if (control == AvatarControl.CONTROL_RIGHT_CLICK || control == AvatarControl.CONTROL_RIGHT_CLICK_DOWN) return this.mouseRight;
        if (control == AvatarControl.CONTROL_MIDDLE_CLICK || control == AvatarControl.CONTROL_MIDDLE_CLICK_DOWN) return this.mouseMiddle;
        if (control == AvatarControl.CONTROL_LEFT_CLICK_UP) return !this.mouseLeft;
        if (control == AvatarControl.CONTROL_RIGHT_CLICK_UP) return !this.mouseRight;
        if (control == AvatarControl.CONTROL_MIDDLE_CLICK_UP) return !this.mouseMiddle;
        if (control == AvatarControl.CONTROL_SHIFT) return mc.options.keyShift.isDown();
        if (control == AvatarControl.CONTROL_JUMP) return mc.options.keyJump.isDown();
        return false;
    }

    @Override
    public int getKeyCode(AvatarControl control) {
        String keyName = control.getName().startsWith("avatar.")
                ? control.getName().substring("avatar.".length())
                : control.getName();
        KeyMapping mapping = this.keybindings.get(keyName);
        return mapping == null ? -1 : mapping.getKey().getValue();
    }

    @Override
    @Nullable
    public String getDisplayName(AvatarControl control) {
        if (control.isKeybinding()) {
            KeybindingWrapper wrapper = control.getKeybinding();
            return wrapper != null ? wrapper.getDisplayName() : null;
        }
        return control.getName();
    }

    @Override
    public List<AvatarControl> getAllPressed() {
        List<AvatarControl> list = new ArrayList<>();
        for (AvatarControl control : AvatarControl.ALL_CONTROLS) {
            if (!control.isKeybinding() && control.isPressed()) {
                list.add(control);
            }
        }
        return list;
    }

    public void onMouseButton(InputEvent.MouseButton.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isWindowActive() || mc.screen != null || AvatarUiRenderer.hasBendingGui()) {
            return;
        }
        int action = event.getAction();
        if (action != GLFW.GLFW_PRESS && action != GLFW.GLFW_RELEASE) {
            return;
        }
        int button = event.getButton();
        boolean press = (action == GLFW.GLFW_PRESS);
        if (matchesMouseBinding(mc.options.keyAttack, button)) {
            if (press) {
                this.queuedLeftPress = true;
            } else {
                this.queuedLeftRelease = true;
            }
        }
        if (matchesMouseBinding(mc.options.keyUse, button)) {
            if (press) {
                this.queuedRightPress = true;
            } else {
                this.queuedRightRelease = true;
            }
        }
        if (matchesMouseBinding(mc.options.keyPickItem, button)) {
            if (press) {
                this.queuedMiddlePress = true;
            } else {
                this.queuedMiddleRelease = true;
            }
        }
    }

    private static boolean matchesMouseBinding(KeyMapping mapping, int button) {
        InputConstants.Key key = mapping.getKey();
        return key.getType() == InputConstants.Type.MOUSE && key.getValue() == button;
    }

    public void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        AvatarControl.initControls();
        AvatarUiRenderer.tick();

        this.wasLeft = this.mouseLeft;
        this.wasRight = this.mouseRight;
        this.wasMiddle = this.mouseMiddle;

        boolean activeGameplay = mc.isWindowActive() && mc.screen == null && !AvatarUiRenderer.hasBendingGui();
        if (activeGameplay) {
            this.mouseLeft = mc.options.keyAttack.isDown();
            this.mouseRight = mc.options.keyUse.isDown();
            this.mouseMiddle = mc.options.keyPickItem.isDown();
            this.leftPressedThisTick = (this.mouseLeft && !this.wasLeft) || this.queuedLeftPress;
            this.rightPressedThisTick = (this.mouseRight && !this.wasRight) || this.queuedRightPress;
            this.middlePressedThisTick = (this.mouseMiddle && !this.wasMiddle) || this.queuedMiddlePress;
            this.leftReleasedThisTick = (!this.mouseLeft && this.wasLeft) || this.queuedLeftRelease;
            this.rightReleasedThisTick = (!this.mouseRight && this.wasRight) || this.queuedRightRelease;
            this.middleReleasedThisTick = (!this.mouseMiddle && this.wasMiddle) || this.queuedMiddleRelease;
        } else {
            this.mouseLeft = false;
            this.mouseRight = false;
            this.mouseMiddle = false;
            this.leftPressedThisTick = false;
            this.rightPressedThisTick = false;
            this.middlePressedThisTick = false;
            this.leftReleasedThisTick = false;
            this.rightReleasedThisTick = false;
            this.middleReleasedThisTick = false;
        }
        this.queuedLeftPress = false;
        this.queuedRightPress = false;
        this.queuedMiddlePress = false;
        this.queuedLeftRelease = false;
        this.queuedRightRelease = false;
        this.queuedMiddleRelease = false;

        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            this.wasJump = false;
            this.wasShift = false;
            return;
        }

        // Handle keybind actions when no GUI screen is open
        if (mc.screen == null) {
            handleKeybindActions(mc, player);
        }

        BendingData data = BendingData.get(player);
        if (data != null && mc.isWindowActive() && mc.screen == null && !AvatarUiRenderer.hasBendingGui()) {
            // Wall jump trigger on rising edge of jump key
            boolean jumpDown = mc.options.keyJump.isDown();
            if (jumpDown && !this.wasJump && !player.onGround()) {
                Bender bender = Bender.get(player);
                if (bender != null) {
                    WallJumpManager wjm = bender.getWallJumpManager();
                    if (wjm.canWallJump()) {
                        AvatarNetwork.sendToServer(new PacketSWallJump());
                    }
                }
            }

            // Active status controls
            Collection<AvatarControl> pressed = getAllPressed();
            if (!pressed.isEmpty() && !data.getAllStatusControls().isEmpty()) {
                for (StatusControl sc : new ArrayList<>(data.getAllStatusControls())) {
                    AvatarControl targetControl = AvatarControl.fromName(sc.getSubscribedControl());
                    if (targetControl != null && pressed.contains(targetControl)) {
                        RaytraceResult raytrace = Raytrace.getTargetBlock(player, sc.getRaytrace());
                        AvatarNetwork.sendToServer(new PacketSUseStatusControl(sc, raytrace));
                    }
                }
            }

            // Custom direct ability hotkeys
            boolean switchPath = AvatarControl.KEY_SWITCH.isDown();
            for (Ability ability : Abilities.all()) {
                boolean down = isAbilityKeyDown(mc, ability);
                boolean prev = this.wasAbilityDown.getOrDefault(ability.getName(), false);
                if (down && !prev) {
                    if ((data.hasBendingId(ability.getBendingId()) && player.isCreative())
                            || data.canUse(ability.getBendingId(), ability.getName())) {
                        RaytraceResult raytrace = Raytrace.getTargetBlock(player, ability.getRaytrace());
                        BendingAnimationHandler.getInstance().triggerAbilityAnim(ability.getName());
                        AvatarNetwork.sendToServer(new PacketSUseAbility(ability.getName(), raytrace, switchPath, player.getUUID()));
                    }
                }
                this.wasAbilityDown.put(ability.getName(), down);
            }
        }

        this.wasJump = mc.options.keyJump.isDown();
        this.wasShift = mc.options.keyShift.isDown();
    }

    private void handleKeybindActions(Minecraft mc, LocalPlayer player) {
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }

        if (AvatarControl.KEY_USE_BENDING.isPressed() && !AvatarUiRenderer.hasBendingGui()) {
            if (data.getActiveBendingId() != null) {
                AvatarNetwork.sendToServer(new PacketSUseBending());
                AvatarUiRenderer.openBendingGui(data.getActiveBendingId());
            } else if (ConfigClient.INSTANCE.displayGetBendingMessage.get()) {
                player.displayClientMessage(Component.translatable("avatar.dontHaveBending", player.getName().getString()), false);
            }
        }

        boolean cycleLeft = consumeAllClicks(AvatarControl.KEY_BENDING_CYCLE_LEFT);
        boolean cycleRight = consumeAllClicks(AvatarControl.KEY_BENDING_CYCLE_RIGHT);
        if (!AvatarUiRenderer.hasBendingGui() && (cycleLeft ^ cycleRight)) {
            long now = System.currentTimeMillis();
            if (now - this.lastCycleTimeMs >= CYCLE_DEBOUNCE_MS) {
                this.lastCycleTimeMs = now;
                AvatarNetwork.sendToServer(new PacketSCycleBending(cycleRight));
            }
        }

        if (AvatarControl.KEY_SKILLS.isPressed()) {
            BendingStyle active = BendingStyles.get(data.getActiveBendingId());
            if (active == null) {
                AvatarNetwork.sendToServer(new PacketSOpenUnlockGui());
            } else {
                AvatarNetwork.sendToServer(new PacketSSkillsMenu(active.getId()));
            }
        }

        if (AvatarControl.KEY_TRANSFER_BISON.isPressed()) {
            AvatarNetwork.sendToServer(new PacketSConfirmTransfer());
        }
        if (AvatarControl.KEY_AVATAR_STATE.isPressed()) {
            AvatarNetwork.sendToServer(PacketSToggleAvatarState.INSTANCE);
        }

        // Quick-toggle sub-element within active base element family on R (outside radial menu)
        if (!AvatarUiRenderer.hasBendingGui() && consumeAllClicks(AvatarControl.KEY_SWITCH)) {
            long now = System.currentTimeMillis();
            if (now - this.lastCycleTimeMs >= CYCLE_DEBOUNCE_MS) {
                this.lastCycleTimeMs = now;
                cycleSubElementFamily(data, player);
            }
        }

        // Quick-access element slots: dedicated keybinds OR Ctrl + 1..6 (when no radial menu is open)
        if (!AvatarUiRenderer.hasBendingGui()) {
            handleQuickElementSlots(mc, data, player);
        }
    }

    private void handleQuickElementSlots(Minecraft mc, BendingData data, LocalPlayer player) {
        long window = mc.getWindow().getWindow();
        boolean ctrlDown = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_CONTROL)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_CONTROL);
        UUID[] slotTargets = {
                BendingStyleIds.AIR,
                BendingStyleIds.WATER,
                BendingStyleIds.EARTH,
                BendingStyleIds.FIRE,
                BendingStyleIds.ENERGY,
                null // Slot 6 = cycle sub-element of active element
        };
        for (int i = 0; i < 6; i++) {
            KeyMapping km = this.keybindings.get("QuickSlot" + (i + 1));
            boolean triggered = false;
            if (km != null) {
                while (km.consumeClick()) {
                    triggered = true;
                }
            }
            boolean digitDown = ctrlDown && InputConstants.isKeyDown(window, GLFW.GLFW_KEY_1 + i);
            if (digitDown && !this.wasCtrlDigitDown[i]) {
                triggered = true;
            }
            this.wasCtrlDigitDown[i] = digitDown;

            if (triggered) {
                long now = System.currentTimeMillis();
                if (now - this.lastCycleTimeMs < CYCLE_DEBOUNCE_MS) {
                    continue;
                }
                this.lastCycleTimeMs = now;
                UUID target = slotTargets[i];
                if (target == null) {
                    cycleSubElementFamily(data, player);
                } else if (data.hasBendingId(target)) {
                    data.setActiveBendingId(target);
                    AvatarNetwork.sendToServer(new PacketSSetActiveBending(target));
                }
            }
        }
    }

    public static void cycleSubElementFamily(BendingData data, LocalPlayer player) {
        UUID activeId = data.getActiveBendingId();
        BendingStyle active = BendingStyles.get(activeId);
        if (active == null) {
            return;
        }
        UUID parentId = active.getParentBendingId() != null ? active.getParentBendingId() : active.getId();
        List<BendingStyle> family = new ArrayList<>();
        for (UUID id : data.getAllBendingIds()) {
            BendingStyle s = BendingStyles.get(id);
            if (s != null && (parentId.equals(s.getId()) || parentId.equals(s.getParentBendingId()))) {
                family.add(s);
            }
        }
        family.sort(Comparator.comparing((BendingStyle s) -> s.getParentBendingId() != null ? 1 : 0)
                .thenComparing(BendingStyle::getName));
        if (family.size() <= 1) {
            return;
        }
        int idx = family.indexOf(active);
        int nextIdx = (idx + 1) % family.size();
        UUID nextId = family.get(nextIdx).getId();
        data.setActiveBendingId(nextId);
        AvatarNetwork.sendToServer(new PacketSSetActiveBending(nextId));
    }

    /**
     * Drains all queued clicks on the underlying KeyMapping so a single press or key-repeat
     * burst never fires across multiple ticks.
     */
    private boolean consumeAllClicks(AvatarControl control) {
        if (control == null) {
            return false;
        }
        KeybindingWrapper wrapper = control.getKeybinding();
        if (wrapper instanceof ClientKeybindWrapper clientWrapper && clientWrapper.getKeyMapping() != null) {
            KeyMapping mapping = clientWrapper.getKeyMapping();
            boolean clicked = false;
            while (mapping.consumeClick()) {
                clicked = true;
            }
            return clicked;
        }
        return control.isPressed();
    }
}
