package com.crowsofwar.avatar.bending.bending;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public class AbilityModifier {
    private static final UUID DEFAULT_ID = UUID.fromString("55c88686-6fc1-4cf5-8a31-887702fb2d5e");

    private final Map<String, Float> properties;
    private UUID id;

    public AbilityModifier() {
        this(new HashMap<>(), DEFAULT_ID);
    }

    public AbilityModifier(Map<String, ? extends Number> properties) {
        this(properties, DEFAULT_ID);
    }

    public AbilityModifier(UUID id) {
        this(new HashMap<>(), id);
    }

    public AbilityModifier(Map<String, ? extends Number> properties, UUID id) {
        this.properties = new HashMap<>();
        properties.forEach((k, v) -> this.properties.put(k, v.floatValue()));
        this.id = Objects.requireNonNull(id);
    }

    public static AbilityModifier fromBytes(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        Map<String, Float> map = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            String key = buf.readUtf();
            float value = buf.readFloat();
            map.put(key, value);
        }
        UUID id = buf.readUUID();
        return new AbilityModifier(map, id);
    }

    public static AbilityModifier fromNbt(CompoundTag nbt) {
        UUID id = nbt.hasUUID("ID") ? nbt.getUUID("ID") : DEFAULT_ID;
        CompoundTag propsTag = nbt.getCompound("Properties");
        Map<String, Float> map = new HashMap<>();
        for (String key : propsTag.getAllKeys()) {
            map.put(key, propsTag.getFloat(key));
        }
        return new AbilityModifier(map, id);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.properties.size());
        for (Map.Entry<String, Float> entry : this.properties.entrySet()) {
            buf.writeUtf(entry.getKey());
            buf.writeFloat(entry.getValue());
        }
        buf.writeUUID(this.id);
    }

    public CompoundTag toNbt() {
        CompoundTag nbt = new CompoundTag();
        nbt.putUUID("ID", this.id);
        CompoundTag propsTag = new CompoundTag();
        for (Map.Entry<String, Float> entry : this.properties.entrySet()) {
            propsTag.putFloat(entry.getKey(), entry.getValue());
        }
        nbt.put("Properties", propsTag);
        return nbt;
    }

    public void addProperties(Map<String, ? extends Number> properties) {
        properties.forEach((k, v) -> this.properties.put(k, v.floatValue()));
    }

    public void addProperty(String propertyName, Number propertyValue) {
        this.properties.put(propertyName, propertyValue.floatValue());
    }

    public void removeProperty(String property) {
        this.properties.remove(property);
    }

    public void clearProperties() {
        this.properties.clear();
    }

    public Number getProperty(String property) {
        return this.properties.getOrDefault(property, 1.0F);
    }

    public Map<String, Float> getProperties() {
        return Collections.unmodifiableMap(this.properties);
    }

    public UUID getId() {
        return this.id;
    }

    public void setId(UUID id) {
        this.id = Objects.requireNonNull(id);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AbilityModifier other)) {
            return false;
        }
        return Objects.equals(this.id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }
}
