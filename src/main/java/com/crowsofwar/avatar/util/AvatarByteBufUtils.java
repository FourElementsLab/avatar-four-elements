package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class AvatarByteBufUtils {
    private static final UUID ZERO_UUID = new UUID(0L, 0L);

    public static final StreamCodec<ByteBuf, Vec3> VEC3_CODEC = new StreamCodec<>() {
        @Override
        public Vec3 decode(ByteBuf buf) {
            return readVec3(buf);
        }

        @Override
        public void encode(ByteBuf buf, Vec3 vec) {
            writeVec3(buf, vec);
        }
    };

    public static final StreamCodec<ByteBuf, UUID> UUID_CODEC = UUIDUtil.STREAM_CODEC;

    public static final StreamCodec<ByteBuf, String> ABILITY_NAME_CODEC = ByteBufCodecs.STRING_UTF8;

    public static final StreamCodec<ByteBuf, Integer> STATUS_CONTROL_ID_CODEC = ByteBufCodecs.VAR_INT;

    public static final StreamCodec<FriendlyByteBuf, StatusControl> STATUS_CONTROL_CODEC = new StreamCodec<>() {
        @Override
        public StatusControl decode(FriendlyByteBuf buf) {
            return readStatusControl(buf);
        }

        @Override
        public void encode(FriendlyByteBuf buf, StatusControl control) {
            writeStatusControl(buf, control);
        }
    };

    public static final StreamCodec<FriendlyByteBuf, RaytraceResult> RAYTRACE_CODEC = new StreamCodec<>() {
        @Override
        public RaytraceResult decode(FriendlyByteBuf buf) {
            return readRaytrace(buf);
        }

        @Override
        public void encode(FriendlyByteBuf buf, RaytraceResult result) {
            writeRaytrace(buf, result);
        }
    };

    private AvatarByteBufUtils() {
    }

    public static void writeVec3(ByteBuf buf, Vec3 vec) {
        buf.writeDouble(vec.x);
        buf.writeDouble(vec.y);
        buf.writeDouble(vec.z);
    }

    public static Vec3 readVec3(ByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void writeNullableUuid(FriendlyByteBuf buf, @Nullable UUID uuid) {
        buf.writeUUID(uuid == null ? ZERO_UUID : uuid);
    }

    @Nullable
    public static UUID readNullableUuid(FriendlyByteBuf buf) {
        UUID uuid = buf.readUUID();
        return ZERO_UUID.equals(uuid) ? null : uuid;
    }

    public static void writeStatusControl(FriendlyByteBuf buf, @Nullable StatusControl control) {
        buf.writeVarInt(control == null ? -1 : control.id());
    }

    @Nullable
    public static StatusControl readStatusControl(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        return id < 0 ? null : StatusControlController.lookup(id);
    }

    public static void writeRaytrace(FriendlyByteBuf buf, @Nullable RaytraceResult result) {
        boolean hit = result != null && result.hitSomething();
        buf.writeBoolean(hit);
        if (hit) {
            buf.writeBlockPos(result.getPos());
            Direction side = result.getSide();
            buf.writeBoolean(side != null);
            if (side != null) {
                buf.writeEnum(side);
            }
            Vec3 precise = result.getPosPrecise();
            buf.writeBoolean(precise != null);
            if (precise != null) {
                writeVec3(buf, precise);
            }
        }
    }

    public static RaytraceResult readRaytrace(FriendlyByteBuf buf) {
        if (!buf.readBoolean()) {
            return RaytraceResult.EMPTY;
        }
        BlockPos pos = buf.readBlockPos();
        Direction side = buf.readBoolean() ? buf.readEnum(Direction.class) : null;
        Vec3 precise = buf.readBoolean() ? readVec3(buf) : null;
        return new RaytraceResult(pos, side, precise);
    }

    public static <T> List<T> readList(FriendlyByteBuf buf, Function<FriendlyByteBuf, T> reader) {
        int size = buf.readVarInt();
        List<T> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(reader.apply(buf));
        }
        return list;
    }

    public static <T> void writeList(FriendlyByteBuf buf, List<T> list, BiConsumer<FriendlyByteBuf, T> writer) {
        buf.writeVarInt(list.size());
        for (T item : list) {
            writer.accept(buf, item);
        }
    }

    public static <K, V> Map<K, V> readMap(
            FriendlyByteBuf buf,
            Function<FriendlyByteBuf, K> keyReader,
            Function<FriendlyByteBuf, V> valueReader
    ) {
        int size = buf.readVarInt();
        Map<K, V> map = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            K key = keyReader.apply(buf);
            V val = valueReader.apply(buf);
            map.put(key, val);
        }
        return map;
    }

    public static <K, V> void writeMap(
            FriendlyByteBuf buf,
            Map<K, V> map,
            BiConsumer<FriendlyByteBuf, K> keyWriter,
            BiConsumer<FriendlyByteBuf, V> valueWriter
    ) {
        buf.writeVarInt(map.size());
        for (Map.Entry<K, V> entry : map.entrySet()) {
            keyWriter.accept(buf, entry.getKey());
            valueWriter.accept(buf, entry.getValue());
        }
    }

    public static <E extends Enum<E>> void writeEnumSet(FriendlyByteBuf buf, EnumSet<E> set) {
        buf.writeVarInt(set.size());
        for (E element : set) {
            buf.writeEnum(element);
        }
    }

    public static <E extends Enum<E>> EnumSet<E> readEnumSet(FriendlyByteBuf buf, Class<E> enumClass) {
        int size = buf.readVarInt();
        EnumSet<E> set = EnumSet.noneOf(enumClass);
        for (int i = 0; i < size; i++) {
            set.add(buf.readEnum(enumClass));
        }
        return set;
    }
}
