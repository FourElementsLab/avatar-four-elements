package com.crowsofwar.avatar.bending.bending;

import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.DataCategory;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public class BattlePerformanceScore {
    public static final double SCORE_MOD_SMALL = 16.0;
    public static final double SCORE_MOD_MEDIUM = 30.0;
    public static final double SCORE_MOD_LARGE = 50.0;

    private final BendingData data;
    private double score;

    public BattlePerformanceScore(BendingData data) {
        this(data, 0.0);
    }

    public BattlePerformanceScore(BendingData data, double score) {
        this.data = data;
        this.score = score;
    }

    public static void addScore(LivingEntity entity, int amount) {
        BendingData bendingData = BendingData.getFromEntity(entity);
        if (bendingData != null) {
            bendingData.getPerformance().modifyScore(amount);
        }
    }

    public static void addSmallScore(LivingEntity entity) {
        BendingData bendingData = BendingData.getFromEntity(entity);
        if (bendingData != null) {
            bendingData.getPerformance().modifyScore(SCORE_MOD_SMALL);
        }
    }

    public static void addMediumScore(LivingEntity entity) {
        BendingData bendingData = BendingData.getFromEntity(entity);
        if (bendingData != null) {
            bendingData.getPerformance().modifyScore(SCORE_MOD_MEDIUM);
        }
    }

    public static void addLargeScore(LivingEntity entity) {
        BendingData bendingData = BendingData.getFromEntity(entity);
        if (bendingData != null) {
            bendingData.getPerformance().modifyScore(SCORE_MOD_LARGE);
        }
    }

    private static double getScoreChangePerSecond(double currentScore) {
        double k = 3333.3333333333335;
        return -Math.signum(currentScore) * (currentScore * currentScore + k) / k;
    }

    public void update() {
        double changePerSecond = getScoreChangePerSecond(this.score);
        if (FireKarmaHandler.getFireColor(this.data) == FireColor.GOLDEN) {
            // Dragon Fire (Ran & Shaw): slower positive decay and faster recovery from negative score
            changePerSecond *= (this.score >= 0.0 ? 0.55 : 1.65);
        }
        this.setScore(Mth.clamp(this.score + (changePerSecond / 20.0), -500.0, 500.0));
    }

    public void modifyScore(double amount) {
        double adjusted = amount;
        if (adjusted > 0.0 && FireKarmaHandler.getFireColor(this.data) == FireColor.GOLDEN) {
            adjusted *= 1.35;
        }
        this.setScore(Mth.clamp(this.score + adjusted, -500.0, 500.0));
    }

    public double getScore() {
        return this.score;
    }

    public void setScore(double score) {
        if (this.score != score) {
            this.score = score;
            this.data.save(DataCategory.PERFORMANCE);
        }
    }
}
