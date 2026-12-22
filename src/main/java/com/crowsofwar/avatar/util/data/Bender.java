package com.crowsofwar.avatar.util.data;

import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.RaytraceResult;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import com.crowsofwar.avatar.util.data.ctx.PlayerBender;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

public abstract class Bender {
    protected final WallJumpManager wallJumpManager = new WallJumpManager(this);

    @Nullable
    public static Bender get(@Nullable LivingEntity entity) {
        if (entity == null || entity instanceof FakePlayer) {
            return null;
        }
        if (entity instanceof Player player) {
            return new PlayerBender(player);
        }
        return new BenderEntityComponent(entity);
    }

    public static boolean isBenderSupported(@Nullable LivingEntity entity) {
        return entity != null && !(entity instanceof FakePlayer);
    }

    public abstract LivingEntity getEntity();

    public abstract BendingData getData();

    public abstract boolean isCreativeMode();

    public abstract boolean isFlying();

    public abstract boolean consumeWaterLevel(int amount);

    public abstract BenderInfo getInfo();

    public Level getLevel() {
        return this.getEntity().level();
    }

    public WallJumpManager getWallJumpManager() {
        return this.wallJumpManager;
    }

    public boolean consumeChi(float amount) {
        if (this.getLevel().isClientSide) {
            return true;
        }
        if (this.isCreativeMode()) {
            return true;
        }
        return this.getData().chi().consumeChi(amount);
    }

    public void sendMessage(String messageKey) {
        // Overridden by PlayerBender to send HUD error messages to players
    }

    public double calcPowerRating(UUID bendingId) {
        PowerRatingManager manager = this.getData().getPowerRatingManager(bendingId);
        if (manager == null) {
            return 0.0;
        }
        return manager.getRating(new BendingContext(this.getData(), this.getEntity(), this, RaytraceResult.EMPTY));
    }

    public void onUpdate() {
        BendingData data = this.getData();
        BendingContext ctx = new BendingContext(data, this.getEntity(), this, RaytraceResult.EMPTY);

        if (!this.getLevel().isClientSide) {
            for (AbilityData abilityData : data.getAllAbilityData()) {
                if (abilityData.getAbilityCooldown() > 0) {
                    abilityData.decrementCooldown();
                }
                if (abilityData.shouldRegenBurnout() && abilityData.getBurnOut() > 0.0F) {
                    Ability ability = Abilities.get(abilityData.getAbilityName());
                    float recover = ability != null
                            ? ability.getProperty(Ability.BURNOUT_REGEN, abilityData, 0.25F)
                            : 0.25F;
                    abilityData.setBurnOut(abilityData.getBurnOut() - Math.max(0.05F, recover));
                }
            }
        }

        for (PowerRatingManager manager : data.getPowerRatingManagers()) {
            manager.tickModifiers(ctx);
        }

        for (TickHandler handler : data.getAllTickHandlers()) {
            int duration = data.getTickHandlerDuration(handler);
            data.setTickHandlerDuration(handler, duration + 1);
            if (handler.tick(ctx)) {
                data.removeTickHandler(handler, ctx);
            }
        }

        data.getPerformance().update();
    }
}
