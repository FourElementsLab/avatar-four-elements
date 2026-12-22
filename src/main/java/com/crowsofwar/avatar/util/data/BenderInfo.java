package com.crowsofwar.avatar.util.data;

import com.crowsofwar.avatar.util.data.ctx.NoBenderInfo;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public abstract class BenderInfo {
    public static BenderInfo readFromNbt(CompoundTag nbt) {
        String type = nbt.getString("Type");
        if (!nbt.hasUUID("Id")) {
            return new NoBenderInfo();
        }
        UUID id = nbt.getUUID("Id");
        if ("Player".equals(type)) {
            return new BenderInfoPlayer(id);
        }
        if ("Entity".equals(type)) {
            return new BenderInfoEntity(id);
        }
        return new NoBenderInfo();
    }

    public static BenderInfo readFromBytes(FriendlyByteBuf buf) {
        String type = buf.readUtf();
        if ("None".equals(type)) {
            return new NoBenderInfo();
        }
        UUID id = buf.readUUID();
        if ("Player".equals(type)) {
            return new BenderInfoPlayer(id);
        }
        if ("Entity".equals(type)) {
            return new BenderInfoEntity(id);
        }
        return new NoBenderInfo();
    }

    public static BenderInfo get(boolean player, @Nullable UUID id) {
        if (id == null) {
            return new NoBenderInfo();
        }
        return player ? new BenderInfoPlayer(id) : new BenderInfoEntity(id);
    }

    public static BenderInfo get(@Nullable LivingEntity entity) {
        if (entity == null) {
            return new NoBenderInfo();
        }
        return entity instanceof Player
                ? new BenderInfoPlayer(entity.getUUID())
                : new BenderInfoEntity(entity.getUUID());
    }

    public abstract boolean isPlayer();

    @Nullable
    public abstract UUID getId();

    @Nullable
    public abstract Bender find(Level level);

    private String getType() {
        if (this instanceof BenderInfoPlayer) {
            return "Player";
        }
        if (this instanceof BenderInfoEntity) {
            return "Entity";
        }
        return "None";
    }

    public void writeToNbt(CompoundTag nbt) {
        nbt.putString("Type", this.getType());
        if (this.getId() != null) {
            nbt.putUUID("Id", this.getId());
        }
    }

    public void writeToBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.getType());
        if (this.getId() != null) {
            buf.writeUUID(this.getId());
        }
    }
}
