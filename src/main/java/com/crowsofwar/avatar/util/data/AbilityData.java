package com.crowsofwar.avatar.util.data;

import com.crowsofwar.avatar.bending.bending.AbilityModifier;
import com.crowsofwar.avatar.bending.bending.SourceInfo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class AbilityData {
    public static final int MAX_LEVEL = 3;

    private final BendingData data;
    private final String abilityName;
    private float lastXp;
    private float xp;
    private float abilityPowerLevel;
    private boolean switchPath;
    private int abilityCooldown;
    private double powerRating;
    private float exhaustion;
    private boolean shouldRegenBurnout;
    private int useNumber;
    private SourceInfo sourceInfo;
    private List<AbilityModifier> modifiers;
    private float burnOut;
    private int level;
    private AbilityTreePath path;

    public AbilityData(BendingData data, String abilityName) {
        this(data, abilityName, false);
    }

    public AbilityData(BendingData data, String abilityName, boolean switchPath) {
        this.data = data;
        this.abilityName = abilityName;
        this.xp = 0.0F;
        this.lastXp = 0.0F;
        this.level = -1;
        this.path = AbilityTreePath.MAIN;
        this.switchPath = switchPath;
        this.abilityCooldown = 0;
        this.burnOut = 0.0F;
        this.exhaustion = 0.0F;
        this.powerRating = 0.0;
        this.shouldRegenBurnout = true;
        this.useNumber = 1;
        this.sourceInfo = new SourceInfo();
        this.modifiers = new ArrayList<>();
        this.abilityPowerLevel = 1.0F;
    }

    public static AbilityData createFromBytes(FriendlyByteBuf buf, BendingData data) {
        String abilityName = buf.readUtf();
        AbilityData abilityData = new AbilityData(data, abilityName);
        abilityData.fromBytes(buf);
        return abilityData;
    }

    @Nullable
    public static AbilityData get(LivingEntity entity, String abilityName) {
        BendingData bendingData = BendingData.getFromEntity(entity);
        return bendingData != null ? bendingData.getAbilityData(abilityName) : null;
    }

    public int getUseNumber() {
        return this.useNumber;
    }

    public void setUseNumber(int number) {
        this.useNumber = number;
    }

    public void setSwitchPath(boolean switchPath) {
        this.switchPath = switchPath;
    }

    public boolean shouldSwitchPath() {
        return this.switchPath;
    }

    public void setRegenBurnout(boolean regen) {
        this.shouldRegenBurnout = regen;
    }

    public boolean shouldRegenBurnout() {
        return this.shouldRegenBurnout;
    }

    public void addBurnout(float burnout) {
        this.burnOut = Mth.clamp(this.burnOut + Mth.clamp(burnout, 0.0F, 100.0F), 0.0F, 100.0F);
    }

    public float getBurnOut() {
        return this.burnOut;
    }

    public void setBurnOut(float burnOut) {
        this.burnOut = Mth.clamp(burnOut, 0.0F, 100.0F);
    }

    public float getExhaustion() {
        return this.exhaustion;
    }

    public void setExhaustion(float exhaustion) {
        this.exhaustion = Math.max(0.0F, exhaustion);
    }

    public int getAbilityCooldown() {
        return this.abilityCooldown;
    }

    public void setAbilityCooldown(int cooldown) {
        this.abilityCooldown = Math.max(0, cooldown);
    }

    public int getAbilityCooldown(LivingEntity entity) {
        return entity instanceof Player player && player.isCreative() ? 0 : this.getAbilityCooldown();
    }

    public void decrementCooldown() {
        if (this.abilityCooldown > 0) {
            this.abilityCooldown--;
        }
    }

    public Number modify(String property, Number val) {
        float baseVal = val.floatValue();
        for (AbilityModifier modifier : this.modifiers) {
            baseVal *= modifier.getProperty(property).floatValue();
        }
        return baseVal;
    }

    public void setModifiers(List<AbilityModifier> modifiers) {
        this.modifiers = new ArrayList<>(modifiers);
    }

    public List<AbilityModifier> getModifiers() {
        return this.modifiers;
    }

    public void addModifiers(AbilityModifier... modifiers) {
        for (AbilityModifier modifier : modifiers) {
            if (modifier != null && !this.modifiers.contains(modifier)) {
                this.modifiers.add(modifier);
            }
        }
    }

    public void removeModifiers(AbilityModifier... modifiers) {
        for (AbilityModifier modifier : modifiers) {
            this.modifiers.remove(modifier);
        }
    }

    public void clearModifiers() {
        this.modifiers.clear();
    }

    public SourceInfo getSourceInfo() {
        return this.sourceInfo;
    }

    public void setSourceInfo(SourceInfo info) {
        this.sourceInfo = info;
    }

    public BlockState getSourceBlock() {
        return this.sourceInfo.getBlockState();
    }

    public void setSourceBlock(BlockState state) {
        this.sourceInfo.setState(state);
    }

    public void clearSourceBlock() {
        this.sourceInfo.setState(Blocks.AIR.defaultBlockState());
    }

    public int getSourceTime() {
        return this.sourceInfo.getTime();
    }

    public void setSourceTime(int time) {
        this.sourceInfo.setTime(time);
    }

    public void incrementSourceTime() {
        this.setSourceTime(this.getSourceTime() + 1);
    }

    public void clearSourceTime() {
        this.sourceInfo.setTime(-1);
    }

    public double getPowerRating() {
        return this.powerRating;
    }

    public void setPowerRating(double power) {
        this.powerRating = power;
    }

    public double getDamageMult() {
        double pr = this.getPowerRating();
        double mult = 0.005 * pr + 1.0;
        return pr < 0.0 && mult < 0.0 ? 0.02 : mult;
    }

    public double getPowerRatingMult() {
        double pr = this.getPowerRating();
        double mult = 0.01 * pr + 1.0;
        return pr < 0.0 && mult < 0.0 ? 0.01 : mult;
    }

    public String getAbilityName() {
        return this.abilityName;
    }

    public int getLevel() {
        return this.level;
    }

    public void setLevel(int level) {
        this.level = Mth.clamp(level, -1, MAX_LEVEL);
        this.checkPath();
        this.save();
    }

    public void addLevel() {
        this.setLevel(this.level + 1);
    }

    public String getLevelDesc() {
        String str = "lvl" + (this.level + 1);
        if (this.level == MAX_LEVEL) {
            str = str + "_" + this.path.ordinal();
        }
        return str;
    }

    public AbilityTreePath getPath() {
        return this.path;
    }

    public void setPath(AbilityTreePath path) {
        this.path = path == null ? AbilityTreePath.MAIN : path;
        this.checkPath();
        this.save();
    }

    public boolean isMasterPath(AbilityTreePath path) {
        return this.isMaxLevel() && this.path == path;
    }

    public boolean isDynamicMasterLevel(AbilityTreePath path) {
        return this.level == MAX_LEVEL && this.getDynamicPath() == path;
    }

    private void checkPath() {
        if (this.level == MAX_LEVEL && this.path == AbilityTreePath.MAIN) {
            this.path = AbilityTreePath.FIRST;
        }
    }

    public AbilityTreePath getDynamicPath() {
        AbilityTreePath currentPath = this.getPath();
        if (this.switchPath) {
            if (currentPath == AbilityTreePath.FIRST) {
                return AbilityTreePath.SECOND;
            }
            if (currentPath == AbilityTreePath.SECOND) {
                return AbilityTreePath.FIRST;
            }
            return AbilityTreePath.MAIN;
        }
        return currentPath;
    }

    public float getTotalXp() {
        return this.level * 33.0F + this.xp * 33.0F / 100.0F;
    }

    public float getXpModifier() {
        float ratio = this.getTotalXp() / 100.0F;
        return (float) Math.min(ratio < 1.0F ? 1.0 : ratio, 1.36);
    }

    public float getXp() {
        return this.xp;
    }

    public void setXp(float xp) {
        float clamped = Mth.clamp(xp, 0.0F, 100.0F);
        if (clamped != this.xp) {
            this.lastXp = this.xp;
            this.xp = clamped;
            this.save();
        }
    }

    public void addXp(float xp) {
        float scaled = xp * this.getXpMultiplier();
        if (scaled != 0.0F) {
            this.setXp(this.xp + scaled);
        } else if (xp > 0.0F) {
            this.addAbilityPower(xp);
        }
    }

    public float getLastXp() {
        return this.lastXp;
    }

    public void resetLastXp() {
        this.lastXp = this.xp;
    }

    public boolean isMaxLevel() {
        return this.level >= MAX_LEVEL;
    }

    public float getXpMultiplier() {
        float x = this.xp / 100.0F;
        if (this.level == 0) {
            return 1.0F - 0.2F * x * x;
        }
        if (this.level == 1) {
            return 0.8F - 0.2F * (x - 1.0F) * (x - 1.0F);
        }
        if (this.level == 2) {
            return 0.6F - 0.1F * (x - 2.0F) * (x - 2.0F);
        }
        return 0.0F;
    }

    public float getAbilityPower() {
        return this.abilityPowerLevel;
    }

    public void addAbilityPower(float xp) {
        float x = Math.max(0.0F, xp) / 100.0F;
        this.abilityPowerLevel = (float) (this.abilityPowerLevel + 0.07F * Math.sqrt(x / 10.0F));
        if (this.abilityPowerLevel < 1.0F) {
            this.abilityPowerLevel = 1.0F;
        }
    }

    public void clearAbilityPower() {
        this.abilityPowerLevel = 1.0F;
    }

    public boolean isLocked() {
        return this.level == -1;
    }

    public void unlockAbility() {
        if (this.isLocked()) {
            this.setLevel(0);
        }
    }

    public void readFromNbt(CompoundTag nbt, @Nullable HolderLookup.Provider registries) {
        this.xp = nbt.getFloat("Xp");
        this.lastXp = nbt.contains("LastXp") ? nbt.getFloat("LastXp") : nbt.getFloat("lastXp");
        this.level = nbt.contains("Level") ? nbt.getInt("Level") : -1;
        AbilityTreePath loadedPath = AbilityTreePath.get(nbt.getInt("Path"));
        this.path = loadedPath != null ? loadedPath : AbilityTreePath.MAIN;
        this.abilityCooldown = nbt.getInt("AbilityCooldown");
        this.powerRating = nbt.getDouble("PowerRating");
        this.exhaustion = nbt.getFloat("Exhaustion");
        this.burnOut = nbt.getFloat("Burnout");
        this.shouldRegenBurnout = !nbt.contains("RegenBurnout") || nbt.getBoolean("RegenBurnout");
        this.useNumber = nbt.contains("Jumps") ? nbt.getInt("Jumps") : 1;
        this.sourceInfo.readFromNbt(nbt, registries);

        this.modifiers.clear();
        if (nbt.contains("Modifiers", Tag.TAG_LIST)) {
            ListTag modList = nbt.getList("Modifiers", Tag.TAG_COMPOUND);
            for (int i = 0; i < modList.size(); i++) {
                this.modifiers.add(AbilityModifier.fromNbt(modList.getCompound(i)));
            }
        }

        this.abilityPowerLevel = nbt.contains("AbilityPowerLevel") ? Math.max(1.0F, nbt.getFloat("AbilityPowerLevel")) : 1.0F;
    }

    public void writeToNbt(CompoundTag nbt) {
        nbt.putFloat("Xp", this.xp);
        nbt.putFloat("LastXp", this.lastXp);
        nbt.putInt("Level", this.level);
        nbt.putInt("Path", this.path.id());
        nbt.putInt("AbilityCooldown", this.abilityCooldown);
        nbt.putDouble("PowerRating", this.powerRating);
        nbt.putFloat("Exhaustion", this.exhaustion);
        nbt.putFloat("Burnout", this.burnOut);
        nbt.putBoolean("RegenBurnout", this.shouldRegenBurnout);
        nbt.putInt("Jumps", this.useNumber);
        this.sourceInfo.writeToNbt(nbt);

        ListTag modList = new ListTag();
        for (AbilityModifier modifier : this.modifiers) {
            modList.add(modifier.toNbt());
        }
        nbt.put("Modifiers", modList);
        nbt.putFloat("AbilityPowerLevel", this.abilityPowerLevel);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.abilityName);
        buf.writeFloat(this.xp);
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.path.id());
        buf.writeVarInt(this.abilityCooldown);
        buf.writeDouble(this.powerRating);
        buf.writeFloat(this.exhaustion);
        buf.writeFloat(this.burnOut);
        buf.writeBoolean(this.shouldRegenBurnout);
        buf.writeVarInt(this.useNumber);
        this.sourceInfo.writeToBytes(buf);
        buf.writeVarInt(this.modifiers.size());
        for (AbilityModifier modifier : this.modifiers) {
            modifier.toBytes(buf);
        }
        buf.writeFloat(this.abilityPowerLevel);
    }

    public void fromBytes(FriendlyByteBuf buf) {
        this.xp = buf.readFloat();
        this.level = buf.readVarInt();
        AbilityTreePath loadedPath = AbilityTreePath.get(buf.readVarInt());
        this.path = loadedPath != null ? loadedPath : AbilityTreePath.MAIN;
        this.abilityCooldown = buf.readVarInt();
        this.powerRating = buf.readDouble();
        this.exhaustion = buf.readFloat();
        this.burnOut = buf.readFloat();
        this.shouldRegenBurnout = buf.readBoolean();
        this.useNumber = buf.readVarInt();
        this.sourceInfo.readFromBytes(buf);
        int size = buf.readVarInt();
        this.modifiers.clear();
        for (int i = 0; i < size; i++) {
            this.modifiers.add(AbilityModifier.fromBytes(buf));
        }
        this.abilityPowerLevel = buf.readFloat();
    }

    private void save() {
        this.data.save(DataCategory.ABILITY_DATA);
    }

    public enum AbilityTreePath {
        MAIN,
        FIRST,
        SECOND;

        @Nullable
        public static AbilityTreePath get(int id) {
            return id >= 0 && id < values().length ? values()[id] : null;
        }

        public int id() {
            return this.ordinal();
        }
    }
}
