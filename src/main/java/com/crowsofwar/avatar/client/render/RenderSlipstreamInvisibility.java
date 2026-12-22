package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/**
 * Hides living entities while Slipstream invisibility buff is active.
 */
public final class RenderSlipstreamInvisibility {
    private static final RenderSlipstreamInvisibility INSTANCE = new RenderSlipstreamInvisibility();

    private RenderSlipstreamInvisibility() {
    }

    public static RenderSlipstreamInvisibility getInstance() {
        return INSTANCE;
    }

    public void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        BendingData data = BendingData.getFromEntity(entity);
        if (data != null && TickHandlerController.SLIPSTREAM_WALK_HANDLER != null
                && data.hasTickHandler(TickHandlerController.SLIPSTREAM_WALK_HANDLER)
                && entity.isInvisible()) {
            event.setCanceled(true);
        }
    }
}
