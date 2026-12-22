package com.crowsofwar.avatar.util.data;

import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.network.FriendlyByteBuf;

public abstract class TickHandler {
    private final int id;

    protected TickHandler(int id) {
        this.id = id;
        TickHandlerController.register(id, this);
    }

    public abstract boolean tick(BendingContext ctx);

    public void onAdded(BendingContext ctx) {
    }

    public void onRemoved(BendingContext ctx) {
    }

    public int id() {
        return this.id;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.id);
    }
}
