package com.crowsofwar.avatar.entity.data;

import com.crowsofwar.avatar.bending.bending.earth.AbilityRavine;
import com.crowsofwar.avatar.bending.bending.earth.tickhandlers.EarthSpikeHandler;
import com.crowsofwar.avatar.entity.EntityOffensive;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public abstract class OffensiveBehaviour extends Behavior<EntityOffensive> {
    public static void register() {
        registerBehavior(Idle.class, Idle::new);
        registerBehavior(PlayerControlled.class, PlayerControlled::new);
        registerBehavior(Thrown.class, Thrown::new);
        registerBehavior(AbilityRavine.RavineBehaviour.class, AbilityRavine.RavineBehaviour::new);
        registerBehavior(EarthSpikeHandler.EarthspikeRavineBehaviour.class, EarthSpikeHandler.EarthspikeRavineBehaviour::new);
    }

    public static class Idle extends OffensiveBehaviour {
        @Override
        public Behavior<EntityOffensive> onUpdate(EntityOffensive entity) {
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

    public static class PlayerControlled extends OffensiveBehaviour {
        @Override
        public Behavior<EntityOffensive> onUpdate(EntityOffensive entity) {
            LivingEntity owner = entity.getOwner();
            if (owner == null || !owner.isAlive()) {
                return new Thrown();
            }
            Vec3 target = owner.getEyePosition().add(owner.getLookAngle().scale(2.5));
            entity.setVelocity(target.subtract(entity.position()).scale(0.5));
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

    public static class Thrown extends OffensiveBehaviour {
        @Override
        public Behavior<EntityOffensive> onUpdate(EntityOffensive entity) {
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
