package com.crowsofwar.avatar.common;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.item.ItemElementalArmor;
import com.crowsofwar.avatar.item.ItemElementalArmor.ElementalSet;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Passive full-set bonuses for the 4 thematic Elemental Armor sets:
 * - Fire Armor: fire protection + -15% Chi cost on Firebending (and Fire sub-elements)
 * - Water Armor: +20% swim speed, cold/underwater empowerment + -15% Chi cost on Waterbending / Icebending
 * - Earth Armor: Knockback Resistance (built-in material) + extra defense + -15% Chi cost on Earthbending / Metalbending
 * - Air Armor: -30% fall damage, +10% movement speed + -15% Chi cost on Airbending
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class ElementalArmorHandler {
    private static final ResourceLocation AIR_SPEED_MOD_ID =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "air_armor_speed_bonus");

    private ElementalArmorHandler() {
    }

    @Nullable
    public static ElementalSet getFullSet(@Nullable LivingEntity entity) {
        if (entity == null) {
            return null;
        }
        ElementalSet matched = null;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (!(stack.getItem() instanceof ItemElementalArmor armor)) {
                return null;
            }
            if (matched == null) {
                matched = armor.getElementalSet();
            } else if (matched != armor.getElementalSet()) {
                return null;
            }
        }
        return matched;
    }

    /**
     * Returns 0.85F (-15% Chi cost) when the entity wears a full elemental set matching their active bending style.
     */
    public static float getChiCostMultiplier(@Nullable LivingEntity entity, @Nullable UUID activeBendingId) {
        if (entity == null || activeBendingId == null) {
            return 1.0F;
        }
        ElementalSet set = getFullSet(entity);
        if (set == null) {
            return 1.0F;
        }
        boolean matches = switch (set) {
            case FIRE -> BendingStyleIds.FIRE.equals(activeBendingId)
                    || BendingStyleIds.COMBUSTION.equals(activeBendingId)
                    || BendingStyleIds.LIGHTNING.equals(activeBendingId);
            case WATER -> BendingStyleIds.WATER.equals(activeBendingId)
                    || BendingStyleIds.ICE.equals(activeBendingId)
                    || BendingStyleIds.BLOOD.equals(activeBendingId);
            case EARTH -> BendingStyleIds.EARTH.equals(activeBendingId)
                    || BendingStyleIds.METAL.equals(activeBendingId)
                    || BendingStyleIds.SAND.equals(activeBendingId)
                    || BendingStyleIds.LAVA.equals(activeBendingId);
            case AIR -> BendingStyleIds.AIR.equals(activeBendingId)
                    || BendingStyleIds.SPIRIT.equals(activeBendingId);
        };
        return matches ? 0.85F : 1.0F;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || !player.isAlive()) {
            return;
        }
        ElementalSet fullSet = getFullSet(player);

        // Air Nomad Robes: +10% movement speed attribute modifier
        AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            boolean shouldHaveSpeed = fullSet == ElementalSet.AIR;
            boolean hasSpeed = speedAttr.hasModifier(AIR_SPEED_MOD_ID);
            if (shouldHaveSpeed && !hasSpeed) {
                speedAttr.addTransientModifier(new AttributeModifier(
                        AIR_SPEED_MOD_ID, 0.10, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                ));
            } else if (!shouldHaveSpeed && hasSpeed) {
                speedAttr.removeModifier(AIR_SPEED_MOD_ID);
            }
        }

        if (fullSet == null) {
            return;
        }

        // Water Tribe Armor: +20% swim speed boost in water + cold/underwater empowerment
        if (fullSet == ElementalSet.WATER) {
            if (player.isInWater()) {
                Vec3 vel = player.getDeltaMovement();
                double horizSq = vel.x * vel.x + vel.z * vel.z;
                if (horizSq > 1.0E-4 && horizSq < 0.22) {
                    player.setDeltaMovement(vel.x * 1.06, vel.y, vel.z * 1.06);
                    player.hurtMarked = true;
                }
            }
            if (player.tickCount % 20 == 0) {
                boolean coldOrWater = player.isInWaterOrRain()
                        || player.level().getBiome(player.blockPosition()).value().coldEnoughToSnow(player.blockPosition());
                if (player.isInWater()) {
                    player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 35, 0, true, false));
                }
                if (coldOrWater) {
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 35, 0, true, false));
                }
            }
        }

        if (player.tickCount % 20 != 0) {
            return;
        }

        // Fire Nation Warrior Armor: fire protection
        if (fullSet == ElementalSet.FIRE) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 45, 0, true, false));
        }

        // Earth Kingdom Armor: grounded extra defense
        if (fullSet == ElementalSet.EARTH && player.onGround()) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 35, 0, true, false));
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        ElementalSet fullSet = getFullSet(entity);
        if (fullSet == null) {
            return;
        }

        // Air Nomad Robes: -30% fall damage
        if (fullSet == ElementalSet.AIR && event.getSource().is(DamageTypes.FALL)) {
            event.setAmount(event.getAmount() * 0.70F);
        }

        // Fire Nation Warrior Armor: extra fire damage reduction (softened in Agni Kai duels so Fire vs Fire is winnable)
        if (fullSet == ElementalSet.FIRE && event.getSource().is(DamageTypeTags.IS_FIRE)) {
            if (AgniKaiDuelManager.isInDuel(entity.getUUID())) {
                event.setAmount(event.getAmount() * 0.80F);
            } else {
                event.setAmount(event.getAmount() * 0.40F);
                entity.clearFire();
            }
        }
    }
}
