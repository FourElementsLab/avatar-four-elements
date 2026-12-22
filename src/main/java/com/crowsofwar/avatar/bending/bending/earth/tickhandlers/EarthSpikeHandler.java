package com.crowsofwar.avatar.bending.bending.earth.tickhandlers;

import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.SourceInfo;
import com.crowsofwar.avatar.bending.bending.earth.AbilityEarthspikes;
import com.crowsofwar.avatar.bending.bending.earth.Earthbending;
import com.crowsofwar.avatar.entity.EntityEarthspike;
import com.crowsofwar.avatar.entity.EntityOffensive;
import com.crowsofwar.avatar.entity.EntityRavine;
import com.crowsofwar.avatar.entity.data.OffensiveBehaviour;
import com.crowsofwar.avatar.entity.mob.EntityBender;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.Raytrace;
import com.crowsofwar.avatar.util.RaytraceResult;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class EarthSpikeHandler extends TickHandler {
    public EarthSpikeHandler(int id) {
        super(id);
    }

    public static void spawnEarthspike(AbilityEarthspikes ability, LivingEntity owner, EntityRavine spawner) {
        if (owner == null || spawner == null) {
            return;
        }
        AbilityData abilityData = AbilityData.get(owner, ability.getName());
        Level level = owner.level();
        if (abilityData == null || level.isClientSide) {
            return;
        }

        float chiHit = ability.powerModify(ability.getProperty(Ability.CHI_HIT, abilityData, 1.5F), abilityData);
        float size = ability.powerModify(ability.getProperty(Ability.SIZE, abilityData, 1.0F) * 1.5F, abilityData);
        float damage = ability.powerModify(ability.getProperty(Ability.DAMAGE, abilityData, 4.0F), abilityData);
        float maxDamage = ability.powerModify(ability.getProperty("maxDamage", abilityData, 10.0F), abilityData);
        float maxSize = ability.powerModify(ability.getProperty("maxSize", abilityData, 1.75F) * 1.5F, abilityData);
        float knockback = ability.powerModify(ability.getProperty(Ability.KNOCKBACK, abilityData, 2.0F) / 4.0F, abilityData);
        int tier = ability.getCurrentTier(abilityData);
        float xp = ability.getProperty(Ability.XP_HIT, abilityData, 2.0F);

        float chargeMult = (float) Math.min(Math.max((double) spawner.tickCount / Math.max(1, spawner.getLifeTime()), 0.25), 0.75);
        chargeMult *= level.random.nextFloat() * 1.5F + 0.5F;
        damage = Math.min(damage * (0.75F + chargeMult / 2.0F), maxDamage);
        size = Math.min(size * (0.75F + chargeMult / 2.0F), maxSize);
        chiHit = chiHit * (0.75F + chargeMult / 2.0F);

        BlockPos belowPos = spawner.blockPosition().below();
        BlockState state = level.getBlockState(belowPos);
        if (Earthbending.isBendable(level, belowPos, state, 2)) {
            spawnSingleSpike(level, owner, ability, new Vec3(belowPos.getX() + 0.5, belowPos.getY() + 1.0, belowPos.getZ() + 0.5),
                    size, damage, knockback, chiHit, tier, xp, state);
        }
    }

    private static void spawnSingleSpike(
            Level level, LivingEntity owner, AbilityEarthspikes ability, Vec3 spawnPos,
            float size, float damage, float knockback, float chiHit, int tier, float xp, BlockState groundState) {
        EntityEarthspike spike = AvatarEntities.EARTHSPIKE.get().create(level);
        if (spike == null) {
            return;
        }
        spike.setOwner(owner);
        spike.setTier(tier);
        spike.setMaxEntitySize(size, size / 1.5F);
        spike.setEntitySize(0.05F, 0.05F);
        spike.setChiHit(chiHit);
        spike.setDamage(damage);
        spike.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        spike.setYRot(owner.getYRot());
        spike.setVelocity(Vec3.ZERO);
        spike.setLifeTime(Math.max(20, (int) (size * 30.0F)));
        spike.setAbilityName(ability.getName());
        spike.setPush(knockback);
        spike.setXp(xp);
        level.addFreshEntity(spike);

        level.playSound(null, BlockPos.containing(spawnPos), groundState.getSoundType(level, BlockPos.containing(spawnPos).below(), owner).getBreakSound(),
                SoundSource.PLAYERS, 1.0F, 0.85F);
        if (level instanceof ServerLevel serverLevel && !groundState.isAir()) {
            serverLevel.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, groundState),
                    spawnPos.x, spawnPos.y + 0.3, spawnPos.z,
                    18, 0.3, 0.3, 0.3, 0.1
            );
        }
    }

    @Override
    public boolean tick(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        Level level = ctx.getWorld();
        BendingData data = ctx.getData();
        AbilityData abilityData = data.getAbilityData("earth_spikes");
        AbilityEarthspikes ability = (AbilityEarthspikes) Abilities.get("earth_spikes");

        if (ability != null && level != null) {
            int range = Math.max(4, (int) ability.powerModify(ability.getProperty(Ability.RANGE, abilityData, 8.0F), abilityData));
            RaytraceResult raytrace = Raytrace.raytrace(level, entity.getEyePosition(), entity.getLookAngle(), range, false);
            BlockPos targetPos = raytrace.hitSomething() ? raytrace.getPos() : entity.blockPosition().below();

            BlockState state = level.getBlockState(targetPos);
            if (!Earthbending.isBendable(level, targetPos, state, 2)) {
                BlockPos below = targetPos.below();
                if (Earthbending.isBendable(level, below, level.getBlockState(below), 2)) {
                    targetPos = below;
                    state = level.getBlockState(below);
                }
            }

            if (Earthbending.isBendable(level, targetPos, state, 2)) {
                SourceInfo info = abilityData.getSourceInfo();
                info.setBlockPos(targetPos);
                info.setState(state);
                abilityData.incrementSourceTime();

                if (level instanceof ServerLevel serverLevel && entity.tickCount % 3 == 0) {
                    serverLevel.sendParticles(
                            new BlockParticleOption(ParticleTypes.BLOCK, state),
                            targetPos.getX() + 0.5, targetPos.getY() + 1.05, targetPos.getZ() + 0.5,
                            4, 0.25, 0.05, 0.25, 0.04
                    );
                }
            } else {
                abilityData.setSourceTime(0);
            }
        }

        return !data.hasStatusControl(StatusControlController.RELEASE_EARTH_SPIKE);
    }

    @Override
    public void onRemoved(BendingContext ctx) {
        super.onRemoved(ctx);
        Level level = ctx.getWorld();
        Bender bender = ctx.getBender();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide) {
            return;
        }
        AbilityEarthspikes ability = (AbilityEarthspikes) Abilities.get("earth_spikes");
        AbilityData abilityData = AbilityData.get(entity, "earth_spikes");
        if (ability == null || abilityData == null) {
            return;
        }

        int chargeTime = Math.max(10, (int) ability.powerModify(ability.getProperty(Ability.CHARGE_TIME, abilityData, 40.0F), abilityData));
        int cooldown = ability.getCooldown(abilityData);
        float chiCost = ability.getChiCost(abilityData);
        float exhaustion = ability.getExhaustion(abilityData);
        float burnout = ability.getBurnOut(abilityData);
        float chiHit = ability.powerModify(ability.getProperty(Ability.CHI_HIT, abilityData, 1.5F), abilityData);
        float size = ability.powerModify(ability.getProperty(Ability.SIZE, abilityData, 1.0F) * 1.5F, abilityData);
        float damage = ability.powerModify(ability.getProperty(Ability.DAMAGE, abilityData, 4.0F), abilityData);
        float maxDamage = ability.powerModify(ability.getProperty("maxDamage", abilityData, 10.0F), abilityData);
        float maxSize = ability.powerModify(ability.getProperty("maxSize", abilityData, 1.75F) * 1.5F, abilityData);
        float knockback = ability.powerModify(ability.getProperty(Ability.KNOCKBACK, abilityData, 2.0F) / 4.0F, abilityData);
        float radius = ability.powerModify(ability.getProperty(Ability.RADIUS, abilityData, 2.5F), abilityData);
        int range = Math.max(5, (int) ability.powerModify(ability.getProperty(Ability.RANGE, abilityData, 8.0F), abilityData));
        int tier = ability.getCurrentTier(abilityData);
        float xp = ability.getProperty(Ability.XP_HIT, abilityData, 2.0F);

        int chargedTime = Math.min(Math.max(1, abilityData.getSourceTime()), chargeTime);
        float chargeMult = (float) chargedTime / chargeTime;

        if (bender.isCreativeMode()) {
            cooldown = 0;
            burnout = 0.0F;
            chiCost = 0.0F;
            exhaustion = 0.0F;
        } else if (entity instanceof EntityBender) {
            chiCost = 0.0F;
        }

        if (abilityData.getAbilityCooldown(entity) <= 0 && bender.consumeChi(chiCost)) {
            BlockPos sourcePos = abilityData.getSourceInfo().getBlockPos();
            BlockState state = abilityData.getSourceBlock();
            if (!Earthbending.isBendable(level, sourcePos, state, 2)) {
                sourcePos = entity.blockPosition().below();
                state = level.getBlockState(sourcePos);
            }

            if (Earthbending.isBendable(level, sourcePos, state, 2)) {
                damage = Math.min(damage * (1.0F + chargeMult / 2.0F), maxDamage);
                size = Math.min(size * (0.75F + chargeMult / 2.0F), maxSize);
                chiHit = chiHit * (1.0F + chargeMult / 2.0F);

                Vec3 realPos = new Vec3(sourcePos.getX() + 0.5, sourcePos.getY() + 1.0, sourcePos.getZ() + 0.5);

                if (!ability.getBooleanProperty(AbilityEarthspikes.SPREAD_CIRCULAR, abilityData, false)) {
                    spawnSingleSpike(level, entity, ability, realPos, size, damage, knockback, chiHit, tier, xp, state);
                } else {
                    for (int a = 0; a < 8; a++) {
                        double angle = Math.toRadians(a * 45.0);
                        double ox = Math.sin(angle) * radius;
                        double oz = Math.cos(angle) * radius;
                        BlockPos ringBelow = BlockPos.containing(realPos.x + ox, realPos.y - 1.0, realPos.z + oz);
                        BlockState ringState = level.getBlockState(ringBelow);
                        if (Earthbending.isBendable(level, ringBelow, ringState, 2)) {
                            spawnSingleSpike(level, entity, ability, new Vec3(ringBelow.getX() + 0.5, ringBelow.getY() + 1.0, ringBelow.getZ() + 0.5),
                                    size, damage, knockback, chiHit, tier, xp, ringState);
                        }
                    }
                }

                if (ability.getBooleanProperty(AbilityEarthspikes.TRACE_SPIKES, abilityData, false)) {
                    EntityRavine spawner = AvatarEntities.RAVINE.get().create(level);
                    if (spawner != null) {
                        Vec3 flatLook = new Vec3(entity.getLookAngle().x, 0.0, entity.getLookAngle().z);
                        if (flatLook.lengthSqr() < 1.0E-4) {
                            flatLook = new Vec3(0.0, 0.0, 1.0);
                        } else {
                            flatLook = flatLook.normalize();
                        }
                        spawner.setOwner(entity);
                        spawner.setPos(entity.getX() + flatLook.x, entity.getY(), entity.getZ() + flatLook.z);
                        spawner.setTier(tier);
                        spawner.setEntitySize(0.25F, 0.25F);
                        spawner.setPush(0.0F);
                        spawner.setDamage(0.0F);
                        spawner.setAbilityName(ability.getName());
                        spawner.setVelocity(flatLook.scale(Math.max(0.4, range / 20.0)));
                        spawner.setLifeTime(range * 5);
                        spawner.setDistance(range);
                        spawner.setBehaviour(new EarthspikeRavineBehaviour());
                        level.addFreshEntity(spawner);
                    }
                }

                abilityData.setAbilityCooldown(cooldown);
                if (entity instanceof Player player) {
                    player.causeFoodExhaustion(exhaustion);
                }
                abilityData.addBurnout(burnout);
            } else {
                bender.sendMessage("avatar.earthSourceFail");
                level.playSound(null, entity.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.6F, 0.5F);
            }
        }

        abilityData.setRegenBurnout(true);
        abilityData.clearSourceTime();
        abilityData.clearSourceBlock();
    }

    public static class EarthspikeRavineBehaviour extends OffensiveBehaviour {
        @Override
        public OffensiveBehaviour onUpdate(EntityOffensive entity) {
            if (entity instanceof EntityRavine ravine && !ravine.level().isClientSide) {
                int frequency = Math.max(2, 5 - (int) Math.min(ravine.velocity().length() * 2.0, 3.0));
                if (ravine.tickCount % frequency == 0 && "earth_spikes".equals(ravine.getAbilityName())) {
                    Ability a = Abilities.get("earth_spikes");
                    if (a instanceof AbilityEarthspikes spikes) {
                        EarthSpikeHandler.spawnEarthspike(spikes, ravine.getOwner(), ravine);
                    }
                }
            }
            return this;
        }

        @Override
        public void fromBytes(FriendlyByteBuf buf) {
        }

        @Override
        public void toBytes(FriendlyByteBuf buf) {
        }

        @Override
        public void load(CompoundTag nbt) {
        }

        @Override
        public void save(CompoundTag nbt) {
        }
    }
}
