package com.crowsofwar.avatar.entity.data;

import com.crowsofwar.avatar.AvatarLog;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public abstract class Behavior<E extends Entity> {
    private static int nextId = 1;
    private static final Map<Integer, Supplier<? extends Behavior<?>>> ID_TO_SUPPLIER = new HashMap<>();
    private static final Map<Class<? extends Behavior<?>>, Integer> CLASS_TO_ID = new HashMap<>();

    public static void registerBehaviours() {
        FloatingBlockBehavior.register();
        WaterArcBehavior.register();
        WaterBubbleBehavior.register();
        WallBehavior.register();
        CloudburstBehavior.register();
        EarthspikesBehavior.register();
        FireballBehavior.register();
        LightningSpearBehavior.register();
        LightOrbBehavior.register();
        LightCylinderBehaviour.register();
        OffensiveBehaviour.register();
        ShockwaveBehaviour.register();
    }

    @SuppressWarnings("unchecked")
    protected static <B extends Behavior<?>> int registerBehavior(Class<B> behaviorClass, Supplier<B> factory) {
        Integer existing = CLASS_TO_ID.get(behaviorClass);
        if (existing != null) {
            return existing;
        }
        int id = nextId++;
        ID_TO_SUPPLIER.put(id, factory);
        CLASS_TO_ID.put((Class<? extends Behavior<?>>) behaviorClass, id);
        return id;
    }

    @Nullable
    public static Behavior<?> lookup(int id) {
        Supplier<? extends Behavior<?>> supplier = ID_TO_SUPPLIER.get(id);
        if (supplier == null) {
            AvatarLog.warn(AvatarLog.WarningType.INVALID_SAVE, "Unknown Behavior id: " + id);
            return null;
        }
        return supplier.get();
    }

    public int getId() {
        return CLASS_TO_ID.getOrDefault(this.getClass(), 0);
    }

    public abstract Behavior<E> onUpdate(E entity);

    public void renderUpdate(E entity) {
    }

    public abstract void fromBytes(FriendlyByteBuf buf);

    public abstract void toBytes(FriendlyByteBuf buf);

    public abstract void load(CompoundTag nbt);

    public abstract void save(CompoundTag nbt);
}
