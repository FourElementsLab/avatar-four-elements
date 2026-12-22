package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.mob.EntitySpiritBody;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public class EntityAirBubble extends EntityShield {
    private boolean allowWater = true;
    private float chiPerSecond = 0.55F;
    private static final EntityDataAccessor<Boolean> SYNC_HOVER =
            SynchedEntityData.defineId(EntityAirBubble.class, EntityDataSerializers.BOOLEAN);

    public EntityAirBubble(EntityType<? extends EntityAirBubble> type, Level level) {
        super(type, level);
        this.setAbilityName("air_bubble");
        this.setElement(BendingStyleIds.AIR);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_HOVER, false);
    }

    /**
     * Real shield protection: absorb incoming damage directed at the owner into the Air Bubble's HP,
     * push melee attackers back with a crisp wind burst, and shatter cleanly when depleted.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onOwnerIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !(victim.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        LivingEntity lookupOwner = victim;
        if (victim instanceof EntitySpiritBody spiritBody && spiritBody.getOwnerUUID() != null) {
            Player ownerPlayer = serverLevel.getServer().getPlayerList().getPlayer(spiritBody.getOwnerUUID());
            if (ownerPlayer != null) {
                lookupOwner = ownerPlayer;
            }
        }
        final LivingEntity resolvedOwner = lookupOwner;
        EntityAirBubble bubble = AvatarEntity.lookupControlledEntity(serverLevel, EntityAirBubble.class, resolvedOwner);
        if (bubble == null || bubble.isRemoved()) {
            // Also check near the physical body in case spirit flew > 64 blocks or across chunks
            List<EntityAirBubble> nearBody = serverLevel.getEntitiesOfClass(
                    EntityAirBubble.class,
                    victim.getBoundingBox().inflate(4.0),
                    b -> b.getOwner() == resolvedOwner
            );
            bubble = nearBody.isEmpty() ? null : nearBody.get(0);
        }
        if (bubble == null || bubble.isRemoved()) {
            return;
        }

        float dmg = event.getAmount();
        if (dmg <= 0.0F) {
            return;
        }

        // Push back melee attacker on shield impact
        Entity attacker = source.getEntity();
        if (attacker instanceof LivingEntity livingAttacker && attacker != victim) {
            Vec3 away = attacker.position().subtract(victim.position());
            Vec3 horiz = new Vec3(away.x, 0.0, away.z);
            if (horiz.lengthSqr() > 1.0E-4) {
                horiz = horiz.normalize();
                livingAttacker.setDeltaMovement(livingAttacker.getDeltaMovement().add(horiz.x * 0.75, 0.28, horiz.z * 0.75));
                livingAttacker.hurtMarked = true;
            }
        }

        serverLevel.sendParticles(AvatarParticles.AIR.get(), victim.getX(), victim.getY() + 1.0, victim.getZ(), 14, 0.65, 0.65, 0.65, 0.14);
        serverLevel.sendParticles(ParticleTypes.CLOUD, victim.getX(), victim.getY() + 1.0, victim.getZ(), 8, 0.55, 0.55, 0.55, 0.08);
        serverLevel.playSound(null, victim.blockPosition(), SoundEvents.WIND_CHARGE_THROW, SoundSource.PLAYERS, 0.9F, 1.35F);

        // Unbreakable tier (maxHealth < 0) blocks damage completely
        if (bubble.getMaxHealth() < 0.0F) {
            event.setCanceled(true);
            return;
        }

        float remaining = bubble.getHealth() - dmg;
        if (remaining > 0.0F) {
            bubble.setHealth(remaining);
            event.setCanceled(true);
        } else {
            // Shield absorbs its remaining HP and shatters dramatically
            float overflow = Math.max(0.0F, -remaining);
            if (overflow <= 0.25F) {
                event.setCanceled(true);
            } else {
                event.setAmount(overflow);
            }
            serverLevel.sendParticles(ParticleTypes.CLOUD, victim.getX(), victim.getY() + 1.0, victim.getZ(), 24, 1.0, 0.8, 1.0, 0.16);
            serverLevel.playSound(null, victim.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.0F, 0.9F);
            bubble.discard();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isRemoved()) {
            return;
        }
        LivingEntity owner = this.getOwner();
        if (this.level().isClientSide) {
            // Smooth client-side slow-fall when Level 4-2 hover is active (zero server rubber-banding!)
            if (this.isHover() && owner != null && !owner.onGround() && owner.getDeltaMovement().y < -0.08) {
                Vec3 vel = owner.getDeltaMovement();
                owner.setDeltaMovement(vel.x, Math.max(vel.y * 0.72, -0.14), vel.z);
                owner.fallDistance = 0.0F;
            }
            if (this.tickCount % 2 == 0) {
                double angle = (this.tickCount * 0.35) + this.random.nextDouble() * 0.8;
                double radius = this.getShieldSize() * 0.92;
                double elev = -0.3 + this.random.nextDouble() * 1.5;
                double px = this.getX() + Math.cos(angle) * radius;
                double py = this.getY() + 0.9 + elev * (radius * 0.35);
                double pz = this.getZ() + Math.sin(angle) * radius;
                this.level().addParticle(ParticleTypes.CLOUD, px, py, pz, -Math.sin(angle) * 0.03, 0.015, Math.cos(angle) * 0.03);
            }
            return;
        }

        if (owner == null) {
            return;
        }

        // Drain upkeep chi smoothly (skip in Creative); collapse dome if chi runs out
        BendingData data = BendingData.get(owner);
        if (data != null && this.chiPerSecond > 0.0F && !(owner instanceof Player p && p.isCreative())) {
            float tickCost = this.chiPerSecond / 20.0F;
            if (!data.chi().consumeChi(tickCost)) {
                this.level().playSound(null, this.blockPosition(), SoundEvents.BREEZE_IDLE_AIR, SoundSource.PLAYERS, 0.7F, 0.8F);
                this.discard();
                return;
            }
        }

        // Underwater air pocket protection
        if (this.allowWater && owner.isUnderWater() && owner.getAirSupply() < owner.getMaxAirSupply()) {
            owner.setAirSupply(owner.getMaxAirSupply());
        }

        // Prevent fall damage while hover is active (vertical velocity handled smoothly on client)
        if (this.isHover() && !owner.onGround() && owner.getDeltaMovement().y < 0.0) {
            owner.fallDistance = 0.0F;
        }

        float radius = this.getShieldSize();
        Vec3 center = new Vec3(this.getX(), this.getY() + owner.getBbHeight() * 0.5, this.getZ());
        List<Entity> nearby = this.level().getEntities(this, this.getBoundingBox().inflate(radius * 0.75 + 0.5));
        for (Entity other : nearby) {
            if (other == owner || other instanceof EntityShield) {
                continue;
            }
            if (other instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID())) {
                continue;
            }
            Vec3 otherCenter = new Vec3(other.getX(), other.getY() + other.getBbHeight() * 0.5, other.getZ());
            Vec3 away = otherCenter.subtract(center);
            double dist = away.length();
            if (dist > radius + 0.45) {
                continue;
            }
            Vec3 dir = dist > 1.0E-4 ? away.normalize() : new Vec3(0.0, 0.5, 0.0);
            if (other instanceof Projectile proj && proj.getOwner() != owner) {
                double speed = Math.max(0.95, proj.getDeltaMovement().length());
                proj.setDeltaMovement(dir.scale(speed));
                proj.hurtMarked = true;
            } else if (other instanceof AvatarEntity ae && ae.getOwner() != owner) {
                double speed = Math.max(0.85, ae.getDeltaMovement().length());
                ae.setDeltaMovement(dir.scale(speed));
                ae.hurtMarked = true;
            } else if (other instanceof LivingEntity living && this.tickCount % 3 == 0 && DamageUtils.isDamageable(owner, living)) {
                living.push(dir.x * 0.55, 0.16, dir.z * 0.55);
                living.hurtMarked = true;
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        cleanupOwnerControls();
        super.remove(reason);
    }

    private void cleanupOwnerControls() {
        if (this.level().isClientSide) {
            return;
        }
        LivingEntity owner = this.getOwner();
        if (owner == null) {
            return;
        }
        BendingData data = BendingData.get(owner);
        if (data != null) {
            boolean removedExpand = data.hasStatusControl(StatusControlController.BUBBLE_EXPAND);
            boolean removedContract = data.hasStatusControl(StatusControlController.BUBBLE_CONTRACT);
            if (removedExpand) {
                data.removeStatusControl(StatusControlController.BUBBLE_EXPAND);
            }
            if (removedContract) {
                data.removeStatusControl(StatusControlController.BUBBLE_CONTRACT);
            }
            if (removedExpand || removedContract) {
                var dirty = data.consumeDirtyCategories();
                if (!dirty.isEmpty()) {
                    AvatarNetwork.sendToPlayersTrackingEntityAndSelf(owner, PacketCPlayerData.of(owner.getUUID(), data, dirty));
                }
            }
        }
    }

    public boolean doesAllowWater() {
        return this.allowWater;
    }

    public void setAllowWater(boolean allowWater) {
        this.allowWater = allowWater;
    }

    public float getChiPerSecond() {
        return this.chiPerSecond;
    }

    public void setChiPerSecond(float chiPerSecond) {
        this.chiPerSecond = Math.max(0.0F, chiPerSecond);
    }

    public boolean isHover() {
        return this.entityData.get(SYNC_HOVER);
    }

    public void setHover(boolean hover) {
        this.entityData.set(SYNC_HOVER, hover);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("AllowWater")) {
            this.allowWater = tag.getBoolean("AllowWater");
        }
        if (tag.contains("ChiPerSecond")) {
            this.chiPerSecond = tag.getFloat("ChiPerSecond");
        }
        if (tag.contains("Hover")) {
            this.setHover(tag.getBoolean("Hover"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("AllowWater", this.allowWater);
        tag.putFloat("ChiPerSecond", this.chiPerSecond);
        tag.putBoolean("Hover", this.isHover());
    }
}
