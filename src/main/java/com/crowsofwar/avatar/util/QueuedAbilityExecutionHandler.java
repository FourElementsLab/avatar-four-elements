package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class QueuedAbilityExecutionHandler {
    private static final List<QueuedAbilityExecution> QUEUED = new ArrayList<>();

    private QueuedAbilityExecutionHandler() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel)) {
            return;
        }
        Iterator<QueuedAbilityExecution> iterator = QUEUED.iterator();
        while (iterator.hasNext()) {
            QueuedAbilityExecution queued = iterator.next();
            if (!queued.entity.isAlive()) {
                iterator.remove();
                continue;
            }
            queued.ticks--;
            if (queued.ticks <= 0
                    && queued.data.getAbilityData(queued.abilityName).getAbilityCooldown() == 0
                    && queued.data.getMiscData().getCanUseAbilities()) {
                AbilityContext ctx = new AbilityContext(
                        queued.data,
                        queued.raytrace,
                        queued.abilityName,
                        queued.entity,
                        queued.powerRating,
                        queued.switchPath
                );
                queued.executor.accept(ctx);
                iterator.remove();
            }
        }
    }

    public static void queueAbilityExecution(
            LivingEntity entity,
            BendingData data,
            String abilityName,
            RaytraceResult raytrace,
            double powerRating,
            boolean switchPath,
            Consumer<AbilityContext> executor
    ) {
        int ticks = data.getAbilityData(abilityName).getAbilityCooldown();
        QUEUED.add(new QueuedAbilityExecution(ticks, entity, data, abilityName, raytrace, powerRating, switchPath, executor));
    }

    private static final class QueuedAbilityExecution {
        private final LivingEntity entity;
        private final BendingData data;
        private final String abilityName;
        private final RaytraceResult raytrace;
        private final double powerRating;
        private final boolean switchPath;
        private final Consumer<AbilityContext> executor;
        private int ticks;

        private QueuedAbilityExecution(
                int ticks,
                LivingEntity entity,
                BendingData data,
                String abilityName,
                RaytraceResult raytrace,
                double powerRating,
                boolean switchPath,
                Consumer<AbilityContext> executor
        ) {
            this.ticks = ticks;
            this.entity = entity;
            this.data = data;
            this.abilityName = abilityName;
            this.raytrace = raytrace;
            this.powerRating = powerRating;
            this.switchPath = switchPath;
            this.executor = executor;
        }
    }
}
