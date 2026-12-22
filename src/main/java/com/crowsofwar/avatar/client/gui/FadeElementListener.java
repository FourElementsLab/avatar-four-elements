package com.crowsofwar.avatar.client.gui;

import com.crowsofwar.avatar.config.ConfigClient;
import com.crowsofwar.avatar.util.data.BendingData;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Tracks active-bending HUD visibility fade timer when the player switches bending elements.
 */
public final class FadeElementListener {
    private static final FadeElementListener INSTANCE = new FadeElementListener();
    private UUID lastBendingId;
    private int ticksSinceSwitch = 0;

    private FadeElementListener() {
    }

    public static FadeElementListener getInstance() {
        return INSTANCE;
    }

    public void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        BendingData data = BendingData.get(mc.player);
        UUID active = data != null ? data.getActiveBendingId() : null;
        if ((active != null && !active.equals(this.lastBendingId)) || (active == null && this.lastBendingId != null)) {
            this.lastBendingId = active;
            this.ticksSinceSwitch = 0;
        } else {
            this.ticksSinceSwitch++;
        }
    }

    public float getElementAlpha() {
        if (!ConfigClient.INSTANCE.shouldBendingMenuRender.get()) {
            return 0.0F;
        }
        float baseAlpha = ConfigClient.INSTANCE.bendingCycleAlpha.get().floatValue();
        if (!ConfigClient.INSTANCE.shouldBendingMenuDisappear.get()) {
            return baseAlpha;
        }
        int duration = ConfigClient.INSTANCE.bendingMenuDuration.get();
        if (this.ticksSinceSwitch <= duration) {
            return baseAlpha;
        }
        int fadeTicks = this.ticksSinceSwitch - duration;
        return Math.max(0.0F, baseAlpha * (1.0F - fadeTicks / 40.0F));
    }
}
