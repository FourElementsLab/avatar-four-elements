package com.crowsofwar.avatar.client;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketSBisonInventory;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.client.event.InputEvent;

/**
 * Intercepts the player inventory key when riding an owned Sky Bison to open the Bison Chest GUI.
 */
public final class AvatarInventoryOverride {
    private static final AvatarInventoryOverride INSTANCE = new AvatarInventoryOverride();

    private AvatarInventoryOverride() {
    }

    public static AvatarInventoryOverride getInstance() {
        return INSTANCE;
    }

    public void onKeyInput(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) {
            return;
        }
        KeyMapping invKey = mc.options.keyInventory;
        if (invKey.isDown() && player.getVehicle() instanceof EntitySkyBison bison) {
            if (player.getUUID().equals(bison.getOwnerUUID()) || player.isCreative()) {
                AvatarNetwork.sendToServer(new PacketSBisonInventory());
                invKey.consumeClick();
            }
        }
    }
}
