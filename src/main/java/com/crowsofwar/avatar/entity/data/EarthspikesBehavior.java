package com.crowsofwar.avatar.entity.data;

import com.crowsofwar.avatar.entity.EntityEarthspike;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public abstract class EarthspikesBehavior extends Behavior<EntityEarthspike> {
    public static void register() {
        registerBehavior(Rising.class, Rising::new);
        registerBehavior(Idle.class, Idle::new);
        registerBehavior(Retracting.class, Retracting::new);
    }

    public static class Rising extends EarthspikesBehavior {
        private int ticks = 0;

        @Override
        public Behavior<EntityEarthspike> onUpdate(EntityEarthspike entity) {
            this.ticks++;
            return this.ticks >= 8 ? new Idle() : this;
        }

        @Override
        public void fromBytes(FriendlyByteBuf buf) {
            this.ticks = buf.readVarInt();
        }

        @Override
        public void toBytes(FriendlyByteBuf buf) {
            buf.writeVarInt(this.ticks);
        }

        @Override
        public void load(CompoundTag nbt) {
            this.ticks = nbt.getInt("Ticks");
        }

        @Override
        public void save(CompoundTag nbt) {
            nbt.putInt("Ticks", this.ticks);
        }
    }

    public static class Idle extends EarthspikesBehavior {
        private int ticks = 0;

        @Override
        public Behavior<EntityEarthspike> onUpdate(EntityEarthspike entity) {
            this.ticks++;
            return this.ticks >= 40 ? new Retracting() : this;
        }

        @Override
        public void fromBytes(FriendlyByteBuf buf) {
            this.ticks = buf.readVarInt();
        }

        @Override
        public void toBytes(FriendlyByteBuf buf) {
            buf.writeVarInt(this.ticks);
        }

        @Override
        public void load(CompoundTag nbt) {
            this.ticks = nbt.getInt("Ticks");
        }

        @Override
        public void save(CompoundTag nbt) {
            nbt.putInt("Ticks", this.ticks);
        }
    }

    public static class Retracting extends EarthspikesBehavior {
        private int ticks = 0;

        @Override
        public Behavior<EntityEarthspike> onUpdate(EntityEarthspike entity) {
            this.ticks++;
            if (this.ticks >= 10 && !entity.level().isClientSide) {
                entity.discard();
            }
            return this;
        }

        @Override
        public void fromBytes(FriendlyByteBuf buf) {
            this.ticks = buf.readVarInt();
        }

        @Override
        public void toBytes(FriendlyByteBuf buf) {
            buf.writeVarInt(this.ticks);
        }

        @Override
        public void load(CompoundTag nbt) {
            this.ticks = nbt.getInt("Ticks");
        }

        @Override
        public void save(CompoundTag nbt) {
            nbt.putInt("Ticks", this.ticks);
        }
    }
}
