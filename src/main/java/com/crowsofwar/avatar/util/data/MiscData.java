package com.crowsofwar.avatar.util.data;

import com.crowsofwar.avatar.util.data.ctx.NoBenderInfo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class MiscData {
    public static final int ONBOARDING_AWAKENED = 1;
    public static final int ONBOARDING_SKILLS_HINT = 2;
    public static final int ONBOARDING_USE_HINT = 4;
    public static final int ONBOARDING_CHI_HINT = 8;
    private final Runnable save;
    private float fallAbsorption;
    private int timeInAir;
    private boolean wallJumping;
    private int petSummonCooldown;
    private boolean bisonFollowMode;
    private boolean canUseAbilities;
    private BenderInfo redirectionSource;
    private int fireKarma;
    private int fireColorOverride; // 0 = AUTO, 1 = DEFAULT, 2 = BLUE, 3 = GOLDEN
    private boolean avatarStateActive;
    private boolean spiritProjecting;
    private int onboardingFlags;
    private int primaryElementIndex; // -1 = none, 0=Air, 1=Water, 2=Earth, 3=Fire
    private float resonanceAir;
    private float resonanceWater;
    private float resonanceEarth;
    private float resonanceFire;
    private int resonanceHintMask;
    private int avatarStateLevel; // 0 = Locked, 1 = Uncontrolled, 2 = Controlled
    private float avatarStress;   // 0..100
    private int avatarStateCooldownTicks;
    private int avatarBurnoutTicks;
    private int avatarBurnoutSeverity; // 0 = none, 1 = mild (-20% HP), 2 = severe (-50% HP)
    private int avatarUncontrolledSurvivals;
    private boolean avatarBossDefeatedNoRage;
    private boolean avatarAltarMeditated;
    private boolean inSpiritCutscene;
    private String cutscenePrevDim;
    private double cutscenePrevX;
    private double cutscenePrevY;
    private double cutscenePrevZ;
    private float cutscenePrevYaw;
    private float cutscenePrevPitch;
    private int cutscenePrevGameMode;
    private boolean pendingDeathCutscene;
    private int spiritCutscenesSeenMask;

    public MiscData(Runnable save) {
        this.save = save;
        this.bisonFollowMode = true;
        this.canUseAbilities = true;
        this.redirectionSource = new NoBenderInfo();
        this.fireKarma = 0;
        this.fireColorOverride = 0;
        this.avatarStateActive = false;
        this.spiritProjecting = false;
        this.onboardingFlags = 0;
        this.primaryElementIndex = -1;
        this.resonanceAir = 0.0F;
        this.resonanceWater = 0.0F;
        this.resonanceEarth = 0.0F;
        this.resonanceFire = 0.0F;
        this.resonanceHintMask = 0;
        this.avatarStateLevel = 0;
        this.avatarStress = 0.0F;
        this.avatarStateCooldownTicks = 0;
        this.avatarBurnoutTicks = 0;
        this.avatarBurnoutSeverity = 0;
        this.avatarUncontrolledSurvivals = 0;
        this.avatarBossDefeatedNoRage = false;
        this.avatarAltarMeditated = false;
        this.inSpiritCutscene = false;
        this.cutscenePrevDim = "minecraft:overworld";
        this.cutscenePrevX = 0.0;
        this.cutscenePrevY = 64.0;
        this.cutscenePrevZ = 0.0;
        this.cutscenePrevYaw = 0.0F;
        this.cutscenePrevPitch = 0.0F;
        this.cutscenePrevGameMode = 0;
        this.pendingDeathCutscene = false;
        this.spiritCutscenesSeenMask = 0;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeFloat(this.fallAbsorption);
        buf.writeVarInt(this.timeInAir);
        buf.writeBoolean(this.wallJumping);
        buf.writeVarInt(this.petSummonCooldown);
        buf.writeBoolean(this.bisonFollowMode);
        buf.writeBoolean(this.canUseAbilities);
        buf.writeVarInt(this.fireKarma);
        buf.writeVarInt(this.fireColorOverride);
        buf.writeBoolean(this.avatarStateActive);
        buf.writeBoolean(this.spiritProjecting);
        buf.writeVarInt(this.onboardingFlags);
        buf.writeVarInt(this.primaryElementIndex);
        buf.writeFloat(this.resonanceAir);
        buf.writeFloat(this.resonanceWater);
        buf.writeFloat(this.resonanceEarth);
        buf.writeFloat(this.resonanceFire);
        buf.writeVarInt(this.resonanceHintMask);
        buf.writeVarInt(this.avatarStateLevel);
        buf.writeFloat(this.avatarStress);
        buf.writeVarInt(this.avatarStateCooldownTicks);
        buf.writeVarInt(this.avatarBurnoutTicks);
        buf.writeVarInt(this.avatarBurnoutSeverity);
        buf.writeVarInt(this.avatarUncontrolledSurvivals);
        buf.writeBoolean(this.avatarBossDefeatedNoRage);
        buf.writeBoolean(this.avatarAltarMeditated);
        buf.writeBoolean(this.inSpiritCutscene);
        buf.writeVarInt(this.spiritCutscenesSeenMask);
    }

    public void fromBytes(FriendlyByteBuf buf) {
        this.fallAbsorption = buf.readFloat();
        this.timeInAir = buf.readVarInt();
        this.wallJumping = buf.readBoolean();
        this.petSummonCooldown = buf.readVarInt();
        this.bisonFollowMode = buf.readBoolean();
        this.canUseAbilities = buf.readBoolean();
        this.fireKarma = Mth.clamp(buf.readVarInt(), -100, 100);
        this.fireColorOverride = Mth.clamp(buf.readVarInt(), 0, 3);
        this.avatarStateActive = buf.readBoolean();
        this.spiritProjecting = buf.readBoolean();
        this.onboardingFlags = buf.readVarInt();
        this.primaryElementIndex = buf.readVarInt();
        this.resonanceAir = Math.max(0.0F, buf.readFloat());
        this.resonanceWater = Math.max(0.0F, buf.readFloat());
        this.resonanceEarth = Math.max(0.0F, buf.readFloat());
        this.resonanceFire = Math.max(0.0F, buf.readFloat());
        this.resonanceHintMask = buf.readVarInt();
        this.avatarStateLevel = Mth.clamp(buf.readVarInt(), 0, 2);
        this.avatarStress = Mth.clamp(buf.readFloat(), 0.0F, 100.0F);
        this.avatarStateCooldownTicks = Math.max(0, buf.readVarInt());
        this.avatarBurnoutTicks = Math.max(0, buf.readVarInt());
        this.avatarBurnoutSeverity = Mth.clamp(buf.readVarInt(), 0, 2);
        this.avatarUncontrolledSurvivals = Math.max(0, buf.readVarInt());
        this.avatarBossDefeatedNoRage = buf.readBoolean();
        this.avatarAltarMeditated = buf.readBoolean();
        this.inSpiritCutscene = buf.readBoolean();
        this.spiritCutscenesSeenMask = buf.readVarInt();
        this.save.run();
    }

    public void readFromNbt(CompoundTag nbt) {
        this.fallAbsorption = nbt.getFloat("FallAbsorption");
        this.timeInAir = nbt.getInt("TimeInAir");
        this.wallJumping = nbt.getBoolean("WallJumping");
        this.petSummonCooldown = nbt.getInt("PetSummonCooldown");
        this.bisonFollowMode = !nbt.contains("BisonFollowMode") || nbt.getBoolean("BisonFollowMode");
        this.canUseAbilities = !nbt.contains("CanUseAbilitiesA4.6") || nbt.getBoolean("CanUseAbilitiesA4.6");
        this.redirectionSource = BenderInfo.readFromNbt(nbt);
        this.fireKarma = nbt.contains("FireKarma") ? Mth.clamp(nbt.getInt("FireKarma"), -100, 100) : 0;
        this.fireColorOverride = nbt.contains("FireColorOverride") ? Mth.clamp(nbt.getInt("FireColorOverride"), 0, 3) : 0;
        this.avatarStateActive = false;
        this.spiritProjecting = false;
        this.onboardingFlags = nbt.contains("OnboardingFlags") ? nbt.getInt("OnboardingFlags") : 0;
        this.primaryElementIndex = nbt.contains("PrimaryElementIndex") ? nbt.getInt("PrimaryElementIndex") : -1;
        this.resonanceAir = Math.max(0.0F, nbt.getFloat("ResonanceAir"));
        this.resonanceWater = Math.max(0.0F, nbt.getFloat("ResonanceWater"));
        this.resonanceEarth = Math.max(0.0F, nbt.getFloat("ResonanceEarth"));
        this.resonanceFire = Math.max(0.0F, nbt.getFloat("ResonanceFire"));
        this.resonanceHintMask = nbt.contains("ResonanceHintMask") ? nbt.getInt("ResonanceHintMask") : 0;
        this.avatarStateLevel = nbt.contains("AvatarStateLevel") ? Mth.clamp(nbt.getInt("AvatarStateLevel"), 0, 2) : 0;
        this.avatarStress = Mth.clamp(nbt.getFloat("AvatarStress"), 0.0F, 100.0F);
        this.avatarStateCooldownTicks = Math.max(0, nbt.getInt("AvatarStateCooldownTicks"));
        this.avatarBurnoutTicks = Math.max(0, nbt.getInt("AvatarBurnoutTicks"));
        this.avatarBurnoutSeverity = Mth.clamp(nbt.getInt("AvatarBurnoutSeverity"), 0, 2);
        this.avatarUncontrolledSurvivals = Math.max(0, nbt.getInt("AvatarUncontrolledSurvivals"));
        this.avatarBossDefeatedNoRage = nbt.getBoolean("AvatarBossDefeatedNoRage");
        this.avatarAltarMeditated = nbt.getBoolean("AvatarAltarMeditated");
        this.inSpiritCutscene = nbt.getBoolean("InSpiritCutscene");
        this.cutscenePrevDim = nbt.contains("CutscenePrevDim") ? nbt.getString("CutscenePrevDim") : "minecraft:overworld";
        this.cutscenePrevX = nbt.getDouble("CutscenePrevX");
        this.cutscenePrevY = nbt.getDouble("CutscenePrevY");
        this.cutscenePrevZ = nbt.getDouble("CutscenePrevZ");
        this.cutscenePrevYaw = nbt.getFloat("CutscenePrevYaw");
        this.cutscenePrevPitch = nbt.getFloat("CutscenePrevPitch");
        this.cutscenePrevGameMode = nbt.getInt("CutscenePrevGameMode");
        this.pendingDeathCutscene = nbt.getBoolean("PendingDeathCutscene");
        this.spiritCutscenesSeenMask = nbt.getInt("SpiritCutscenesSeenMask");
    }

    public void writeToNbt(CompoundTag nbt) {
        nbt.putFloat("FallAbsorption", this.fallAbsorption);
        nbt.putInt("TimeInAir", this.timeInAir);
        nbt.putBoolean("WallJumping", this.wallJumping);
        nbt.putInt("PetSummonCooldown", this.petSummonCooldown);
        nbt.putBoolean("BisonFollowMode", this.bisonFollowMode);
        nbt.putBoolean("CanUseAbilitiesA4.6", this.canUseAbilities);
        this.redirectionSource.writeToNbt(nbt);
        nbt.putInt("FireKarma", this.fireKarma);
        nbt.putInt("FireColorOverride", this.fireColorOverride);
        nbt.putInt("OnboardingFlags", this.onboardingFlags);
        nbt.putInt("PrimaryElementIndex", this.primaryElementIndex);
        nbt.putFloat("ResonanceAir", this.resonanceAir);
        nbt.putFloat("ResonanceWater", this.resonanceWater);
        nbt.putFloat("ResonanceEarth", this.resonanceEarth);
        nbt.putFloat("ResonanceFire", this.resonanceFire);
        nbt.putInt("ResonanceHintMask", this.resonanceHintMask);
        nbt.putInt("AvatarStateLevel", this.avatarStateLevel);
        nbt.putFloat("AvatarStress", this.avatarStress);
        nbt.putInt("AvatarStateCooldownTicks", this.avatarStateCooldownTicks);
        nbt.putInt("AvatarBurnoutTicks", this.avatarBurnoutTicks);
        nbt.putInt("AvatarBurnoutSeverity", this.avatarBurnoutSeverity);
        nbt.putInt("AvatarUncontrolledSurvivals", this.avatarUncontrolledSurvivals);
        nbt.putBoolean("AvatarBossDefeatedNoRage", this.avatarBossDefeatedNoRage);
        nbt.putBoolean("AvatarAltarMeditated", this.avatarAltarMeditated);
        nbt.putBoolean("InSpiritCutscene", this.inSpiritCutscene);
        nbt.putString("CutscenePrevDim", this.cutscenePrevDim == null ? "minecraft:overworld" : this.cutscenePrevDim);
        nbt.putDouble("CutscenePrevX", this.cutscenePrevX);
        nbt.putDouble("CutscenePrevY", this.cutscenePrevY);
        nbt.putDouble("CutscenePrevZ", this.cutscenePrevZ);
        nbt.putFloat("CutscenePrevYaw", this.cutscenePrevYaw);
        nbt.putFloat("CutscenePrevPitch", this.cutscenePrevPitch);
        nbt.putInt("CutscenePrevGameMode", this.cutscenePrevGameMode);
        nbt.putBoolean("PendingDeathCutscene", this.pendingDeathCutscene);
        nbt.putInt("SpiritCutscenesSeenMask", this.spiritCutscenesSeenMask);
    }

    public void markDirty() {
        this.save.run();
    }

    public int getAvatarStateLevel() {
        return this.avatarStateLevel;
    }

    public void setAvatarStateLevel(int level) {
        int clamped = Mth.clamp(level, 0, 2);
        if (this.avatarStateLevel != clamped) {
            this.avatarStateLevel = clamped;
            this.save.run();
        }
    }

    public float getAvatarStress() {
        return this.avatarStress;
    }

    public void setAvatarStressSilent(float stress) {
        this.avatarStress = Mth.clamp(stress, 0.0F, 100.0F);
    }

    public int getAvatarStateCooldownTicks() {
        return this.avatarStateCooldownTicks;
    }

    public void setAvatarStateCooldownTicksSilent(int ticks) {
        this.avatarStateCooldownTicks = Math.max(0, ticks);
    }

    public int getAvatarBurnoutTicks() {
        return this.avatarBurnoutTicks;
    }

    public void setAvatarBurnoutTicksSilent(int ticks) {
        this.avatarBurnoutTicks = Math.max(0, ticks);
    }

    public int getAvatarBurnoutSeverity() {
        return this.avatarBurnoutSeverity;
    }

    public void setAvatarBurnoutSeveritySilent(int severity) {
        this.avatarBurnoutSeverity = Mth.clamp(severity, 0, 2);
    }

    public int getAvatarUncontrolledSurvivals() {
        return this.avatarUncontrolledSurvivals;
    }

    public void setAvatarUncontrolledSurvivals(int count) {
        int clamped = Math.max(0, count);
        if (this.avatarUncontrolledSurvivals != clamped) {
            this.avatarUncontrolledSurvivals = clamped;
            this.save.run();
        }
    }

    public boolean isAvatarBossDefeatedNoRage() {
        return this.avatarBossDefeatedNoRage;
    }

    public void setAvatarBossDefeatedNoRage(boolean defeated) {
        if (this.avatarBossDefeatedNoRage != defeated) {
            this.avatarBossDefeatedNoRage = defeated;
            this.save.run();
        }
    }

    public boolean isAvatarAltarMeditated() {
        return this.avatarAltarMeditated;
    }

    public void setAvatarAltarMeditated(boolean meditated) {
        if (this.avatarAltarMeditated != meditated) {
            this.avatarAltarMeditated = meditated;
            this.save.run();
        }
    }

    public int getPrimaryElementIndex() {
        return this.primaryElementIndex;
    }

    public void setPrimaryElementIndex(int index) {
        int clamped = (index >= 0 && index < 4) ? index : -1;
        if (this.primaryElementIndex != clamped) {
            this.primaryElementIndex = clamped;
            this.save.run();
        }
    }

    public float getResonance(int elementIdx) {
        return switch (elementIdx) {
            case 0 -> this.resonanceAir;
            case 1 -> this.resonanceWater;
            case 2 -> this.resonanceEarth;
            case 3 -> this.resonanceFire;
            default -> 0.0F;
        };
    }

    public void setResonanceSilent(int elementIdx, float value) {
        float v = Math.max(0.0F, value);
        switch (elementIdx) {
            case 0 -> this.resonanceAir = v;
            case 1 -> this.resonanceWater = v;
            case 2 -> this.resonanceEarth = v;
            case 3 -> this.resonanceFire = v;
            default -> {}
        }
    }

    public boolean hasResonanceHint(int elementIdx, int tier) {
        if (elementIdx < 0 || elementIdx >= 4 || tier < 0 || tier >= 3) {
            return false;
        }
        return (this.resonanceHintMask & (1 << (elementIdx * 3 + tier))) != 0;
    }

    public void setResonanceHintSilent(int elementIdx, int tier) {
        if (elementIdx < 0 || elementIdx >= 4 || tier < 0 || tier >= 3) {
            return;
        }
        this.resonanceHintMask |= (1 << (elementIdx * 3 + tier));
    }

    public void pruneResonanceHintsBelow(int elementIdx, float currentPct) {
        if (elementIdx < 0 || elementIdx >= 4) {
            return;
        }
        int[] milestones = {25, 50, 75};
        for (int tier = 0; tier < milestones.length; tier++) {
            if (currentPct < milestones[tier]) {
                this.resonanceHintMask &= ~(1 << (elementIdx * 3 + tier));
            }
        }
    }

    public int getOnboardingFlags() {
        return this.onboardingFlags;
    }

    public boolean hasOnboardingFlag(int flag) {
        return (this.onboardingFlags & flag) != 0;
    }

    public void setOnboardingFlag(int flag) {
        int next = this.onboardingFlags | flag;
        if (this.onboardingFlags != next) {
            this.onboardingFlags = next;
            this.save.run();
        }
    }

    public boolean isSpiritProjecting() {
        return this.spiritProjecting;
    }

    public void setSpiritProjecting(boolean projecting) {
        if (this.spiritProjecting != projecting) {
            this.spiritProjecting = projecting;
            this.save.run();
        }
    }

    public boolean isAvatarStateActive() {
        return this.avatarStateActive;
    }

    public void setAvatarStateActive(boolean active) {
        if (this.avatarStateActive != active) {
            this.avatarStateActive = active;
            this.save.run();
        }
    }

    public int getFireKarma() {
        return this.fireKarma;
    }

    public void setFireKarma(int fireKarma) {
        int clamped = Mth.clamp(fireKarma, -100, 100);
        if (this.fireKarma != clamped) {
            this.fireKarma = clamped;
            this.save.run();
        }
    }

    public int getFireColorOverride() {
        return this.fireColorOverride;
    }

    public void setFireColorOverride(int override) {
        int clamped = Mth.clamp(override, 0, 3);
        if (this.fireColorOverride != clamped) {
            this.fireColorOverride = clamped;
            this.save.run();
        }
    }

    public float getFallAbsorption() {
        return this.fallAbsorption;
    }

    public void setFallAbsorption(float fallAbsorption) {
        if (fallAbsorption == 0.0F || fallAbsorption > this.fallAbsorption) {
            this.fallAbsorption = fallAbsorption;
            this.save.run();
        }
    }

    public void addFallAbsorption(float fallAbsorption) {
        if (fallAbsorption > 0.0F) {
            this.fallAbsorption += fallAbsorption;
            this.save.run();
        }
    }

    public int getTimeInAir() {
        return this.timeInAir;
    }

    public void setTimeInAir(int time) {
        this.timeInAir = time;
    }

    public boolean isWallJumping() {
        return this.wallJumping;
    }

    public void setWallJumping(boolean wallJumping) {
        if (this.wallJumping != wallJumping) {
            this.wallJumping = wallJumping;
            this.save.run();
        }
    }

    public int getPetSummonCooldown() {
        return this.petSummonCooldown;
    }

    public void setPetSummonCooldown(int petSummonCooldown) {
        this.petSummonCooldown = petSummonCooldown;
        this.save.run();
    }

    public boolean getBisonFollowMode() {
        return this.bisonFollowMode;
    }

    public void setBisonFollowMode(boolean followMode) {
        this.bisonFollowMode = followMode;
        this.save.run();
    }

    public boolean getCanUseAbilities() {
        return this.canUseAbilities;
    }

    public void setCanUseAbilities(boolean canUseAbilities) {
        this.canUseAbilities = canUseAbilities;
        this.save.run();
    }

    @NotNull
    public BenderInfo getRedirectionSource() {
        return this.redirectionSource;
    }

    public void setRedirectionSource(BenderInfo redirectionSource) {
        this.redirectionSource = redirectionSource == null ? new NoBenderInfo() : redirectionSource;
        this.save.run();
    }

    public boolean isInSpiritCutscene() {
        return this.inSpiritCutscene;
    }

    public void setInSpiritCutscene(boolean active) {
        this.inSpiritCutscene = active;
    }

    public void setCutsceneReturnState(String dim, double x, double y, double z, float yaw, float pitch, int gameModeId) {
        this.cutscenePrevDim = (dim == null || dim.isEmpty()) ? "minecraft:overworld" : dim;
        this.cutscenePrevX = x;
        this.cutscenePrevY = y;
        this.cutscenePrevZ = z;
        this.cutscenePrevYaw = yaw;
        this.cutscenePrevPitch = pitch;
        this.cutscenePrevGameMode = gameModeId;
    }

    public String getCutscenePrevDim() {
        return this.cutscenePrevDim;
    }

    public double getCutscenePrevX() {
        return this.cutscenePrevX;
    }

    public double getCutscenePrevY() {
        return this.cutscenePrevY;
    }

    public double getCutscenePrevZ() {
        return this.cutscenePrevZ;
    }

    public float getCutscenePrevYaw() {
        return this.cutscenePrevYaw;
    }

    public float getCutscenePrevPitch() {
        return this.cutscenePrevPitch;
    }

    public int getCutscenePrevGameMode() {
        return this.cutscenePrevGameMode;
    }

    public boolean isPendingDeathCutscene() {
        return this.pendingDeathCutscene;
    }

    public void setPendingDeathCutscene(boolean pending) {
        this.pendingDeathCutscene = pending;
    }

    public boolean hasSeenSpiritCutscene(int stageBit) {
        return (this.spiritCutscenesSeenMask & stageBit) != 0;
    }

    public void markSpiritCutsceneSeen(int stageBit) {
        this.spiritCutscenesSeenMask |= stageBit;
    }
}
