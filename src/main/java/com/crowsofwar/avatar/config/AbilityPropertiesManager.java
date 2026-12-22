package com.crowsofwar.avatar.config;

import com.crowsofwar.avatar.AvatarLog;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

public class AbilityPropertiesManager extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    public static final AbilityPropertiesManager INSTANCE = new AbilityPropertiesManager();

    private Map<String, AbilityProperties> propertiesByName = new HashMap<>();

    private AbilityPropertiesManager() {
        super(GSON, "abilities");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<String, AbilityProperties> loaded = new HashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : objects.entrySet()) {
            ResourceLocation id = entry.getKey();
            JsonElement element = entry.getValue();
            if (!element.isJsonObject()) {
                AvatarLog.warn(AvatarLog.WarningType.CONFIGURATION, "Skipping non-object ability JSON: " + id);
                continue;
            }
            String abilityName = id.getPath();
            loaded.put(abilityName, new AbilityProperties(abilityName, element.getAsJsonObject()));
        }
        this.propertiesByName = loaded;
        AvatarLog.info("Loaded " + loaded.size() + " ability property definitions from data/*/abilities/");
    }

    @Nullable
    public AbilityProperties get(String abilityName) {
        return this.propertiesByName.get(abilityName);
    }

    public Map<String, AbilityProperties> all() {
        return Collections.unmodifiableMap(this.propertiesByName);
    }

    public Set<String> getLoadedAbilityNames() {
        return Collections.unmodifiableSet(this.propertiesByName.keySet());
    }

    public Map<String, String> toSyncMap() {
        Map<String, String> map = new HashMap<>(this.propertiesByName.size());
        for (Map.Entry<String, AbilityProperties> entry : this.propertiesByName.entrySet()) {
            map.put(entry.getKey(), GSON.toJson(entry.getValue().getRawJson()));
        }
        return map;
    }

    public void applySynced(Map<String, String> serialized) {
        Map<String, AbilityProperties> loaded = new HashMap<>(serialized.size());
        for (Map.Entry<String, String> entry : serialized.entrySet()) {
            JsonElement parsed = JsonParser.parseString(entry.getValue());
            if (parsed.isJsonObject()) {
                loaded.put(entry.getKey(), new AbilityProperties(entry.getKey(), (JsonObject) parsed));
            }
        }
        this.propertiesByName = loaded;
    }
}
