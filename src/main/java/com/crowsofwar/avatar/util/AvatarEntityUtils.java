package com.crowsofwar.avatar.util;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class AvatarEntityUtils {
    private AvatarEntityUtils() {
    }

    @Nullable
    public static ServerPlayer getPlayerByUuid(MinecraftServer server, UUID uuid) {
        return server.getPlayerList().getPlayer(uuid);
    }

    @Nullable
    public static ServerPlayer getPlayerByName(MinecraftServer server, String name) {
        return server.getPlayerList().getPlayerByName(name);
    }

    @Nullable
    public static Player getPlayerInLevel(Level level, UUID uuid) {
        return level.getPlayerByUUID(uuid);
    }

    @Nullable
    public static Entity getEntityByUuid(Level level, UUID uuid) {
        if (level instanceof ServerLevel serverLevel) {
            return serverLevel.getEntity(uuid);
        }
        return level.getPlayerByUUID(uuid);
    }

    public static Vec3 getMiddleOfEntity(Entity entity) {
        return entity.position().add(0.0, entity.getBbHeight() * 0.5, 0.0);
    }

    public static List<Entity> getEntitiesInRadius(Level level, Vec3 center, double radius, Predicate<Entity> predicate) {
        AABB box = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius
        );
        double radiusSqr = radius * radius;
        return level.getEntities((Entity) null, box, e -> e.position().distanceToSqr(center) <= radiusSqr && predicate.test(e));
    }
}
