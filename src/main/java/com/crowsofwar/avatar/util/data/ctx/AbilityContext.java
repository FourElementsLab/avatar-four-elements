package com.crowsofwar.avatar.util.data.ctx;

import com.crowsofwar.avatar.bending.bending.SourceInfo;
import com.crowsofwar.avatar.util.RaytraceResult;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.BendingData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class AbilityContext extends BendingContext {
    private final String abilityName;
    private final double powerRating;
    private final boolean switchPath;

    public AbilityContext(
            BendingData data,
            @Nullable RaytraceResult raytrace,
            String abilityName,
            LivingEntity entity,
            double powerRating,
            boolean switchPath
    ) {
        super(data, entity, raytrace);
        this.abilityName = abilityName;
        this.powerRating = powerRating;
        this.switchPath = switchPath;
    }

    public AbilityContext(
            BendingData data,
            LivingEntity entity,
            Bender bender,
            @Nullable RaytraceResult raytrace,
            String abilityName,
            double powerRating,
            boolean switchPath
    ) {
        super(data, entity, bender, raytrace);
        this.abilityName = abilityName;
        this.powerRating = powerRating;
        this.switchPath = switchPath;
    }

    public String getAbilityName() {
        return this.abilityName;
    }

    public AbilityData getAbilityData() {
        return this.getData().getAbilityData(this.abilityName);
    }

    public int getLevel() {
        return this.getAbilityData().getLevel();
    }

    public AbilityData.AbilityTreePath getPath() {
        return this.getAbilityData().getPath();
    }

    public AbilityData.AbilityTreePath getDynamicPath() {
        AbilityData.AbilityTreePath currentPath = this.getPath();
        if (this.switchPath) {
            if (currentPath == AbilityData.AbilityTreePath.FIRST) {
                return AbilityData.AbilityTreePath.SECOND;
            }
            if (currentPath == AbilityData.AbilityTreePath.SECOND) {
                return AbilityData.AbilityTreePath.FIRST;
            }
            return AbilityData.AbilityTreePath.MAIN;
        }
        return currentPath;
    }

    public boolean isMasterLevel(AbilityData.AbilityTreePath path) {
        return this.getLevel() == AbilityData.MAX_LEVEL && this.getPath() == path;
    }

    public boolean isDynamicMasterLevel(AbilityData.AbilityTreePath path) {
        return this.getLevel() == AbilityData.MAX_LEVEL && this.getDynamicPath() == path;
    }

    public double getPowerRating() {
        return this.powerRating;
    }

    public double getPowerRatingDamageMod() {
        return this.getAbilityData().getDamageMult();
    }

    public boolean shouldSwitchPath() {
        return this.switchPath;
    }

    private boolean allowsAirMoisture() {
        return !"water_skate".equals(this.abilityName) && !"wave".equals(this.abilityName);
    }

    @Override
    public boolean consumeWater(int amount) {
        return consumeWater(amount, allowsAirMoisture());
    }

    @Override
    public boolean consumeWater(int amount, boolean allowAirMoisture) {
        Level level = this.getWorld();
        LivingEntity entity = this.getBenderEntity();
        if (level != null && entity instanceof Player player && player.isCreative()) {
            Vec3 eyeLook = entity.getEyePosition().add(entity.getLookAngle());
            BlockPos pos = BlockPos.containing(eyeLook);
            this.getAbilityData().setSourceInfo(new SourceInfo(level.getBlockState(pos), level, pos));
            return true;
        }
        return super.consumeWater(amount, allowAirMoisture && allowsAirMoisture());
    }
}
