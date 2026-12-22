package com.crowsofwar.avatar.item;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Sky Bison Whistle: calls the player's nearest tamed Sky Bison in loaded chunks
 * (or within a 256-block radius), clears its sitting state, and commands it to fly to the player.
 */
public class ItemBisonWhistle extends Item {
    private static final double SEARCH_RADIUS = 256.0;
    private static final int COOLDOWN_TICKS = 40;

    public ItemBisonWhistle(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // High-pitched melodic whistle sound audible to nearby players
        level.playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.NOTE_BLOCK_FLUTE.value(),
                SoundSource.PLAYERS,
                1.1F,
                1.75F
        );
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            EntitySkyBison nearest = findNearestOwnedBison(serverLevel, player);
            if (nearest != null) {
                nearest.callToOwner(player);
                serverLevel.sendParticles(
                        ParticleTypes.NOTE,
                        player.getX(), player.getY() + 2.0, player.getZ(),
                        4, 0.35, 0.25, 0.35, 0.0
                );
                player.displayClientMessage(Component.translatable("avatar.bison.whistle.called"), true);
            } else {
                player.displayClientMessage(Component.translatable("avatar.bison.whistle.not_found"), true);
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static EntitySkyBison findNearestOwnedBison(ServerLevel level, Player player) {
        UUID ownerId = player.getUUID();
        AABB box = player.getBoundingBox().inflate(SEARCH_RADIUS);
        List<EntitySkyBison> nearby = level.getEntitiesOfClass(
                EntitySkyBison.class,
                box,
                bison -> bison.isAlive() && bison.isTamed() && ownerId.equals(bison.getOwnerUUID())
        );

        EntitySkyBison best = null;
        double bestDistSqr = Double.MAX_VALUE;
        for (EntitySkyBison bison : nearby) {
            double d = bison.distanceToSqr(player);
            if (d < bestDistSqr) {
                bestDistSqr = d;
                best = bison;
            }
        }
        if (best != null) {
            return best;
        }

        // Fallback: check any loaded chunks in the same dimension in case the bison is slightly past SEARCH_RADIUS
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof EntitySkyBison bison
                    && bison.isAlive()
                    && bison.isTamed()
                    && ownerId.equals(bison.getOwnerUUID())) {
                double d = bison.distanceToSqr(player);
                if (d < bestDistSqr) {
                    bestDistSqr = d;
                    best = bison;
                }
            }
        }
        return best;
    }
}
