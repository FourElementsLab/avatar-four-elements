package com.crowsofwar.avatar.util.damageutils;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class AvatarDamageSource {
    public static final ResourceKey<DamageType> WATER = key("avatar_water");
    public static final ResourceKey<DamageType> FIRE = key("avatar_fire");
    public static final ResourceKey<DamageType> EARTH = key("avatar_earth");
    public static final ResourceKey<DamageType> AIR = key("avatar_air");
    public static final ResourceKey<DamageType> LIGHTNING = key("avatar_lightning");
    public static final ResourceKey<DamageType> COMBUSTION = key("avatar_combustion");
    public static final ResourceKey<DamageType> SAND = key("avatar_sand");
    public static final ResourceKey<DamageType> ICE = key("avatar_ice");

    public static final ResourceKey<DamageType> AIRBLADE = key("avatar_air_airblade");
    public static final ResourceKey<DamageType> WATER_ARC = key("avatar_water_arc");
    public static final ResourceKey<DamageType> WAVE = key("avatar_water_wave");
    public static final ResourceKey<DamageType> WATER_BLAST = key("avatar_water_blast");
    public static final ResourceKey<DamageType> FIREBALL = key("avatar_fire_fireball");
    public static final ResourceKey<DamageType> FLAMES = key("avatar_fire_flames");
    public static final ResourceKey<DamageType> FLOATING_BLOCK = key("avatar_earth_floating_block");
    public static final ResourceKey<DamageType> RAVINE = key("avatar_earth_ravine");
    public static final ResourceKey<DamageType> EARTHSPIKE = key("avatar_earth_spike");
    public static final ResourceKey<DamageType> ICE_SHARD = key("avatar_ice_shard");
    public static final ResourceKey<DamageType> SANDSTORM = key("avatar_sand_sandstorm");
    public static final ResourceKey<DamageType> LIGHTNING_SPEAR = key("avatar_lightning_spear");

    private AvatarDamageSource() {
    }

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(Avatar.MODID, name));
    }

    public static DamageSource create(Level level, ResourceKey<DamageType> typeKey, @Nullable Entity directEntity, @Nullable Entity causingEntity) {
        Holder<DamageType> holder = level.registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(typeKey);
        return new DamageSource(holder, directEntity, causingEntity);
    }

    public static DamageSource causeAirDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, AIR, direct, owner);
    }

    public static DamageSource causeAirbladeDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, AIRBLADE, direct, owner);
    }

    public static DamageSource causeWaterDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, WATER, direct, owner);
    }

    public static DamageSource causeWaterArcDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, WATER_ARC, direct, owner);
    }

    public static DamageSource causeWaveDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, WAVE, direct, owner);
    }

    public static DamageSource causeWaterCannonDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, WATER_BLAST, direct, owner);
    }

    public static DamageSource causeFireDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, FIRE, direct, owner);
    }

    public static DamageSource causeFireballDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, FIREBALL, direct, owner);
    }

    public static DamageSource causeFlamesDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, FLAMES, direct, owner);
    }

    public static DamageSource causeEarthDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, EARTH, direct, owner);
    }

    public static DamageSource causeFloatingBlockDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, FLOATING_BLOCK, direct, owner);
    }

    public static DamageSource causeRavineDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, RAVINE, direct, owner);
    }

    public static DamageSource causeEarthspikeDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, EARTHSPIKE, direct, owner);
    }

    public static DamageSource causeLightningDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, LIGHTNING, direct, owner);
    }

    public static DamageSource causeLightningSpearDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, LIGHTNING_SPEAR, direct, owner);
    }

    public static DamageSource causeCombustionDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, COMBUSTION, direct, owner);
    }

    public static DamageSource causeIceDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, ICE, direct, owner);
    }

    public static DamageSource causeIceShardDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, ICE_SHARD, direct, owner);
    }

    public static DamageSource causeSandDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, SAND, direct, owner);
    }

    public static DamageSource causeSandstormDamage(Level level, @Nullable Entity direct, @Nullable Entity owner) {
        return create(level, SANDSTORM, direct, owner);
    }

    public static boolean isAvatarDamageSource(DamageSource source) {
        return source.typeHolder().unwrapKey()
                .map(k -> k.location().getNamespace().equals(Avatar.MODID))
                .orElse(false);
    }

    private static boolean hasPrefix(DamageSource source, String prefix) {
        return source.typeHolder().unwrapKey()
                .map(k -> k.location().getNamespace().equals(Avatar.MODID) && k.location().getPath().startsWith(prefix))
                .orElse(false);
    }

    public static boolean isAirDamage(DamageSource source) {
        return hasPrefix(source, "avatar_air");
    }

    public static boolean isEarthDamage(DamageSource source) {
        return hasPrefix(source, "avatar_earth");
    }

    public static boolean isWaterDamage(DamageSource source) {
        return hasPrefix(source, "avatar_water");
    }

    public static boolean isFireDamage(DamageSource source) {
        return hasPrefix(source, "avatar_fire");
    }

    public static boolean isLightningDamage(DamageSource source) {
        return hasPrefix(source, "avatar_lightning");
    }

    public static boolean isCombustionDamage(DamageSource source) {
        return hasPrefix(source, "avatar_combustion");
    }

    public static boolean isIceDamage(DamageSource source) {
        return hasPrefix(source, "avatar_ice");
    }

    public static boolean isSandDamage(DamageSource source) {
        return hasPrefix(source, "avatar_sand");
    }

    public static String getNameFromBendingStyle(String elementName) {
        return switch (elementName.toLowerCase()) {
            case "firebending" -> "Fire";
            case "waterbending" -> "Water";
            case "earthbending" -> "Earth";
            case "airbending" -> "Air";
            case "lightningbending" -> "Lightning";
            case "sandbending" -> "Sand";
            case "icebending" -> "Ice";
            case "combustionbending" -> "Combustion";
            default -> "";
        };
    }
}
