package com.crowsofwar.avatar.bending.bending.lightning;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.blood.BloodDrainHandler;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityAvatarLightning;
import com.crowsofwar.avatar.entity.EntityLightningArc;
import com.crowsofwar.avatar.entity.EntityLightningSpear;
import com.crowsofwar.avatar.entity.data.LightningSpearBehavior;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class LightningDeflectHandler {
    private static final String NBT_PASSIVE_ROLLED = "AvatarPassiveLightningRolled";
    private static final float PASSIVE_REDIRECT_CHANCE = 0.60F;

    private LightningDeflectHandler() {
    }

    public static boolean hasPassiveLightningRedirect(LivingEntity entity) {
        if (entity == null || BloodDrainHandler.isBendingBlocked(entity)) {
            return false;
        }
        BendingData data = BendingData.getFromEntity(entity);
        if (data == null) {
            return false;
        }
        AbilityData ad = data.getAbilityData("lightning_redirect");
        return ad != null && !ad.isLocked() && ad.getLevel() >= 3
                && ad.getPath() == AbilityData.AbilityTreePath.SECOND;
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        if (!hasPassiveLightningRedirect(player)) {
            return;
        }
        AABB box = player.getBoundingBox().inflate(4.5);
        List<AvatarEntity> projectiles = player.level().getEntitiesOfClass(
                AvatarEntity.class,
                box,
                e -> e.getOwner() != player
                        && !e.getPersistentData().getBoolean(NBT_PASSIVE_ROLLED)
                        && (e instanceof EntityLightningArc || e instanceof EntityLightningSpear || e instanceof EntityAvatarLightning)
        );
        List<LightningBolt> vanillaBolts = player.level().getEntitiesOfClass(
                LightningBolt.class,
                box,
                b -> !b.getPersistentData().getBoolean(NBT_PASSIVE_ROLLED)
        );
        if (projectiles.isEmpty() && vanillaBolts.isEmpty()) {
            return;
        }

        Vec3 look = player.getLookAngle().normalize();
        Vec3 spawnPos = player.getEyePosition().add(look.scale(1.2));
        boolean redirectedAny = false;

        for (AvatarEntity proj : projectiles) {
            proj.getPersistentData().putBoolean(NBT_PASSIVE_ROLLED, true);
            if (player.getRandom().nextFloat() < PASSIVE_REDIRECT_CHANCE) {
                redirectSingleEntity(player, proj, spawnPos, look);
                redirectedAny = true;
            }
        }
        for (LightningBolt bolt : vanillaBolts) {
            bolt.getPersistentData().putBoolean(NBT_PASSIVE_ROLLED, true);
            if (player.getRandom().nextFloat() < PASSIVE_REDIRECT_CHANCE) {
                bolt.discard();
                fireRedirectedArc(player, spawnPos, look, 12.0F);
                redirectedAny = true;
            }
        }

        if (redirectedAny) {
            onRedirectSuccess(player, spawnPos);
        }
    }

    @SubscribeEvent
    public static void onIncomingLightningDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        if (!hasPassiveLightningRedirect(player)) {
            return;
        }
        boolean isLightning = AvatarDamageSource.isLightningDamage(event.getSource())
                || event.getSource().is(DamageTypes.LIGHTNING_BOLT);
        if (!isLightning || event.getSource().getEntity() == player) {
            return;
        }
        Entity direct = event.getSource().getDirectEntity();
        if (direct != null) {
            if (direct.getPersistentData().getBoolean(NBT_PASSIVE_ROLLED)) {
                return; // Already rolled on approach and failed the 60% check
            }
            direct.getPersistentData().putBoolean(NBT_PASSIVE_ROLLED, true);
        }
        if (player.getRandom().nextFloat() < PASSIVE_REDIRECT_CHANCE) {
            event.setCanceled(true);
            Vec3 look = player.getLookAngle().normalize();
            Vec3 spawnPos = player.getEyePosition().add(look.scale(1.2));
            fireRedirectedArc(player, spawnPos, look, Math.max(10.0F, event.getAmount() * 1.25F));
            onRedirectSuccess(player, spawnPos);
        }
    }

    public static boolean deflectNearbyLightning(LivingEntity bender, double radius) {
        AABB box = bender.getBoundingBox().inflate(radius);
        List<AvatarEntity> projectiles = bender.level().getEntitiesOfClass(
                AvatarEntity.class,
                box,
                e -> (e.getOwner() != bender || e.getController() == bender)
                        && (e instanceof EntityLightningArc || e instanceof EntityLightningSpear || e instanceof EntityAvatarLightning)
        );
        List<LightningBolt> vanillaBolts = bender.level().getEntitiesOfClass(LightningBolt.class, box);

        if (projectiles.isEmpty() && vanillaBolts.isEmpty()) {
            return false;
        }

        Vec3 look = bender.getLookAngle().normalize();
        Vec3 spawnPos = bender.getEyePosition().add(look.scale(1.2));
        boolean redirectedAny = false;

        for (AvatarEntity entity : projectiles) {
            redirectSingleEntity(bender, entity, spawnPos, look);
            redirectedAny = true;
        }

        for (Entity vanillaBolt : vanillaBolts) {
            vanillaBolt.discard();
            fireRedirectedArc(bender, spawnPos, look, 12.0F);
            redirectedAny = true;
        }

        if (redirectedAny) {
            onRedirectSuccess(bender, spawnPos);
        }
        return redirectedAny;
    }

    private static void redirectSingleEntity(LivingEntity bender, AvatarEntity entity, Vec3 spawnPos, Vec3 look) {
        if (entity instanceof EntityAvatarLightning bolt) {
            float dmg = Math.max(10.0F, bolt.getDamage() * 1.35F);
            bolt.discard();
            fireRedirectedArc(bender, spawnPos, look, dmg);
            return;
        }
        double speed = Math.max(2.2, entity.velocity().length() * 1.2);
        entity.setOwner(bender);
        entity.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        if (entity instanceof EntityLightningArc arc) {
            arc.setDamage(Math.max(8.0F, arc.getDamage() * 1.35F));
            arc.setSizeMultiplier(Math.max(1.2F, arc.getSizeMultiplier()));
            arc.resetForRedirect();
        } else if (entity instanceof EntityLightningSpear spear) {
            spear.tickCount = 0;
            spear.noPhysics = false;
            spear.setDamage(Math.max(8.0F, spear.getDamage() * 1.35F));
            spear.setSpearBehavior(new LightningSpearBehavior.Thrown());
        }
        entity.setVelocity(look.scale(speed));
        entity.updateRotationFromVelocity(look.scale(speed));
    }

    private static void onRedirectSuccess(LivingEntity bender, Vec3 spawnPos) {
        BendingData data = BendingData.getFromEntity(bender);
        if (data != null) {
            AbilityData redirectData = data.getAbilityData("lightning_redirect");
            if (redirectData != null) {
                Ability redirectAbility = Abilities.get("lightning_redirect");
                float xp = redirectAbility != null ? redirectAbility.getProperty(Ability.XP_USE, redirectData, 4.0F) : 4.0F;
                redirectData.addXp(xp);
            }
        }
        if (bender.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, spawnPos.x, spawnPos.y, spawnPos.z, 18, 0.35, 0.35, 0.35, 0.14);
            serverLevel.playSound(null, bender.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.9F, 1.25F);
        }
    }

    private static void fireRedirectedArc(LivingEntity bender, Vec3 spawnPos, Vec3 look, float damage) {
        EntityLightningArc arc = AvatarEntities.LIGHTNING_ARC.get().create(bender.level());
        if (arc == null) {
            return;
        }
        arc.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        arc.setOwner(bender);
        arc.setDamage(damage);
        arc.setSizeMultiplier(1.3F);
        arc.setLifeTime(45);
        arc.setCreatedByRedirection(true);
        arc.setAbilityName("lightning_redirect");
        arc.setVelocity(look.scale(2.4));
        bender.level().addFreshEntity(arc);
    }
}
