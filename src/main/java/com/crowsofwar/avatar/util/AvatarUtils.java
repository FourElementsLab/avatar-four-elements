package com.crowsofwar.avatar.util;

import java.util.Random;
import net.minecraft.world.entity.Entity;

public final class AvatarUtils {
    private static final Random RANDOM = new Random();

    private AvatarUtils() {
    }

    public static int getRandomNumberInRange(int min, int max) {
        if (min >= max) {
            return min;
        }
        return RANDOM.nextInt((max - min) + 1) + min;
    }

    public static float getRandomFloatInRange(float min, float max) {
        if (min >= max) {
            return min;
        }
        return min + RANDOM.nextFloat() * (max - min);
    }

    public static void afterVelocityAdded(Entity entity) {
        entity.hurtMarked = true;
    }

    public static float normalizeAngle(float angle) {
        float wrapped = angle % 360.0F;
        if (wrapped >= 180.0F) {
            wrapped -= 360.0F;
        }
        if (wrapped < -180.0F) {
            wrapped += 360.0F;
        }
        return wrapped;
    }
}
