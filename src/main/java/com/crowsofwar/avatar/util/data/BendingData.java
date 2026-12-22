package com.crowsofwar.avatar.util.data;

import com.crowsofwar.avatar.bending.bending.AbilityModifier;
import com.crowsofwar.avatar.bending.bending.BattlePerformanceScore;
import com.crowsofwar.avatar.registry.AvatarAttachments;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BendingData implements INBTSerializable<CompoundTag> {
    private static final int CURRENT_SAVE_VERSION = 1;

    private final Consumer<DataCategory> saveCategory;
    private final Runnable saveAll;
    private final EnumSet<DataCategory> dirtyCategories;

    private final Set<UUID> bendings;
    private final Set<StatusControl> statusControls;
    private final Map<String, AbilityData> abilityData;
    private final Set<TickHandler> tickHandlers;
    private final Map<TickHandler, Integer> tickHandlerDuration;
    private final Map<UUID, PowerRatingManager> powerRatingManagers;

    private BattlePerformanceScore performance;
    @Nullable
    private UUID activeBending;
    private Chi chi;
    private MiscData miscData;
    @Nullable
    private Vision vision;
    private float powerLevel;

    public BendingData() {
        this(category -> {}, () -> {});
    }

    public BendingData(Consumer<DataCategory> saveCategory, Runnable saveAll) {
        this.saveCategory = saveCategory;
        this.saveAll = saveAll;
        this.dirtyCategories = EnumSet.noneOf(DataCategory.class);
        this.bendings = new HashSet<>();
        this.statusControls = new HashSet<>();
        this.abilityData = new HashMap<>();
        this.tickHandlers = new HashSet<>();
        this.tickHandlerDuration = new HashMap<>();
        this.powerRatingManagers = new HashMap<>();
        this.activeBending = null;
        this.chi = new Chi(this);
        this.miscData = new MiscData(() -> this.save(DataCategory.MISC_DATA));
        this.performance = new BattlePerformanceScore(this);
        this.powerLevel = 0.0F;
    }

    @Nullable
    public static BendingData getFromEntity(@Nullable LivingEntity entity) {
        if (entity == null || !Bender.isBenderSupported(entity)) {
            return null;
        }
        return get(entity);
    }

    @NotNull
    public static BendingData get(@NotNull LivingEntity entity) {
        return entity.getData(AvatarAttachments.BENDING_DATA);
    }

    public void copyPersistentFrom(BendingData source, HolderLookup.Provider registries) {
        CompoundTag serialized = source.serializeNBT(registries);
        this.deserializeNBT(registries, serialized);
        this.statusControls.clear();
        this.tickHandlers.clear();
        this.tickHandlerDuration.clear();
        this.vision = null;
        this.markAllDirty();
    }

    public Set<DataCategory> consumeDirtyCategories() {
        if (this.dirtyCategories.isEmpty()) {
            return Collections.emptySet();
        }
        Set<DataCategory> copy = EnumSet.copyOf(this.dirtyCategories);
        this.dirtyCategories.clear();
        return copy;
    }

    public boolean hasDirtyCategories() {
        return !this.dirtyCategories.isEmpty();
    }

    public void markAllDirty() {
        this.dirtyCategories.addAll(Arrays.asList(DataCategory.values()));
    }

    public float getBendingPower() {
        return this.powerLevel;
    }

    public void setBendingPower(float power) {
        this.powerLevel = power;
    }

    public void addBendingPower(float power) {
        this.powerLevel += power;
    }

    public boolean canUse(UUID bendingId, String abilityName) {
        return this.bendings.contains(bendingId) && this.getAbilityData(abilityName).getLevel() > -1;
    }

    public boolean hasElements() {
        return !this.bendings.isEmpty();
    }

    public boolean hasBendingId(UUID bendingId) {
        return this.bendings.contains(bendingId);
    }

    public void addBendingId(UUID bendingId) {
        if (this.bendings.add(bendingId)) {
            this.save(DataCategory.BENDING_LIST);
        }
    }

    public void removeBendingId(UUID bendingId) {
        if (this.bendings.remove(bendingId)) {
            this.save(DataCategory.BENDING_LIST);
        }
    }

    public List<UUID> getAllBendingIds() {
        return new ArrayList<>(this.bendings);
    }

    public void setAllBendingIds(List<UUID> bendingIds) {
        this.bendings.clear();
        this.bendings.addAll(bendingIds);
    }

    public void clearBending() {
        this.bendings.clear();
        this.activeBending = null;
        this.save(DataCategory.BENDING_LIST);
    }

    public void applyModifiersToAll(AbilityModifier... modifiers) {
        for (AbilityData data : this.abilityData.values()) {
            data.addModifiers(modifiers);
        }
    }

    public void removeModifiersFromAll(AbilityModifier... modifiers) {
        for (AbilityData data : this.abilityData.values()) {
            data.removeModifiers(modifiers);
        }
    }

    public void clearModifiers() {
        for (AbilityData data : this.abilityData.values()) {
            data.clearModifiers();
        }
    }

    @Nullable
    public UUID getActiveBendingId() {
        if (!this.bendings.isEmpty() && this.activeBending == null) {
            this.activeBending = this.bendings.iterator().next();
        }
        if (this.activeBending != null && !this.bendings.isEmpty() && !this.bendings.contains(this.activeBending)) {
            this.activeBending = this.bendings.iterator().next();
        }
        if (this.bendings.isEmpty() && this.activeBending != null) {
            this.activeBending = null;
        }
        return this.activeBending;
    }

    public void setActiveBendingId(@Nullable UUID id) {
        if (id != null && this.bendings.contains(id)) {
            this.activeBending = id;
            this.save(DataCategory.ACTIVE_BENDING);
        } else if (id == null) {
            this.activeBending = null;
            this.save(DataCategory.ACTIVE_BENDING);
        }
    }

    public boolean hasStatusControl(StatusControl control) {
        return this.statusControls.contains(control);
    }

    public void addStatusControl(StatusControl control) {
        if (control != null && this.statusControls.add(control)) {
            this.save(DataCategory.STATUS_CONTROLS);
        }
    }

    public void addStatusControls(StatusControl... controls) {
        for (StatusControl sc : controls) {
            this.addStatusControl(sc);
        }
    }

    public void removeStatusControl(StatusControl control) {
        if (this.statusControls.remove(control)) {
            this.save(DataCategory.STATUS_CONTROLS);
        }
    }

    public void removeStatusControls(StatusControl... controls) {
        for (StatusControl sc : controls) {
            this.removeStatusControl(sc);
        }
    }

    public List<StatusControl> getAllStatusControls() {
        return new ArrayList<>(this.statusControls);
    }

    public void setAllStatusControls(List<StatusControl> controls) {
        this.statusControls.clear();
        this.statusControls.addAll(controls);
    }

    public void clearStatusControls() {
        this.statusControls.clear();
        this.save(DataCategory.STATUS_CONTROLS);
    }

    public boolean hasAbilityData(String abilityName) {
        return this.abilityData.containsKey(abilityName);
    }

    public AbilityData getAbilityData(String abilityName) {
        AbilityData data = this.abilityData.get(abilityName);
        if (data == null) {
            data = new AbilityData(this, abilityName);
            this.abilityData.put(abilityName, data);
            this.save(DataCategory.ABILITY_DATA);
        }
        return data;
    }

    public void setAbilityData(String abilityName, AbilityData data) {
        this.abilityData.put(abilityName, data);
        this.save(DataCategory.ABILITY_DATA);
    }

    public List<AbilityData> getAllAbilityData() {
        return new ArrayList<>(this.abilityData.values());
    }

    public Map<String, AbilityData> getAbilityDataMap() {
        return new HashMap<>(this.abilityData);
    }

    public void setAbilityDataMap(Map<String, AbilityData> map) {
        this.abilityData.clear();
        this.abilityData.putAll(map);
    }

    public void clearAbilityData() {
        this.abilityData.clear();
        this.save(DataCategory.ABILITY_DATA);
    }

    public Chi chi() {
        return this.chi;
    }

    public void setChi(Chi chi) {
        this.chi = chi;
        this.save(DataCategory.CHI);
    }

    public boolean hasTickHandler(TickHandler handler) {
        return this.tickHandlers.contains(handler);
    }

    public int getTickHandlerDuration(TickHandler handler) {
        return this.hasTickHandler(handler) ? this.tickHandlerDuration.getOrDefault(handler, 0) : -1;
    }

    public void setTickHandlerDuration(TickHandler handler, int duration) {
        if (this.hasTickHandler(handler)) {
            this.tickHandlerDuration.put(handler, duration);
        }
    }

    public void addTickHandler(TickHandler handler) {
        if (handler != null && this.tickHandlers.add(handler)) {
            this.tickHandlerDuration.put(handler, 0);
            this.save(DataCategory.TICK_HANDLERS);
        }
    }

    public void addTickHandler(TickHandler handler, BendingContext ctx) {
        if (handler != null && this.tickHandlers.add(handler)) {
            handler.onAdded(ctx);
            this.tickHandlerDuration.put(handler, 0);
            this.save(DataCategory.TICK_HANDLERS);
        }
    }

    public void removeTickHandler(TickHandler handler) {
        if (this.tickHandlers.remove(handler)) {
            this.tickHandlerDuration.remove(handler);
            this.save(DataCategory.TICK_HANDLERS);
        }
    }

    public void removeTickHandler(TickHandler handler, BendingContext ctx) {
        if (this.tickHandlers.remove(handler)) {
            handler.onRemoved(ctx);
            this.tickHandlerDuration.remove(handler);
            this.save(DataCategory.TICK_HANDLERS);
        }
    }

    public List<TickHandler> getAllTickHandlers() {
        return new ArrayList<>(this.tickHandlers);
    }

    public void setAllTickHandlers(List<TickHandler> handlers) {
        Map<TickHandler, Integer> newDurations = new HashMap<>();
        for (TickHandler handler : handlers) {
            newDurations.put(handler, this.tickHandlerDuration.getOrDefault(handler, 0));
        }
        this.tickHandlers.clear();
        this.tickHandlers.addAll(handlers);
        this.tickHandlerDuration.clear();
        this.tickHandlerDuration.putAll(newDurations);
    }

    public void clearTickHandlers() {
        this.tickHandlers.clear();
        this.tickHandlerDuration.clear();
        this.save(DataCategory.TICK_HANDLERS);
    }

    @Nullable
    public PowerRatingManager getPowerRatingManager(UUID bendingId) {
        if (this.hasBendingId(bendingId)) {
            return this.powerRatingManagers.computeIfAbsent(bendingId, PowerRatingManager::new);
        }
        this.powerRatingManagers.remove(bendingId);
        return null;
    }

    public List<PowerRatingManager> getPowerRatingManagers() {
        Iterator<Map.Entry<UUID, PowerRatingManager>> iterator = this.powerRatingManagers.entrySet().iterator();
        while (iterator.hasNext()) {
            UUID bendingId = iterator.next().getKey();
            if (!this.hasBendingId(bendingId)) {
                iterator.remove();
            }
        }
        return new ArrayList<>(this.powerRatingManagers.values());
    }

    @Nullable
    public Vision getVision() {
        return this.vision;
    }

    public void setVision(@Nullable Vision vision) {
        if (this.vision != vision) {
            this.vision = vision;
            this.save(DataCategory.VISION);
        }
    }

    public BattlePerformanceScore getPerformance() {
        return this.performance;
    }

    public void setPerformance(BattlePerformanceScore performance) {
        this.performance = performance;
    }

    public MiscData getMiscData() {
        return this.miscData;
    }

    public void setMiscData(MiscData md) {
        this.miscData = md;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag writeTo = new CompoundTag();
        this.writeToNbt(writeTo);
        return writeTo;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
        this.readFromNbt(nbt, provider);
    }

    public void writeToNbt(CompoundTag writeTo) {
        writeTo.putInt("SaveVersion", CURRENT_SAVE_VERSION);
        if (this.activeBending != null) {
            writeTo.putString("activeBending", this.activeBending.toString());
        }

        ListTag bendingList = new ListTag();
        for (UUID controllerId : this.bendings) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("ControllerID", controllerId);
            bendingList.add(entry);
        }
        writeTo.put("BendingControllers", bendingList);

        ListTag statusList = new ListTag();
        for (StatusControl control : this.statusControls) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("Id", control.id());
            statusList.add(entry);
        }
        writeTo.put("StatusControls", statusList);

        ListTag abilityList = new ListTag();
        for (Map.Entry<String, AbilityData> pair : this.abilityData.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Name", pair.getKey());
            pair.getValue().writeToNbt(entry);
            abilityList.add(entry);
        }
        writeTo.put("AbilityData", abilityList);

        CompoundTag miscTag = new CompoundTag();
        this.miscData.writeToNbt(miscTag);
        writeTo.put("Misc", miscTag);

        this.chi.writeToNbt(writeTo);

        ListTag tickList = new ListTag();
        for (TickHandler handler : this.tickHandlers) {
            if (handler != null) {
                CompoundTag entry = new CompoundTag();
                entry.putInt("Id", handler.id());
                tickList.add(entry);
            }
        }
        writeTo.put("TickHandlers", tickList);

        if (this.vision != null) {
            writeTo.putString("Vision", this.vision.name());
        }
        writeTo.putDouble("BattlePerformance", this.performance.getScore());
        writeTo.putFloat("PowerLevel", this.powerLevel);
    }

    public void readFromNbt(CompoundTag readFrom, @Nullable HolderLookup.Provider registries) {
        this.bendings.clear();
        ListTag bendingList = readFrom.getList("BendingControllers", Tag.TAG_COMPOUND);
        for (int i = 0; i < bendingList.size(); i++) {
            CompoundTag entry = bendingList.getCompound(i);
            if (entry.hasUUID("ControllerID")) {
                this.bendings.add(entry.getUUID("ControllerID"));
            }
        }

        this.activeBending = null;
        if (readFrom.contains("activeBending", Tag.TAG_STRING)) {
            try {
                UUID parsed = UUID.fromString(readFrom.getString("activeBending"));
                if (this.bendings.contains(parsed)) {
                    this.activeBending = parsed;
                }
            } catch (IllegalArgumentException ignored) {
            }
        }

        this.statusControls.clear();
        ListTag statusList = readFrom.getList("StatusControls", Tag.TAG_COMPOUND);
        for (int i = 0; i < statusList.size(); i++) {
            StatusControl control = StatusControlController.lookup(statusList.getCompound(i).getInt("Id"));
            if (control != null) {
                this.statusControls.add(control);
            }
        }

        this.abilityData.clear();
        ListTag abilityList = readFrom.getList("AbilityData", Tag.TAG_COMPOUND);
        for (int i = 0; i < abilityList.size(); i++) {
            CompoundTag entry = abilityList.getCompound(i);
            String abilityName = entry.getString("Name");
            if (!abilityName.isEmpty()) {
                AbilityData data = new AbilityData(this, abilityName);
                data.readFromNbt(entry, registries);
                this.abilityData.put(abilityName, data);
            }
        }

        if (readFrom.contains("Misc", Tag.TAG_COMPOUND)) {
            this.miscData.readFromNbt(readFrom.getCompound("Misc"));
        }

        this.chi.readFromNbt(readFrom);

        this.tickHandlers.clear();
        this.tickHandlerDuration.clear();
        ListTag tickList = readFrom.getList("TickHandlers", Tag.TAG_COMPOUND);
        for (int i = 0; i < tickList.size(); i++) {
            TickHandler handler = TickHandlerController.fromId(tickList.getCompound(i).getInt("Id"));
            if (handler != null) {
                this.tickHandlers.add(handler);
                this.tickHandlerDuration.put(handler, 0);
            }
        }

        this.vision = null;
        if (readFrom.contains("Vision", Tag.TAG_STRING)) {
            try {
                this.vision = Vision.valueOf(readFrom.getString("Vision"));
            } catch (IllegalArgumentException ignored) {
            }
        }

        this.performance = new BattlePerformanceScore(this, readFrom.getDouble("BattlePerformance"));
        this.powerLevel = readFrom.getFloat("PowerLevel");
    }

    public void save(DataCategory category) {
        this.dirtyCategories.add(category);
        this.saveCategory.accept(category);
    }

    public void saveAll() {
        this.markAllDirty();
        this.saveAll.run();
    }

    public enum Rank {
        NOVICE,
        ACOLYTE,
        ADEPT,
        MASTER,
        GRANDMASTER
    }
}
