package com.crowsofwar.avatar.bending.bending.metal;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.Raytrace;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityDisarm extends Ability {
    public AbilityDisarm() {
        super(Metalbending.ID, "disarm");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        Entity targetEntity = Raytrace.getTargetEntity(entity, 14.0, e -> e instanceof LivingEntity);
        if (!(targetEntity instanceof LivingEntity target)) {
            return;
        }
        boolean disarmed = tryDisarmHand(level, entity, target, InteractionHand.MAIN_HAND)
                || tryDisarmHand(level, entity, target, InteractionHand.OFF_HAND);

        if (!disarmed && isWearingMetalArmor(target)) {
            Vec3 push = target.position().subtract(entity.position());
            Vec3 dir = push.lengthSqr() > 1.0E-4 ? push.normalize() : entity.getLookAngle();
            target.push(dir.x * 1.6, 0.55, dir.z * 1.6);
            target.hurtMarked = true;
            DamageUtils.attackEntity(entity, target, AvatarDamageSource.causeEarthDamage(level, entity, entity), 3.0F, 15, "disarm", 2.0F);
            disarmed = true;
        }

        if (disarmed) {
            level.playSound(null, target.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.8F, 1.4F);
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(), 12, 0.35, 0.4, 0.35, 0.08);
            }
        }
    }

    private static boolean tryDisarmHand(Level level, LivingEntity bender, LivingEntity target, InteractionHand hand) {
        ItemStack stack = target.getItemInHand(hand);
        if (stack.isEmpty() || !isMetalWeaponOrShield(stack)) {
            return false;
        }
        ItemStack dropped = stack.copy();
        target.setItemInHand(hand, ItemStack.EMPTY);
        ItemEntity itemEntity = new ItemEntity(level, target.getX(), target.getEyeY() - 0.2, target.getZ(), dropped);
        itemEntity.setPickUpDelay(35);
        Vec3 away = target.position().subtract(bender.position());
        Vec3 dir = away.lengthSqr() > 1.0E-4 ? away.normalize() : bender.getLookAngle();
        itemEntity.setDeltaMovement(dir.x * 0.45, 0.35, dir.z * 0.45);
        level.addFreshEntity(itemEntity);
        return true;
    }

    private static boolean isMetalWeaponOrShield(ItemStack stack) {
        if (stack.is(Items.SHIELD) || stack.is(Items.MACE) || stack.is(Items.TRIDENT)) {
            return true;
        }
        if (stack.getItem() instanceof TieredItem tiered) {
            return tiered.getTier() == Tiers.IRON || tiered.getTier() == Tiers.NETHERITE || tiered.getTier() == Tiers.GOLD;
        }
        return false;
    }

    private static boolean isWearingMetalArmor(LivingEntity target) {
        for (ItemStack armor : target.getArmorSlots()) {
            if (armor.getItem() instanceof ArmorItem armorItem) {
                if (armorItem.getMaterial().is(ArmorMaterials.IRON)
                        || armorItem.getMaterial().is(ArmorMaterials.CHAIN)
                        || armorItem.getMaterial().is(ArmorMaterials.NETHERITE)
                        || armorItem.getMaterial().is(ArmorMaterials.GOLD)) {
                    return true;
                }
            }
        }
        return false;
    }
}
