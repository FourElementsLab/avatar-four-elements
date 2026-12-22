package com.crowsofwar.avatar.bending.bending.spirit;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.mob.EntitySpiritBody;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Astral Projection handler:
 * - Spawns a real meditating EntitySpiritBody (with the player's skin, HP, name, and armor) that mobs target and attack.
 * - Keeps the player in their normal GameType (NOT Spectator), enforcing free flight + noPhysics on client and server.
 * - Blocks breaking/placing blocks, interacting, attacking, and picking up items while projecting.
 * - Enforces a 64-block max tether distance from EntitySpiritBody.
 * - Immediately snaps the player back and removes EntitySpiritBody on toggle, chi/time expiry,
 *   ANY damage to EntitySpiritBody, logout, death, or dimension change.
 */
@EventBusSubscriber(modid = Avatar.MODID)
public class SpiritProjectionHandler extends TickHandler {
    private static final double MAX_DISTANCE = 64.0;
    private static final double INITIAL_AGGRO_RADIUS = 24.0;
    private static final DustParticleOptions SPIRIT_DUST = new DustParticleOptions(new Vector3f(0.32F, 0.90F, 1.0F), 1.35F);

    private record ProjectionState(
            ServerLevel bodyLevel,
            UUID bodyEntityId,
            Vec3 bodyPos,
            float yRot,
            float xRot,
            boolean prevMayFly,
            boolean prevFlying,
            float prevFlySpeed,
            int maxTicks
    ) {
    }

    private static final Map<UUID, ProjectionState> ACTIVE = new ConcurrentHashMap<>();

    public SpiritProjectionHandler(int id) {
        super(id);
    }

    public static boolean isProjecting(Player player) {
        if (player == null) {
            return false;
        }
        if (ACTIVE.containsKey(player.getUUID())) {
            return true;
        }
        if (player.level().isClientSide) {
            BendingData data = BendingData.getFromEntity(player);
            return data != null && data.getMiscData().isSpiritProjecting();
        }
        return false;
    }

    public static boolean isProjecting(UUID playerId) {
        return playerId != null && ACTIVE.containsKey(playerId);
    }

    @Nullable
    public static EntitySpiritBody getSpiritBody(UUID playerId) {
        ProjectionState state = ACTIVE.get(playerId);
        if (state == null || state.bodyEntityId() == null) {
            return null;
        }
        Entity entity = state.bodyLevel().getEntity(state.bodyEntityId());
        if (entity instanceof EntitySpiritBody body && body.isAlive()) {
            return body;
        }
        return null;
    }

    public static void startProjection(ServerPlayer player, int maxTicks) {
        ServerLevel level = player.serverLevel();
        Vec3 startPos = player.position();
        float yRot = player.getYRot();
        float xRot = player.getXRot();

        // Spawn real meditating EntitySpiritBody at player's coordinates
        EntitySpiritBody body = AvatarEntities.SPIRIT_BODY.get().create(level);
        UUID bodyId = null;
        if (body != null) {
            body.moveTo(startPos.x, startPos.y, startPos.z, yRot, 0.0F);
            body.setYBodyRot(yRot);
            body.setYHeadRot(yRot);
            body.setOwnerUUID(player.getUUID());
            body.setCustomName(player.getDisplayName());
            body.setCustomNameVisible(false);
            body.setInvulnerable(false);

            AttributeInstance maxHpAttr = body.getAttribute(Attributes.MAX_HEALTH);
            if (maxHpAttr != null) {
                maxHpAttr.setBaseValue(Math.max(1.0, player.getMaxHealth()));
            }
            body.setHealth(Math.max(1.0F, Math.min(body.getMaxHealth(), player.getHealth())));

            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR
                        || slot == EquipmentSlot.MAINHAND
                        || slot == EquipmentSlot.OFFHAND) {
                    body.setItemSlot(slot, player.getItemBySlot(slot).copy());
                    body.setDropChance(slot, 0.0F);
                }
            }
            level.addFreshEntity(body);
            bodyId = body.getUUID();
            Avatar.LOGGER.info("[AvatarAstral] Spawned EntitySpiritBody {} for player {} at ({}, {}, {}) hp={}/{}",
                    bodyId, player.getName().getString(),
                    String.format("%.1f", startPos.x), String.format("%.1f", startPos.y), String.format("%.1f", startPos.z),
                    String.format("%.1f", body.getHealth()), String.format("%.1f", body.getMaxHealth()));
        }

        boolean prevMayFly = player.getAbilities().mayfly;
        boolean prevFlying = player.getAbilities().flying;
        float prevFlySpeed = player.getAbilities().getFlyingSpeed();

        ACTIVE.put(player.getUUID(), new ProjectionState(
                level, bodyId, startPos, yRot, xRot, prevMayFly, prevFlying, prevFlySpeed, maxTicks
        ));

        // Enter spirit form without GameType.SPECTATOR
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.getAbilities().setFlyingSpeed(0.065F);
        player.onUpdateAbilities();
        player.noPhysics = true;
        player.setNoGravity(true);
        player.setInvisible(true);
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, maxTicks + 40, 0, false, false));
        player.setDeltaMovement(0.0, 0.35, 0.0);
        player.hurtMarked = true;

        // Sync spiritProjecting state to client so player.noPhysics works smoothly on client side
        BendingData data = BendingData.getFromEntity(player);
        if (data != null) {
            data.getMiscData().setSpiritProjecting(true);
            AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, PacketCPlayerData.full(player.getUUID(), data));
        }

        // Immediately redirect nearby mobs targeting this player (or idle hostiles within 24 blocks) onto the physical body
        if (body != null) {
            for (Mob mob : level.getEntitiesOfClass(Mob.class, body.getBoundingBox().inflate(INITIAL_AGGRO_RADIUS))) {
                if (mob == body || !mob.isAlive()) {
                    continue;
                }
                if (mob.getTarget() == player || (mob instanceof Enemy && mob.getTarget() == null)) {
                    mob.setTarget(body);
                    mob.getNavigation().moveTo(body, 1.0);
                    Avatar.LOGGER.info("[AvatarAstral] Redirected mob {} onto EntitySpiritBody on projection start",
                            mob.getType().toShortString());
                }
            }
        }

        level.sendParticles(ParticleTypes.FLASH, startPos.x, startPos.y + 1.0, startPos.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(SPIRIT_DUST, startPos.x, startPos.y + 1.0, startPos.z, 24, 0.45, 0.65, 0.45, 0.06);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.85F, 1.4F);
    }

    public static void endProjection(ServerPlayer player, BendingData data) {
        endProjection(player, data, false, "normal");
    }

    private static void endProjection(ServerPlayer player, BendingData data, boolean forcedByHit, String reason) {
        ProjectionState state = ACTIVE.remove(player.getUUID());
        if (state == null) {
            return;
        }
        Vec3 returnPos = state.bodyPos();
        if (state.bodyEntityId() != null) {
            Entity body = state.bodyLevel().getEntity(state.bodyEntityId());
            if (body != null) {
                returnPos = body.position();
                body.discard();
            }
        }

        player.teleportTo(state.bodyLevel(), returnPos.x, returnPos.y, returnPos.z, state.yRot(), state.xRot());
        player.noPhysics = false;
        player.setNoGravity(false);
        player.setInvisible(false);
        player.fallDistance = 0.0F;
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;

        boolean keepMayFly = state.prevMayFly() || player.isCreative() || player.isSpectator();
        player.getAbilities().mayfly = keepMayFly;
        player.getAbilities().flying = keepMayFly && state.prevFlying();
        player.getAbilities().setFlyingSpeed(state.prevFlySpeed());
        player.onUpdateAbilities();
        player.removeEffect(MobEffects.NIGHT_VISION);

        BendingData syncData = data != null ? data : BendingData.getFromEntity(player);
        if (syncData != null) {
            syncData.getMiscData().setSpiritProjecting(false);
            if (data != null) {
                data.removeTickHandler(TickHandlerController.SPIRIT_PROJECTION_HANDLER);
            }
            AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, PacketCPlayerData.full(player.getUUID(), syncData));
        }

        state.bodyLevel().sendParticles(ParticleTypes.FLASH, returnPos.x, returnPos.y + 1.0, returnPos.z, 1, 0.0, 0.0, 0.0, 0.0);
        state.bodyLevel().sendParticles(ParticleTypes.END_ROD, returnPos.x, returnPos.y + 1.0, returnPos.z, 18, 0.35, 0.6, 0.35, 0.05);
        if (forcedByHit) {
            state.bodyLevel().playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.7F, 1.35F);
            state.bodyLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1.0F, 0.9F);
        } else {
            state.bodyLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, 1.3F);
        }

        Avatar.LOGGER.info("[AvatarAstral] Returned player {} to body at ({}, {}, {}) (reason={})",
                player.getName().getString(),
                String.format("%.1f", returnPos.x), String.format("%.1f", returnPos.y), String.format("%.1f", returnPos.z),
                reason);
    }

    /**
     * Called when EntitySpiritBody takes ANY damage: immediately snaps the player back
     * to their body's coordinates, removes the body, plays hit/thunder sound, and transfers the hit.
     */
    public static boolean onBodyDamaged(EntitySpiritBody body, DamageSource source, float amount) {
        UUID ownerId = body.getOwnerUUID();
        if (ownerId == null || !ACTIVE.containsKey(ownerId)) {
            return false;
        }
        if (!(body.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        String attackerName = source.getEntity() != null ? source.getEntity().getName().getString() : source.getMsgId();
        Avatar.LOGGER.info("[AvatarAstral] EntitySpiritBody {} hit for {} damage by {} (owner={})",
                body.getUUID(), String.format("%.1f", amount), attackerName, ownerId);

        ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(ownerId);
        if (player != null) {
            endProjection(player, BendingData.getFromEntity(player), true, "body_hit");
            player.displayClientMessage(Component.translatable("avatar.ability.spirit_projection.body_hit"), true);
            player.hurt(source, amount);
            return true;
        }
        body.discard();
        ACTIVE.remove(ownerId);
        return true;
    }

    @Override
    public boolean tick(BendingContext ctx) {
        if (!(ctx.getBenderEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return true;
        }
        ProjectionState state = ACTIVE.get(player.getUUID());
        if (state == null) {
            return true;
        }

        // Check if body entity is still alive in the world
        Vec3 bodyPos = state.bodyPos();
        EntitySpiritBody activeBody = null;
        if (state.bodyEntityId() != null) {
            Entity body = state.bodyLevel().getEntity(state.bodyEntityId());
            if (!(body instanceof EntitySpiritBody spiritBody) || !spiritBody.isAlive()) {
                endProjection(player, null, false, "body_missing");
                return true;
            }
            activeBody = spiritBody;
            bodyPos = spiritBody.position();
        }

        int dur = ctx.getData().getTickHandlerDuration(this);
        boolean free = player.isCreative();
        if (dur >= state.maxTicks() || (!free && !ctx.getBender().consumeChi(0.10F))) {
            endProjection(player, null, false, dur >= state.maxTicks() ? "duration_expired" : "chi_depleted");
            return true;
        }

        // Maintain spirit flight, noPhysics, invisibility
        enforceSpiritPhysics(player);
        player.setNoGravity(true);
        player.setInvisible(true);

        // Ensure no mob near the spirit player keeps a lock on the spirit
        if (dur % 10 == 0 && player.level() instanceof ServerLevel playerLevel) {
            for (Mob mob : playerLevel.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(INITIAL_AGGRO_RADIUS))) {
                if (mob.getTarget() == player) {
                    if (activeBody != null
                            && activeBody.level() == playerLevel
                            && activeBody.distanceToSqr(mob) <= MAX_DISTANCE * MAX_DISTANCE) {
                        mob.setTarget(activeBody);
                        mob.getNavigation().moveTo(activeBody, 1.0);
                    } else {
                        mob.setTarget(null);
                    }
                }
            }
        }

        // Blue ghostly spirit particles around the projecting player
        if (dur % 3 == 0) {
            state.bodyLevel().sendParticles(SPIRIT_DUST, player.getX(), player.getY() + 0.9, player.getZ(), 4, 0.28, 0.45, 0.28, 0.02);
        }
        if (dur % 8 == 0) {
            state.bodyLevel().sendParticles(AvatarParticles.AIR.get(), player.getX(), player.getY() + 0.8, player.getZ(), 2, 0.25, 0.35, 0.25, 0.02);
        }

        // Enforce 64-block max distance from EntitySpiritBody
        if (player.level() == state.bodyLevel()) {
            double distSq = player.position().distanceToSqr(bodyPos);
            if (distSq > MAX_DISTANCE * MAX_DISTANCE) {
                Vec3 clamped = bodyPos.add(player.position().subtract(bodyPos).normalize().scale(MAX_DISTANCE - 0.5));
                player.teleportTo(state.bodyLevel(), clamped.x, clamped.y, clamped.z, player.getYRot(), player.getXRot());
                player.displayClientMessage(Component.translatable("avatar.ability.spirit_projection.max_distance"), true);
            }
        }
        return false;
    }

    public static void enforceSpiritPhysics(Player player) {
        player.noPhysics = true;
        player.fallDistance = 0.0F;
        boolean changed = false;
        if (!player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            changed = true;
        }
        if (!player.getAbilities().flying) {
            player.getAbilities().flying = true;
            changed = true;
        }
        if (changed && !player.level().isClientSide) {
            player.onUpdateAbilities();
        }
    }

    /**
     * Keeps player.noPhysics = true and flight active on BOTH client and server before vanilla Player.tick().
     */
    @SubscribeEvent
    public static void onPlayerTickPre(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (isProjecting(player)) {
            enforceSpiritPhysics(player);
        }
    }

    /**
     * Re-applies player.noPhysics = true after vanilla Player.tick() (which resets noPhysics = isSpectator())
     * so server movement validation and client camera/collision checks between ticks see noPhysics == true.
     */
    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (isProjecting(player)) {
            enforceSpiritPhysics(player);
        }
    }

    /**
     * Redirects mob aggro away from the astral spirit onto the physical EntitySpiritBody (within 64 blocks).
     */
    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof Player targetPlayer && isProjecting(targetPlayer)) {
            EntitySpiritBody body = getSpiritBody(targetPlayer.getUUID());
            if (body != null
                    && body.level() == event.getEntity().level()
                    && body.distanceToSqr(event.getEntity()) <= MAX_DISTANCE * MAX_DISTANCE) {
                event.setNewAboutToBeSetTarget(body);
                Avatar.LOGGER.info("[AvatarAstral] LivingChangeTargetEvent redirected {} from spirit {} to EntitySpiritBody",
                        event.getEntity().getType().toShortString(), targetPlayer.getName().getString());
            } else {
                event.setNewAboutToBeSetTarget(null);
            }
        }
    }

    @SubscribeEvent
    public static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        if (isProjecting(event.getPlayer())) {
            event.setCanPickup(TriState.FALSE);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (isProjecting(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player player && isProjecting(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isProjecting(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (isProjecting(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (isProjecting(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (isProjecting(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        // Prevent projecting spirit from dealing damage
        if (event.getSource().getEntity() instanceof Player attacker && isProjecting(attacker)) {
            event.setCanceled(true);
            return;
        }
        // Prevent wall suffocation while noclipping in Survival mode
        if (event.getEntity() instanceof ServerPlayer player && isProjecting(player)) {
            if (event.getSource().is(DamageTypes.IN_WALL) || event.getSource().is(DamageTypes.CRAMMING)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isProjecting(player)) {
            endProjection(player, BendingData.getFromEntity(player), false, "player_death");
        }
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isProjecting(player)) {
            endProjection(player, BendingData.getFromEntity(player), false, "dimension_change");
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isProjecting(player)) {
            endProjection(player, BendingData.getFromEntity(player), false, "logout");
        }
    }
}
