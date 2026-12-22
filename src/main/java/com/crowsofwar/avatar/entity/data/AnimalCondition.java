package com.crowsofwar.avatar.entity.data;

import net.minecraft.nbt.CompoundTag;

public class AnimalCondition {
    private float foodPoints;
    private float maxFoodPoints;
    private int ageTicks;
    private int domestication;

    public AnimalCondition(float maxFoodPoints) {
        this.maxFoodPoints = maxFoodPoints;
        this.foodPoints = maxFoodPoints;
        this.ageTicks = 0;
        this.domestication = 0;
    }

    public float getFoodPoints() {
        return this.foodPoints;
    }

    public void setFoodPoints(float foodPoints) {
        this.foodPoints = Math.max(0.0F, Math.min(this.maxFoodPoints, foodPoints));
    }

    public void addFoodPoints(float amount) {
        this.setFoodPoints(this.foodPoints + amount);
    }

    public float getMaxFoodPoints() {
        return this.maxFoodPoints;
    }

    public int getAgeTicks() {
        return this.ageTicks;
    }

    public void setAgeTicks(int ageTicks) {
        this.ageTicks = Math.max(0, ageTicks);
    }

    public int getDomestication() {
        return this.domestication;
    }

    public void setDomestication(int domestication) {
        this.domestication = Math.max(0, domestication);
    }

    public void onUpdate() {
        this.ageTicks++;
    }

    public void writeToNbt(CompoundTag nbt) {
        nbt.putFloat("FoodPoints", this.foodPoints);
        nbt.putFloat("MaxFoodPoints", this.maxFoodPoints);
        nbt.putInt("AgeTicks", this.ageTicks);
        nbt.putInt("Domestication", this.domestication);
    }

    public void readFromNbt(CompoundTag nbt) {
        if (nbt.contains("MaxFoodPoints")) {
            this.maxFoodPoints = nbt.getFloat("MaxFoodPoints");
        }
        this.foodPoints = nbt.contains("FoodPoints") ? nbt.getFloat("FoodPoints") : this.maxFoodPoints;
        this.ageTicks = nbt.getInt("AgeTicks");
        this.domestication = nbt.getInt("Domestication");
    }
}
