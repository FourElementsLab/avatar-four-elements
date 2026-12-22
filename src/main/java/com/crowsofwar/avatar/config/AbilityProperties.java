package com.crowsofwar.avatar.config;

import com.crowsofwar.avatar.util.data.AbilityData;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class AbilityProperties {
    private static final String[] LEVEL_KEYS = {"level1", "level2", "level3", "level4_1", "level4_2"};

    private final String abilityName;
    private final JsonObject rawJson;
    private final Map<String, Float> globalNumbers;
    private final Map<String, Float[]> levelNumbers;
    private final Map<String, Boolean[]> levelBooleans;

    public AbilityProperties(String abilityName, JsonObject json) {
        this.abilityName = abilityName;
        this.rawJson = json.deepCopy();
        this.globalNumbers = new HashMap<>();
        this.levelNumbers = new HashMap<>();
        this.levelBooleans = new HashMap<>();
        this.parse(json);
    }

    private void parse(JsonObject root) {
        JsonObject customProps = root.has("custom_properties") && root.get("custom_properties").isJsonObject()
                ? root.getAsJsonObject("custom_properties")
                : root;

        for (Map.Entry<String, JsonElement> entry : customProps.entrySet()) {
            if (entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isNumber()) {
                this.globalNumbers.put(entry.getKey(), entry.getValue().getAsFloat());
            }
        }

        for (int levelIndex = 0; levelIndex < LEVEL_KEYS.length; levelIndex++) {
            String levelKey = LEVEL_KEYS[levelIndex];
            if (!customProps.has(levelKey) || !customProps.get(levelKey).isJsonObject()) {
                continue;
            }
            JsonObject levelObj = customProps.getAsJsonObject(levelKey);
            for (Map.Entry<String, JsonElement> entry : levelObj.entrySet()) {
                if (!entry.getValue().isJsonPrimitive()) {
                    continue;
                }
                JsonPrimitive primitive = entry.getValue().getAsJsonPrimitive();
                if (primitive.isBoolean()) {
                    Boolean[] values = this.levelBooleans.computeIfAbsent(entry.getKey(), k -> new Boolean[5]);
                    values[levelIndex] = primitive.getAsBoolean();
                } else if (primitive.isNumber()) {
                    Float[] values = this.levelNumbers.computeIfAbsent(entry.getKey(), k -> new Float[5]);
                    values[levelIndex] = primitive.getAsFloat();
                }
            }
        }

        // Fill inherited values across levels (level4_1 and level4_2 inherit from level3)
        for (Float[] values : this.levelNumbers.values()) {
            fillInheritance(values);
        }
        for (Boolean[] values : this.levelBooleans.values()) {
            fillInheritance(values);
        }
    }

    private static <T> void fillInheritance(T[] values) {
        for (int i = 1; i <= 2; i++) {
            if (values[i] == null) {
                values[i] = values[i - 1];
            }
        }
        if (values[3] == null) {
            values[3] = values[2];
        }
        if (values[4] == null) {
            values[4] = values[2];
        }
    }

    public static int resolveLevelIndex(AbilityData data) {
        if (data == null) {
            return 0;
        }
        int level = Math.max(0, data.getLevel());
        if (level < 3) {
            return level;
        }
        return data.getDynamicPath() == AbilityData.AbilityTreePath.SECOND ? 4 : 3;
    }

    public String getAbilityName() {
        return this.abilityName;
    }

    public JsonObject getRawJson() {
        return this.rawJson;
    }

    public float getProperty(String key, AbilityData data, float defaultValue) {
        if (this.globalNumbers.containsKey(key)) {
            return this.globalNumbers.get(key);
        }
        Float[] values = this.levelNumbers.get(key);
        if (values == null) {
            return defaultValue;
        }
        Float val = values[resolveLevelIndex(data)];
        return val != null ? val : defaultValue;
    }

    public float getProperty(String key, AbilityData data) {
        return this.getProperty(key, data, 0.0F);
    }

    public int getIntProperty(String key, AbilityData data, int defaultValue) {
        return Math.round(this.getProperty(key, data, defaultValue));
    }

    public boolean getBooleanProperty(String key, AbilityData data, boolean defaultValue) {
        Boolean[] values = this.levelBooleans.get(key);
        if (values == null) {
            return defaultValue;
        }
        Boolean val = values[resolveLevelIndex(data)];
        return val != null ? val : defaultValue;
    }

    public boolean getBooleanProperty(String key, AbilityData data) {
        return this.getBooleanProperty(key, data, false);
    }

    public Map<String, Float> getGlobalNumbers() {
        return Collections.unmodifiableMap(this.globalNumbers);
    }
}
