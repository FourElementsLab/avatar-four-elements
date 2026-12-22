package com.crowsofwar.avatar.util.data;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BenderInfoPlayer extends BenderInfo {
    private final UUID playerId;

    public BenderInfoPlayer(@NotNull UUID playerId) {
        this.playerId = Objects.requireNonNull(playerId);
    }

    @Override
    public boolean isPlayer() {
        return true;
    }

    @NotNull
    @Override
    public UUID getId() {
        return this.playerId;
    }

    @Nullable
    @Override
    public Bender find(Level level) {
        Player player = level.getPlayerByUUID(this.playerId);
        return Bender.get(player);
    }
}
