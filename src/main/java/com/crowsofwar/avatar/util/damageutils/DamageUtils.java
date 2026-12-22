package com.crowsofwar.avatar.util.damageutils;

import com.crowsofwar.avatar.bending.bending.BattlePerformanceScore;
import com.crowsofwar.avatar.util.data.AbilityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

public final class DamageUtils {
    private DamageUtils() {
    }

    public static void attackEntity(
            LivingEntity attacker,
            Entity hit,
            DamageSource source,
            float damage,
            int performance,
            String abilityName,
            float xp
    ) {
        if (hit == null || attacker == null || abilityName == null) {
            return;
        }
        boolean damaged = hit.hurt(source, damage);
        AbilityData data = AbilityData.get(attacker, abilityName);
        if (data != null) {
            if (!damaged && hit instanceof EnderDragon dragon) {
                dragon.hurt(dragon.head, source, damage);
                BattlePerformanceScore.addScore(attacker, performance);
                data.addXp(xp);
            } else if (hit instanceof LivingEntity && damaged) {
                BattlePerformanceScore.addScore(attacker, performance);
                data.addXp(xp);
            }
        }
    }

    public static boolean isValidTarget(Entity attacker, Entity target) {
        if (attacker == null || target == null || attacker == target) {
            return false;
        }
        if (attacker instanceof LivingEntity) {
            if (attacker.getTeam() != null && attacker.getTeam() == target.getTeam()) {
                return false;
            }
            return target.isPickable() || target instanceof LivingEntity;
        }
        return false;
    }

    public static boolean isDamageable(Entity attacker, Entity target) {
        return (isValidTarget(attacker, target) && target.isAttackable()) || target instanceof EndCrystal;
    }
}
