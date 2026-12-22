package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.config.ConfigGlider;
import com.crowsofwar.avatar.item.ItemGlider;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.glider.PacketCSyncGliderDataToClient;
import com.crowsofwar.avatar.network.packets.glider.PacketCUpdateClientTarget;
import com.crowsofwar.avatar.registry.AvatarDataComponents;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.GliderData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Handles Airbender Glider flight physics on both client and server (ported from GliderPlayerHelper).
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class GliderPhysicsHandler {
    private GliderPhysicsHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        GliderData gliderData = GliderData.get(player);
        ItemStack held = player.getMainHandItem();

        boolean validGlider = held.getItem() instanceof ItemGlider gliderItem && !gliderItem.isBroken(held);
        if (!validGlider) {
            if (gliderData.isGliderDeployed() || gliderData.isPlayerGliding()) {
                gliderData.setGliderDeployed(false);
                gliderData.setPlayerGliding(false);
                syncGlider(player, gliderData);
            }
            return;
        }

        ItemGlider glider = (ItemGlider) held.getItem();
        if (!gliderData.isGliderDeployed()) {
            if (gliderData.isPlayerGliding()) {
                gliderData.setPlayerGliding(false);
                syncGlider(player, gliderData);
            }
            return;
        }

        boolean shouldGlide = !player.onGround() && !player.isInWater() && !player.getAbilities().flying && !player.isPassenger();
        if (gliderData.isPlayerGliding() != shouldGlide) {
            gliderData.setPlayerGliding(shouldGlide);
            syncGlider(player, gliderData);
        }

        if (!shouldGlide) {
            return;
        }

        // Apply gliding physics (runs on client for responsive movement and server for fall safety)
        BendingData bending = BendingData.get(player);
        boolean isAirbender = bending != null && bending.hasBendingId(BendingStyleIds.AIR);

        Vec3 vel = player.getDeltaMovement();
        Vec3 look = player.getLookAngle();

        double vx = vel.x;
        double vy = vel.y;
        double vz = vel.z;

        if (isAirbender) {
            float pitchDeg = player.getXRot();
            float speed = player.isShiftKeyDown() ? glider.getMaxSpeed() * 1.45F : Mth.lerp(0.5F, glider.getMinSpeed(), glider.getMaxSpeed());
            float elevationBoost = Mth.clamp(1.0F - (Math.abs(pitchDeg) - 45.0F) / 45.0F, 0.0F, 1.0F);
            float pitchRad = (float) Math.toRadians(-(pitchDeg - glider.getPitchOffset() * elevationBoost));
            float yawRad = (float) Math.toRadians(-player.getYRot()) - Mth.PI;

            float vxz = -Mth.cos(pitchRad);
            float dirY = Mth.sin(pitchRad);
            float dirZ = Mth.cos(yawRad);
            float dirX = Mth.sin(yawRad);

            vx += dirX * vxz * speed;
            vy += dirY * speed + glider.getYBoost() * (pitchDeg > 0.0F ? elevationBoost : 1.0F);
            vz += dirZ * vxz * speed;

            // Gentle glide cap & air resistance
            double airRes = glider.getAirResistance();
            vx *= airRes;
            vz *= airRes;
        } else {
            double targetSpeed = player.isShiftKeyDown() ? 0.65 : 0.48;
            vx += (look.x * 0.1 + (look.x * targetSpeed - vx) * 0.35);
            vz += (look.z * 0.1 + (look.z * targetSpeed - vz) * 0.35);
        }

        // Apply fall reduction so player descends slowly
        if (vy < 0.0) {
            vy *= glider.getFallReduction();
            if (vy < -0.18 && !player.isShiftKeyDown()) {
                vy = -0.18;
            }
        }

        // Thermal uplift from fire/lava/campfire below
        if (ConfigGlider.INSTANCE.heatUpdraftEnabled.get()) {
            vy += computeThermalUpdraft(player.level(), player.blockPosition());
        }

        // Cap max horizontal speed
        double horizSpeed = Math.hypot(vx, vz);
        double maxHoriz = glider.isMaster() ? 1.15 : 0.85;
        if (horizSpeed > maxHoriz) {
            double scale = maxHoriz / horizSpeed;
            vx *= scale;
            vz *= scale;
        }

        player.setDeltaMovement(vx, vy, vz);
        player.resetFallDistance();

        // Durability drain on server
        if (!player.level().isClientSide
                && !player.isCreative()
                && ConfigGlider.INSTANCE.durabilityEnabled.get()) {
            int interval = Math.max(20, ConfigGlider.INSTANCE.durabilityTimeframe.get());
            if (player.tickCount % interval == 0) {
                int dmg = ConfigGlider.INSTANCE.durabilityPerUse.get();
                if (dmg > 0) {
                    held.hurtAndBreak(dmg, player, EquipmentSlot.MAINHAND);
                    if (glider.isBroken(held)) {
                        gliderData.setGliderDeployed(false);
                        gliderData.setPlayerGliding(false);
                        held.set(AvatarDataComponents.GLIDER_DEPLOYED.get(), false);
                        syncGlider(player, gliderData);
                    }
                }
            }
        }
    }

    private static double computeThermalUpdraft(Level level, BlockPos pos) {
        for (int i = 1; i <= 15; i++) {
            BlockPos scan = pos.below(i);
            Block block = level.getBlockState(scan).getBlock();
            if (block == Blocks.FIRE || block == Blocks.SOUL_FIRE || block == Blocks.LAVA || block == Blocks.CAMPFIRE || block == Blocks.SOUL_CAMPFIRE) {
                return Math.max(0.02, 0.14 - i * 0.008);
            }
            if (!level.getBlockState(scan).isAir()) {
                break;
            }
        }
        return 0.0;
    }

    private static void syncGlider(Player player, GliderData gliderData) {
        if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
            AvatarNetwork.sendToPlayer(sp, PacketCSyncGliderDataToClient.fromGliderData(gliderData));
            AvatarNetwork.sendToPlayersTrackingEntityAndSelf(sp, new PacketCUpdateClientTarget(sp, gliderData.isPlayerGliding()));
        }
    }
}
