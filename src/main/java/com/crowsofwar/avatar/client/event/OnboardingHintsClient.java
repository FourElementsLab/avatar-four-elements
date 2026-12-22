package com.crowsofwar.avatar.client.event;

import com.crowsofwar.avatar.client.controls.AvatarControl;
import com.crowsofwar.avatar.client.controls.KeybindingWrapper;
import com.crowsofwar.avatar.client.gui.skills.SkillsGui;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.MiscData;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Displays brief, non-intrusive, one-time onboarding hints on the action bar during a player's
 * first few minutes after awakening their first bending element.
 * Seen flags are persisted per player UUID under config/avatarmod_onboarding.properties so hints
 * never repeat after relogging, dying, or restarting the client.
 */
public class OnboardingHintsClient {
    public static final OnboardingHintsClient INSTANCE = new OnboardingHintsClient();

    private static final int HINT_SKILLS = 1;
    private static final int HINT_USE_BENDING = 2;
    private static final int HINT_CHI = 4;

    private static final int COOLDOWN_BETWEEN_HINTS_TICKS = 110; // ~5.5 seconds

    private final Properties persistedFlags = new Properties();
    private boolean loadedFromDisk = false;
    private UUID lastPlayerUuid = null;
    private int localFlags = 0;
    private int hintCooldown = 0;
    private boolean sawSkillsGui = false;

    private OnboardingHintsClient() {
    }

    public void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            this.lastPlayerUuid = null;
            this.localFlags = 0;
            this.hintCooldown = 0;
            this.sawSkillsGui = false;
            return;
        }

        UUID uuid = player.getUUID();
        if (!uuid.equals(this.lastPlayerUuid)) {
            this.lastPlayerUuid = uuid;
            this.localFlags = loadFlagsForPlayer(mc, uuid);
            this.hintCooldown = 20;
            this.sawSkillsGui = false;
        }

        if (mc.screen instanceof SkillsGui) {
            this.sawSkillsGui = true;
        }

        if (this.hintCooldown > 0) {
            this.hintCooldown--;
            return;
        }

        BendingData data = BendingData.get(player);
        if (data == null || data.getAllBendingIds().isEmpty()) {
            return;
        }

        boolean awakened = data.getMiscData().hasOnboardingFlag(MiscData.ONBOARDING_AWAKENED)
                || !data.getAllBendingIds().isEmpty();
        if (!awakened) {
            return;
        }

        // Hint 1: Open Skills Menu with actual bound key
        if (!hasFlag(HINT_SKILLS) && mc.screen == null) {
            String skillsKey = getKeyDisplayName(AvatarControl.KEY_SKILLS, "K");
            player.displayClientMessage(Component.translatable("avatar.onboarding.hint.skills", skillsKey), true);
            markFlag(mc, uuid, HINT_SKILLS);
            this.hintCooldown = COOLDOWN_BETWEEN_HINTS_TICKS;
            return;
        }

        // Hint 2: Hold Bending Menu key to select/cast first ability
        if (hasFlag(HINT_SKILLS) && !hasFlag(HINT_USE_BENDING) && mc.screen == null && (this.sawSkillsGui || this.hintCooldown == 0)) {
            String bendKey = getKeyDisplayName(AvatarControl.KEY_USE_BENDING, "Left Alt");
            player.displayClientMessage(Component.translatable("avatar.onboarding.hint.use_bending", bendKey), true);
            markFlag(mc, uuid, HINT_USE_BENDING);
            this.hintCooldown = COOLDOWN_BETWEEN_HINTS_TICKS;
            return;
        }

        // Hint 3: Chi energy & regeneration when player first spends Chi
        if (!hasFlag(HINT_CHI) && mc.screen == null && data.chi() != null) {
            float maxChi = data.chi().getMaxChi();
            float available = data.chi().getAvailableChi();
            if (maxChi > 0.0F && available < maxChi * 0.95F) {
                player.displayClientMessage(Component.translatable("avatar.onboarding.hint.chi"), true);
                markFlag(mc, uuid, HINT_CHI);
                this.hintCooldown = COOLDOWN_BETWEEN_HINTS_TICKS;
            }
        }
    }

    private boolean hasFlag(int flag) {
        return (this.localFlags & flag) != 0;
    }

    private void markFlag(Minecraft mc, UUID uuid, int flag) {
        this.localFlags |= flag;
        this.persistedFlags.setProperty(uuid.toString(), Integer.toString(this.localFlags));
        saveToDisk(mc);
    }

    private int loadFlagsForPlayer(Minecraft mc, UUID uuid) {
        if (!this.loadedFromDisk) {
            this.loadedFromDisk = true;
            Path file = getStorageFile(mc);
            if (Files.isRegularFile(file)) {
                try (InputStream in = Files.newInputStream(file)) {
                    this.persistedFlags.load(in);
                } catch (IOException ignored) {
                }
            }
        }
        String raw = this.persistedFlags.getProperty(uuid.toString(), "0");
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private void saveToDisk(Minecraft mc) {
        Path file = getStorageFile(mc);
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                this.persistedFlags.store(out, "Avatar Mod one-time onboarding hint flags");
            }
        } catch (IOException ignored) {
        }
    }

    private static Path getStorageFile(Minecraft mc) {
        return mc.gameDirectory.toPath().resolve("config").resolve("avatarmod_onboarding.properties");
    }

    private static String getKeyDisplayName(AvatarControl control, String fallback) {
        if (control == null) {
            return fallback;
        }
        KeybindingWrapper wrapper = control.getKeybinding();
        if (wrapper != null) {
            String name = wrapper.getDisplayName();
            if (name != null && !name.isBlank()) {
                return name;
            }
        }
        return fallback;
    }
}
