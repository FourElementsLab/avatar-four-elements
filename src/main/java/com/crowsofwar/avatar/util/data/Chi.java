package com.crowsofwar.avatar.util.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public class Chi {
    private static final String TAG_CHI_DATA = "ChiData";

    private final BendingData data;
    private float max;
    private float total;
    private float availableMark;

    public Chi(BendingData data) {
        this.data = data;
        this.max = 20.0F;
        this.total = 10.0F;
        this.availableMark = 8.0F;
    }

    public float getTotalChi() {
        return this.total;
    }

    public void setTotalChi(float total) {
        this.total = total;
        this.save();
    }

    public void changeTotalChi(float amount) {
        float prev = this.total;
        if (this.total + amount > this.max) {
            this.total = this.max;
        } else if (this.total + amount < 0.0F) {
            this.total = 0.0F;
        } else {
            this.total += amount;
        }

        this.availableMark += (this.total - prev);
        if (Math.abs(this.availableMark) > this.total) {
            this.availableMark = 0.0F;
        }

        this.save();
    }

    public float getMaxChi() {
        return this.max;
    }

    public void setMaxChi(float max) {
        this.max = max;
        if (max < this.total) {
            this.total = max;
        }
        this.save();
    }

    public float getAvailableChi() {
        return this.total - this.availableMark;
    }

    public void setAvailableChi(float available) {
        if (available > this.total) {
            available = this.total;
        }
        this.availableMark = this.total - available;
        this.save();
    }

    public void changeAvailableChi(float amount) {
        this.setAvailableChi(this.getAvailableChi() + amount);
    }

    public float getAvailableMaxChi() {
        return this.max - this.availableMark;
    }

    public boolean consumeChi(float amount) {
        float available = this.getAvailableChi();
        if (available >= amount) {
            this.changeTotalChi(-amount);
            this.changeAvailableChi(-amount);
            return true;
        }
        return false;
    }

    private void save() {
        this.checkConsistency();
        this.data.save(DataCategory.CHI);
    }

    private void checkConsistency() {
        if (this.total < 0.0F) {
            this.total = 0.0F;
        }
        if (this.total > this.max) {
            this.total = this.max;
        }
        if (this.availableMark > this.total) {
            this.availableMark = this.total;
        }
        if (this.availableMark < 0.0F) {
            this.availableMark = 0.0F;
        }
    }

    public void readFromNbt(CompoundTag compound) {
        CompoundTag nbt = compound.getCompound(TAG_CHI_DATA);
        this.max = nbt.getFloat("Max");
        this.total = nbt.getFloat("Current");
        this.availableMark = nbt.getFloat("AvailableMark");
        if (this.max == 0.0F) {
            this.max = 20.0F;
            this.total = 10.0F;
            this.availableMark = 8.0F;
        }
        this.checkConsistency();
    }

    public void writeToNbt(CompoundTag compound) {
        CompoundTag nbt = new CompoundTag();
        nbt.putFloat("Max", this.max);
        nbt.putFloat("Current", this.total);
        nbt.putFloat("AvailableMark", this.availableMark);
        compound.put(TAG_CHI_DATA, nbt);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeFloat(this.max);
        buf.writeFloat(this.total);
        buf.writeFloat(this.availableMark);
    }

    public void fromBytes(FriendlyByteBuf buf) {
        this.max = buf.readFloat();
        this.total = buf.readFloat();
        this.availableMark = buf.readFloat();
        this.checkConsistency();
    }
}
