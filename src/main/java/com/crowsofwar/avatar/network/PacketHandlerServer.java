package com.crowsofwar.avatar.network;

import com.crowsofwar.avatar.AvatarLog;
import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.util.data.MiscData;
import com.crowsofwar.avatar.bending.bending.blood.BloodDrainHandler;
import com.crowsofwar.avatar.bending.bending.spirit.SpiritProjectionHandler;
import com.crowsofwar.avatar.config.ConfigSkills;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityAirBubble;
import com.crowsofwar.avatar.client.gui.ContainerBisonChest;
import com.crowsofwar.avatar.client.gui.ContainerGetBending;
import com.crowsofwar.avatar.client.gui.ContainerSkillsGui;
import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import com.crowsofwar.avatar.network.packets.PacketCErrorMessage;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import com.crowsofwar.avatar.network.packets.PacketCUseAbility;
import com.crowsofwar.avatar.network.packets.PacketSBisonInventory;
import com.crowsofwar.avatar.network.packets.PacketSConfirmTransfer;
import com.crowsofwar.avatar.network.packets.PacketSCycleBending;
import com.crowsofwar.avatar.network.packets.PacketSSetActiveBending;
import com.crowsofwar.avatar.network.packets.PacketSOpenUnlockGui;
import com.crowsofwar.avatar.network.packets.PacketSParticleCollideEvent;
import com.crowsofwar.avatar.network.packets.PacketSRequestData;
import com.crowsofwar.avatar.network.packets.PacketSSendViewStatus;
import com.crowsofwar.avatar.network.packets.PacketSSkillsMenu;
import com.crowsofwar.avatar.network.packets.PacketSUnlockBending;
import com.crowsofwar.avatar.network.packets.PacketSUseAbility;
import com.crowsofwar.avatar.network.packets.PacketSUseBending;
import com.crowsofwar.avatar.network.packets.PacketSUseScroll;
import com.crowsofwar.avatar.network.packets.PacketSUseStatusControl;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.common.ElementalResonanceHandler;
import com.crowsofwar.avatar.common.WorldCelestialEvents;
import com.crowsofwar.avatar.network.packets.PacketCMeditate;
import com.crowsofwar.avatar.network.packets.PacketSMeditate;
import com.crowsofwar.avatar.network.packets.PacketSToggleAvatarState;
import com.crowsofwar.avatar.network.packets.PacketSWallJump;
import com.crowsofwar.avatar.network.packets.glider.PacketCSyncGliderDataToClient;
import com.crowsofwar.avatar.network.packets.glider.PacketCUpdateClientTarget;
import com.crowsofwar.avatar.network.packets.glider.PacketSServerGliding;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.DataCategory;
import com.crowsofwar.avatar.util.data.GliderData;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.WallJumpManager;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class PacketHandlerServer {
    private static final long CYCLE_COOLDOWN_TICKS = 3L;
    private static final Map<UUID, Long> LAST_CYCLE_TICK = new ConcurrentHashMap<>();

    private PacketHandlerServer() {
    }

    public static void handleUseAbility(PacketSUseAbility packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            Ability ability = Abilities.get(packet.abilityName());
            Bender bender = Bender.get(player);
            if (ability == null || bender == null) {
                return;
            }
            BendingData data = bender.getData();
            if (!data.getMiscData().getCanUseAbilities() || BloodDrainHandler.isBendingBlocked(player)) {
                if (!"energy_restore".equals(ability.getName())) {
                    AvatarNetwork.sendToPlayer(player, new PacketCErrorMessage("avatar.ability.blood_drain.blocked"));
                    return;
                }
            }
            if (SpiritProjectionHandler.isProjecting(player) && !"spirit_projection".equals(ability.getName())) {
                return;
            }
            if (WorldCelestialEvents.isBendingBlockedByEclipse(player, ability.getBendingId())) {
                AvatarNetwork.sendToPlayer(player, new PacketCErrorMessage("avatar.celestial.eclipse.blocked"));
                return;
            }
            if (!player.isCreative() && !data.canUse(ability.getBendingId(), ability.getName())) {
                AvatarNetwork.sendToPlayer(player, new PacketCErrorMessage("avatar.radial.locked1"));
                return;
            }
            AbilityData abilityData = data.getAbilityData(ability.getName());
            boolean isDeactivatingAirBubble = "air_bubble".equals(ability.getName())
                    && AvatarEntity.lookupControlledEntity(player.level(), EntityAirBubble.class, player) != null;
            if (!isDeactivatingAirBubble && abilityData.getAbilityCooldown(player) > 0) {
                AvatarNetwork.sendToPlayer(player, new PacketCErrorMessage("avatar.abilityCooldown"));
                return;
            }

            float chiBefore = data.chi().getAvailableChi();
            int scCountBefore = data.getAllStatusControls().size();
            int thCountBefore = data.getAllTickHandlers().size();

            double pr = bender.calcPowerRating(ability.getBendingId());
            abilityData.setPowerRating(pr);
            abilityData.setSwitchPath(packet.switchPath());
            AbilityContext ctx = new AbilityContext(data, player, bender, packet.raytrace(), ability.getName(), pr, packet.switchPath());
            ability.execute(ctx);

            boolean executed = !isDeactivatingAirBubble && (player.isCreative()
                    || data.chi().getAvailableChi() < chiBefore - 0.001F
                    || data.getAllStatusControls().size() != scCountBefore
                    || data.getAllTickHandlers().size() != thCountBefore);

            if (executed) {
                player.swing(InteractionHand.MAIN_HAND, true);
                float xpOnUse = ability.getProperty(Ability.XP_USE, ctx, 0.0F);
                if (xpOnUse > 0.0F) {
                    abilityData.addXp(xpOnUse);
                }
                if (!player.isCreative()) {
                    int cd = ability.getCooldown(ctx);
                    if (cd > 0 && abilityData.getAbilityCooldown() == 0) {
                        abilityData.setAbilityCooldown(cd);
                    }
                    float exhaustion = ability.getExhaustion(abilityData);
                    if (exhaustion > 0.0F) {
                        player.causeFoodExhaustion(exhaustion);
                    }
                    float burnout = ability.getBurnOut(abilityData);
                    if (burnout > 0.0F && abilityData.shouldRegenBurnout()) {
                        abilityData.addBurnout(burnout);
                    }
                }
            }

            AvatarNetwork.sendToPlayersTrackingEntityAndSelf(
                    player,
                    new PacketCUseAbility(ability.getName(), packet.raytrace(), packet.switchPath(), player.getUUID())
            );
            syncDirtyData(player, data);
        });
    }

    public static void handleRequestData(PacketSRequestData packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) {
                return;
            }
            Player asked = sender.serverLevel().getPlayerByUUID(packet.askedPlayer());
            if (asked == null && sender.getUUID().equals(packet.askedPlayer())) {
                asked = sender;
            }
            if (asked != null) {
                BendingData data = BendingData.get(asked);
                AvatarNetwork.sendToPlayer(sender, PacketCPlayerData.full(asked.getUUID(), data));
            }
        });
    }

    public static void handleUseStatusControl(PacketSUseStatusControl packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            StatusControl control = packet.resolveStatusControl();
            BendingData data = BendingData.get(player);
            if (control != null && data.hasStatusControl(control)) {
                BendingContext ctx = new BendingContext(data, player, packet.raytrace());
                String animName = mapStatusControlToAnim(control);
                if (control.execute(ctx)) {
                    player.swing(InteractionHand.MAIN_HAND, true);
                    data.removeStatusControl(control);
                }
                if (animName != null) {
                    AvatarNetwork.sendToPlayersTrackingEntityAndSelf(
                            player,
                            new PacketCUseAbility(animName, packet.raytrace(), false, player.getUUID())
                    );
                }
                syncDirtyData(player, data);
            }
        });
    }

    public static void handleWallJump(PacketSWallJump packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            Bender bender = Bender.get(player);
            if (bender != null) {
                WallJumpManager manager = bender.getWallJumpManager();
                ResourceLocation particle = manager.getWallJumpParticleType();
                if (particle != null && manager.canWallJump()) {
                    manager.doWallJump(particle);
                    syncDirtyData(player, bender.getData());
                }
            }
        });
    }

    public static void handleSkillsMenu(PacketSSkillsMenu packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            UUID elementId = packet.elementId();
            player.openMenu(
                    new SimpleMenuProvider(
                            (id, inv, p) -> new ContainerSkillsGui(id, inv, elementId),
                            Component.translatable("avatar.ui.skillsMenu")
                    ),
                    buf -> buf.writeUUID(elementId)
            );
        });
    }

    public static void handleUseScroll(PacketSUseScroll packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof ContainerSkillsGui container)) {
                return;
            }
            Ability ability = Abilities.get(packet.abilityName());
            if (ability == null) {
                return;
            }
            ItemStack slot0 = container.getSlot(0).getItem();
            ItemStack slot1 = container.getSlot(1).getItem();
            int usedSlot = !slot0.isEmpty() ? 0 : (!slot1.isEmpty() ? 1 : -1);
            if (usedSlot < 0 && !player.isCreative()) {
                return;
            }
            BendingData data = BendingData.get(player);
            AbilityData abilityData = data.getAbilityData(ability.getName());
            if (abilityData.isLocked()) {
                if (!player.isCreative() && ConfigSkills.isHardcoreCanonUnlock()
                        && ("flight".equals(ability.getName()) || "blood_puppet".equals(ability.getName()))) {
                    player.displayClientMessage(Component.translatable("avatar.hardcore.ability_locked"), true);
                    return;
                }
                abilityData.unlockAbility();
            } else if (abilityData.getLevel() < 3) {
                abilityData.setLevel(abilityData.getLevel() + 1);
                abilityData.setXp(0);
                if (abilityData.getLevel() == 3) {
                    abilityData.setPath(usedSlot == 1 ? AbilityData.AbilityTreePath.SECOND : AbilityData.AbilityTreePath.FIRST);
                }
            }
            if (usedSlot >= 0 && !player.isCreative()) {
                container.getSlot(usedSlot).setByPlayer(ItemStack.EMPTY);
            }
            syncDirtyData(player, data);
        });
    }

    public static void handleBisonInventory(PacketSBisonInventory packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (player.getVehicle() instanceof EntitySkyBison bison) {
                player.openMenu(
                        new SimpleMenuProvider(
                                (id, inv, p) -> new ContainerBisonChest(id, inv, bison.getInventory(), bison, p),
                                bison.getDisplayName()
                        ),
                        buf -> buf.writeVarInt(bison.getId())
                );
            }
        });
    }

    public static void handleOpenUnlockGui(PacketSOpenUnlockGui packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            player.openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> new ContainerGetBending(id, inv),
                    Component.translatable("avatar.getBending.title")
            ));
        });
    }

    public static void handleUnlockBending(PacketSUnlockBending packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            BendingData data = BendingData.get(player);
            boolean isFirstElement = data.getAllBendingIds().isEmpty();
            boolean isMainElement = BendingStyles.allMainIds().contains(packet.bendingId());
            if (!player.isCreative() && !isFirstElement && ConfigSkills.isHardcoreCanonUnlock()) {
                player.displayClientMessage(Component.translatable("avatar.hardcore.element_locked"), true);
                return;
            }
            if (player.containerMenu instanceof ContainerGetBending container) {
                boolean eligible = container.getEligibleBending().contains(packet.bendingId());
                boolean freeFirstPick = isFirstElement && isMainElement;
                if (!player.isCreative() && !eligible && !freeFirstPick) {
                    return;
                }
                if (eligible) {
                    container.clearScrolls();
                }
            }
            boolean isNewElement = !data.hasBendingId(packet.bendingId());
            data.addBendingId(packet.bendingId());
            if (data.getActiveBendingId() == null) {
                data.setActiveBendingId(packet.bendingId());
            }
            if (isNewElement) {
                playAwakeningEffects(player, packet.bendingId());
                if (isFirstElement) {
                    handleFirstElementAwakening(player, data, packet.bendingId());
                }
            }
            syncDirtyData(player, data);
        });
    }

    private static void handleFirstElementAwakening(ServerPlayer player, BendingData data, UUID bendingId) {
        data.getMiscData().setOnboardingFlag(MiscData.ONBOARDING_AWAKENED);
        int primaryIdx = ElementalResonanceHandler.elementIndexFor(bendingId);
        if (primaryIdx >= 0 && data.getMiscData().getPrimaryElementIndex() < 0) {
            data.getMiscData().setPrimaryElementIndex(primaryIdx);
        }
        List<Ability> abilities = Abilities.getAbilitiesToRegister(bendingId);
        if (!abilities.isEmpty()) {
            Ability starter = abilities.get(0);
            AbilityData ad = data.getAbilityData(starter.getName());
            if (ad != null && ad.isLocked()) {
                ad.unlockAbility();
                data.save(DataCategory.ABILITY_DATA);
            }
        }
        BendingStyle style = BendingStyles.get(bendingId);
        Component elementName = style != null
                ? Component.translatable("avatar." + style.getName())
                : Component.literal("?");
        UUID oppositeId = getOppositeElementId(bendingId);
        BendingStyle oppositeStyle = oppositeId != null ? BendingStyles.get(oppositeId) : null;
        if (oppositeStyle != null) {
            Component oppositeName = Component.translatable("avatar." + oppositeStyle.getName());
            player.sendSystemMessage(Component.translatable("avatar.onboarding.awakened_with_opposite", elementName, oppositeName));
        } else {
            player.sendSystemMessage(Component.translatable("avatar.onboarding.awakened", elementName));
        }
    }

    private static UUID getOppositeElementId(UUID id) {
        if (BendingStyleIds.AIR.equals(id)) return BendingStyleIds.EARTH;
        if (BendingStyleIds.EARTH.equals(id)) return BendingStyleIds.AIR;
        if (BendingStyleIds.FIRE.equals(id)) return BendingStyleIds.WATER;
        if (BendingStyleIds.WATER.equals(id)) return BendingStyleIds.FIRE;
        return null;
    }

    private static void playAwakeningEffects(ServerPlayer player, UUID bendingId) {
        ParticleOptions particle = ParticleTypes.ENCHANT;
        SoundEvent sound = SoundEvents.PLAYER_LEVELUP;
        if (BendingStyleIds.AIR.equals(bendingId)) {
            particle = ParticleTypes.CLOUD;
            sound = SoundEvents.ELYTRA_FLYING;
        } else if (BendingStyleIds.WATER.equals(bendingId)) {
            particle = ParticleTypes.SPLASH;
            sound = SoundEvents.GENERIC_SPLASH;
        } else if (BendingStyleIds.EARTH.equals(bendingId)) {
            particle = ParticleTypes.CAMPFIRE_COSY_SMOKE;
            sound = SoundEvents.STONE_BREAK;
        } else if (BendingStyleIds.FIRE.equals(bendingId)) {
            particle = ParticleTypes.FLAME;
            sound = SoundEvents.FIRECHARGE_USE;
        }
        player.serverLevel().sendParticles(
                particle,
                player.getX(),
                player.getY() + 1.0,
                player.getZ(),
                36,
                0.7, 0.7, 0.7,
                0.08
        );
        player.serverLevel().sendParticles(
                ParticleTypes.END_ROD,
                player.getX(),
                player.getY() + 1.0,
                player.getZ(),
                12,
                0.5, 0.5, 0.5,
                0.04
        );
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                sound, SoundSource.PLAYERS, 0.9F, 1.0F);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.2F);
    }

    public static void handleConfirmTransfer(PacketSConfirmTransfer packet, IPayloadContext context) {
        context.enqueueWork(() -> AvatarLog.debug("Server received confirm bison transfer request"));
    }

    public static void handleCycleBending(PacketSCycleBending packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            long gameTime = player.serverLevel().getGameTime();
            Long lastTick = LAST_CYCLE_TICK.get(player.getUUID());
            if (lastTick != null && gameTime - lastTick >= 0 && gameTime - lastTick < CYCLE_COOLDOWN_TICKS) {
                return;
            }
            LAST_CYCLE_TICK.put(player.getUUID(), gameTime);

            BendingData data = BendingData.get(player);
            List<BendingStyle> styles = new ArrayList<>();
            for (UUID id : data.getAllBendingIds()) {
                BendingStyle style = BendingStyles.get(id);
                if (style != null) {
                    styles.add(style);
                }
            }
            if (styles.size() <= 1) {
                return;
            }
            // Match RenderElementHandler's exact deterministic sort order across all styles/sub-styles
            styles.sort(Comparator.comparing(BendingStyle::getName));

            UUID active = data.getActiveBendingId();
            int index = 0;
            if (active != null) {
                for (int i = 0; i < styles.size(); i++) {
                    if (styles.get(i).getId().equals(active)) {
                        index = i;
                        break;
                    }
                }
            }
            int step = packet.cycleRight() ? 1 : -1;
            int nextIndex = (index + step + styles.size()) % styles.size();
            data.setActiveBendingId(styles.get(nextIndex).getId());
            AvatarNetwork.sendToPlayersTrackingEntityAndSelf(
                    player,
                    PacketCPlayerData.of(player.getUUID(), data, EnumSet.of(DataCategory.ACTIVE_BENDING))
            );
        });
    }

    public static void handleUseBending(PacketSUseBending packet, IPayloadContext context) {
        context.enqueueWork(() -> AvatarLog.debug("Server received use bending packet"));
    }

    public static void handleSendViewStatus(PacketSSendViewStatus packet, IPayloadContext context) {
        context.enqueueWork(() -> AvatarLog.debug("Server received view status mode: " + packet.mode()));
    }

    public static void handleParticleCollideEvent(PacketSParticleCollideEvent packet, IPayloadContext context) {
        context.enqueueWork(() -> AvatarLog.debug("Server received particle collide event for ability: " + packet.abilityName()));
    }

    public static void handleServerGliding(PacketSServerGliding packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            GliderData glider = GliderData.get(player);
            boolean gliding = packet.glidingState() != 0;
            if (gliding) {
                glider.setGliderDeployed(true);
            }
            glider.setPlayerGliding(gliding);
            AvatarNetwork.sendToPlayer(player, PacketCSyncGliderDataToClient.fromGliderData(glider));
            AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, new PacketCUpdateClientTarget(player, glider.isPlayerGliding()));
        });
    }

    private static void syncDirtyData(ServerPlayer player, BendingData data) {
        var dirty = data.consumeDirtyCategories();
        if (!dirty.isEmpty()) {
            AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, PacketCPlayerData.of(player.getUUID(), data, dirty));
        }
    }

    public static void handleSetActiveBending(PacketSSetActiveBending packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            BendingData data = BendingData.get(player);
            if (data != null && packet.bendingId() != null && data.hasBendingId(packet.bendingId())) {
                data.setActiveBendingId(packet.bendingId());
                AvatarNetwork.sendToPlayersTrackingEntityAndSelf(
                        player,
                        PacketCPlayerData.of(player.getUUID(), data, EnumSet.of(DataCategory.ACTIVE_BENDING))
                );
            }
        });
    }

    public static void handleToggleAvatarState(PacketSToggleAvatarState packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                AvatarStateHandler.tryManualToggle(player);
            }
        });
    }

    public static void handleMeditate(PacketSMeditate packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                AvatarNetwork.sendToPlayersTrackingEntityAndSelf(
                        player,
                        new PacketCMeditate(player.getUUID(), packet.meditating())
                );
            }
        });
    }

    private static String mapStatusControlToAnim(StatusControl control) {
        if (control == StatusControlController.LASH_WATER_WHIP) return "water_whip";
        if (control == StatusControlController.THROW_WATER) return "water_arc";
        if (control == StatusControlController.THROW_BLOCK) return "earth_control";
        if (control == StatusControlController.PLACE_BLOCK) return "restore";
        if (control == StatusControlController.PLACE_WALL || control == StatusControlController.SHOOT_WALL
                || control == StatusControlController.PUSH_WALL || control == StatusControlController.PULL_WALL) return "wall";
        if (control == StatusControlController.THROW_FIREBALL) return "fireball";
        if (control == StatusControlController.FLAME_STRIKE_MAIN || control == StatusControlController.FLAME_STRIKE_OFF) return "flame_strike";
        if (control == StatusControlController.THROW_CLOUDBURST) return "cloudburst";
        if (control == StatusControlController.SHOOT_AIR_BURST || control == StatusControlController.RELEASE_AIR_BURST) return "air_burst";
        if (control == StatusControlController.SHOOT_TORNADO || control == StatusControlController.SUMMON_TORNADO) return "tornado";
        if (control == StatusControlController.THROW_LIGHTNINGSPEAR) return "lightning_spear";
        if (control == StatusControlController.DEFLECT_LIGHTNING) return "lightning_redirect";
        if (control == StatusControlController.REDIRECT_FIRE) return "fire_redirect";
        if (control == StatusControlController.EARTH_REDIRECT) return "earth_redirect";
        if (control == StatusControlController.RELEASE_EARTH_SPIKE) return "earth_spikes";
        if (control == StatusControlController.BURST_WATER || control == StatusControlController.RELEASE_WATER) return "water_blast";
        if (control == StatusControlController.AIR_JUMP) return "air_jump";
        if (control == StatusControlController.METAL_CABLE_GRAPPLE) return "metal_cables";
        return null;
    }
}
