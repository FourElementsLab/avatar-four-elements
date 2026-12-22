package com.crowsofwar.avatar.bending.bending;

import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.WorldCelestialEvents;
import com.crowsofwar.avatar.config.AbilityProperties;
import com.crowsofwar.avatar.config.AbilityPropertiesManager;
import com.crowsofwar.avatar.util.RaytraceResult;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import java.util.UUID;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

public abstract class Ability {
    public static final String CHI_COST = "chiCost";
    public static final String COOLDOWN = "cooldown";
    public static final String EXHAUSTION = "exhaustion";
    public static final String BURNOUT = "burnOut";
    public static final String BURNOUT_REGEN = "burnOutRecoverTick";
    public static final String XP_HIT = "xpOnHit";
    public static final String XP_USE = "xpOnUse";
    public static final String TIER = "tier";
    public static final String PERFORMANCE = "performanceAmount";
    public static final String FIRE_TIME = "fireTime";
    public static final String LIFETIME = "lifeTime";
    public static final String SIZE = "size";
    public static final String SPEED = "speed";
    public static final String KNOCKBACK = "knockback";
    public static final String CHI_HIT = "chiOnHit";
    public static final String DAMAGE = "damage";
    public static final String DURATION = "duration";
    public static final String CHARGE_TIME = "chargeTime";
    public static final String RADIUS = "radius";
    public static final String RANGE = "range";
    public static final String WATER_AMOUNT = "waterAmount";

    private final UUID bendingId;
    private final String name;
    private RaytraceResult.Info raytraceInfo = RaytraceResult.Info.NONE;
    private int baseTier = 1;
    private boolean buff = false;
    private boolean utility = false;
    private boolean silent = false;

    protected Ability(UUID bendingId, String name) {
        this.bendingId = bendingId;
        this.name = name;
    }

    public void init() {
    }

    public void postInit() {
    }

    public abstract void execute(AbilityContext ctx);

    public UUID getBendingId() {
        return this.bendingId;
    }

    @Nullable
    public BendingStyle getElement() {
        return BendingStyles.get(this.bendingId);
    }

    public String getName() {
        return this.name;
    }

    public int getBaseTier() {
        return this.baseTier;
    }

    protected void setBaseTier(int baseTier) {
        this.baseTier = baseTier;
    }

    public boolean isBuff() {
        return this.buff;
    }

    protected void setBuff(boolean buff) {
        this.buff = buff;
    }

    public boolean isUtility() {
        return this.utility;
    }

    protected void setUtility(boolean utility) {
        this.utility = utility;
    }

    public boolean isSilent() {
        return this.silent;
    }

    protected void setSilent(boolean silent) {
        this.silent = silent;
    }

    protected void requireRaytrace(double range, boolean raycastLiquids) {
        this.raytraceInfo = new RaytraceResult.Info(range, raycastLiquids);
    }

    public RaytraceResult.Info getRaytrace() {
        return this.raytraceInfo;
    }

    @Nullable
    public AbilityProperties getProperties() {
        return AbilityPropertiesManager.INSTANCE.get(this.name);
    }

    public float getProperty(String key, AbilityContext ctx, float defaultValue) {
        float val = this.getProperty(key, ctx.getAbilityData(), defaultValue);
        if (ctx != null && ctx.getWorld() != null) {
            val *= WorldCelestialEvents.getPropertyMultiplier(ctx.getWorld(), this.bendingId, key);
            if (DAMAGE.equals(key)) {
                val *= FireKarmaHandler.getDamageMultiplier(ctx.getBenderEntity(), this.bendingId);
            }
        }
        return val;
    }

    public float getProperty(String key, AbilityData data, float defaultValue) {
        AbilityProperties props = this.getProperties();
        float val = props != null ? props.getProperty(key, data, defaultValue) : defaultValue;
        return data.modify(key, val).floatValue();
    }

    public float getProperty(String key, AbilityContext ctx) {
        return this.getProperty(key, ctx, 0.0F);
    }

    public float getFloatProperty(String key, AbilityContext ctx, float defaultValue) {
        return this.getProperty(key, ctx, defaultValue);
    }

    public float getFloatProperty(String key, AbilityData data, float defaultValue) {
        return this.getProperty(key, data, defaultValue);
    }

    public int getIntProperty(String key, AbilityContext ctx, int defaultValue) {
        return Math.round(this.getProperty(key, ctx, defaultValue));
    }

    public int getIntProperty(String key, AbilityData data, int defaultValue) {
        return Math.round(this.getProperty(key, data, defaultValue));
    }

    public boolean getBooleanProperty(String key, AbilityContext ctx, boolean defaultValue) {
        return this.getBooleanProperty(key, ctx.getAbilityData(), defaultValue);
    }

    public boolean getBooleanProperty(String key, AbilityData data, boolean defaultValue) {
        AbilityProperties props = this.getProperties();
        return props != null ? props.getBooleanProperty(key, data, defaultValue) : defaultValue;
    }

    public float getChiCost(AbilityContext ctx) {
        float cost = this.getChiCost(ctx.getAbilityData());
        if (ctx != null && ctx.getWorld() != null) {
            cost *= WorldCelestialEvents.getChiCostMultiplier(ctx.getWorld(), this.bendingId);
            cost *= FireKarmaHandler.getChiCostMultiplier(ctx.getBenderEntity(), this.bendingId);
            if (ctx.wasAirMoistureUsed()) {
                cost *= 1.30F;
            }
        }
        return cost;
    }

    public float getChiCost(AbilityData data) {
        return this.getProperty(CHI_COST, data, 1.5F);
    }

    public int getCooldown(AbilityContext ctx) {
        return this.getCooldown(ctx.getAbilityData());
    }

    public int getCooldown(AbilityData data) {
        return this.getIntProperty(COOLDOWN, data, 20);
    }

    public float getExhaustion(AbilityData data) {
        float raw = this.getProperty(EXHAUSTION, data, 1.0F);
        if (raw <= 0.0F) {
            return 0.0F;
        }
        // Balanced hunger drain: ~9 standard casts or ~4-5 heavy casts per 1 hunger point (4.0 exhaustion)
        return Math.min(0.90F, raw * 0.22F);
    }

    public float getBurnOut(AbilityData data) {
        return this.getProperty(BURNOUT, data, 10.0F);
    }

    public int getCurrentTier(AbilityContext ctx) {
        return this.getCurrentTier(ctx.getAbilityData());
    }

    public int getCurrentTier(AbilityData data) {
        return Math.max(1, this.getIntProperty(TIER, data, this.baseTier));
    }

    public float powerModify(float val, AbilityData data) {
        return (float) (val * data.getDamageMult() * data.getXpModifier());
    }

    public BendingAi getAi(Mob entity, Bender bender) {
        return new DefaultAbilityAi(this, entity, bender);
    }
}
